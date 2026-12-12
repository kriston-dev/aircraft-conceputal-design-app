package com.kriston.test1;

public class master {
    public static TWAircraftInput user_aircraft_TW_input = new TWAircraftInput();
    public static STAircraftInput user_aircraft_ST_input = new STAircraftInput();
    public static LoadsAircraftInput user_aircraft_loads_input = new LoadsAircraftInput();
    public static twResults TW;
    public static stResults ST;
    public static loadsResults loads;
    public static double selectedWingLoading = Double.NaN;
    public static double selectedTW = Double.NaN;
    public static double selectedWingArea = Double.NaN;
    public static boolean hasSTInput = false;
    public static boolean hasLoadsInput = false;
    public static DatcomParser.Coefficients datcomCoefficients;
    public static double datcomCm0 = Double.NaN;

    public enum Aircraft_constraint_states {
        MAIN_MENU, GET_TW_AIRCRAFT_DATA, CALCULATE_TW, GRAPH_TW,
        SAVED_TW_AIRCRAFT_DATA, GET_ST_AIRCRAFT_DATA, CALCULATE_ST,
        DISPLAY_ST, GET_LOADS_AIRCRAFT_DATA, CALCULATE_LOADS,
        DISPLAY_LOADS, DATCOM
    }

    public static void main(Aircraft_constraint_states state) {
        switch (state) {
            case CALCULATE_TW -> TW = calculate_TW_constraints(user_aircraft_TW_input);
            case CALCULATE_ST -> {
                if (!Double.isFinite(selectedWingArea)) throw new IllegalArgumentException("Select a design point on the T/W graph first.");
                twResults selectedTWResults = calculate_TW_constraints(user_aircraft_TW_input, selectedWingArea);
                ST = StabilityService.calculate_ST(selectedTWResults, user_aircraft_TW_input, user_aircraft_ST_input);
            }
            case CALCULATE_LOADS -> {
                if (ST == null) throw new IllegalArgumentException("Calculate stability first.");
                twResults selectedTWResults = calculate_TW_constraints(user_aircraft_TW_input, selectedWingArea);
                loads = LoadsService.calculate_loads(selectedTWResults, ST, user_aircraft_loads_input,
                        user_aircraft_ST_input, user_aircraft_TW_input);
            }
            default -> { }
        }
    }

    public static twResults calculate_TW_constraints(TWAircraftInput input) {
        return calculate_TW_constraints(input, null);
    }

    public static void selectDesign(double wingLoading, double thrustWeight) {
        if (TW == null) throw new IllegalStateException("Calculate T/W constraints first.");
        if (!Double.isFinite(wingLoading) || !Double.isFinite(thrustWeight)) throw new IllegalArgumentException("Invalid design point.");
        double[] xs = TW.Wing_loading_x_axis;
        double low = Double.POSITIVE_INFINITY, high = Double.NEGATIVE_INFINITY;
        for (double x : xs) { low = Math.min(low,x); high = Math.max(high,x); }
        if (wingLoading < low || wingLoading > high || wingLoading > TW.Approach_wing_loading_constraint)
            throw new IllegalArgumentException("Wing loading is outside the allowable design region.");
        double[][] limits = { TW.Takeoff_constraint, TW.Climb_constraint, TW.Cruise_constraint,
                TW.Turn_constraint, TW.Horizontal_acceleration_constraint };
        for (double[] limit : limits) {
            double threshold = interpolate(xs, limit, wingLoading);
            if (thrustWeight < threshold) throw new IllegalArgumentException("Design point is below a required T/W constraint.");
        }
        double baseMass = user_aircraft_TW_input.Mass_without_wing_skin
                - user_aircraft_TW_input.Fuel_spent_ground_to_TO * user_aircraft_TW_input.Fuel_mass_per_gallon;
        double wingMassPerArea = 2 * user_aircraft_TW_input.Wing_skin_thickness * user_aircraft_TW_input.Wing_material_density;
        double denominator = wingLoading - wingMassPerArea * 9.80665;
        if (denominator <= 0) throw new IllegalArgumentException("Selected wing loading produces an invalid wing area.");
        double area = baseMass * 9.80665 / denominator;
        if (!Double.isFinite(area) || area <= 0) throw new IllegalArgumentException("Invalid selected wing area.");
        selectedWingLoading = wingLoading;
        selectedTW = thrustWeight;
        selectedWingArea = area;
        user_aircraft_ST_input.Wing_area = area;
        user_aircraft_ST_input.desire_TW = thrustWeight;
        ST = null;
        loads = null;
        hasSTInput = false;
        hasLoadsInput = false;
        datcomCoefficients = null;
        datcomCm0 = Double.NaN;
    }

    private static double interpolate(double[] x, double[] y, double target) {
        for (int i = 1; i < x.length; i++) {
            double a = x[i-1], b = x[i];
            if (target >= Math.min(a,b) && target <= Math.max(a,b))
                return y[i-1] + (target-a) * (y[i]-y[i-1]) / (b-a);
        }
        if (x.length == 1 && Math.abs(x[0]-target) < 1e-8) return y[0];
        throw new IllegalArgumentException("Cannot interpolate outside the plotted range.");
    }

    public static twResults calculate_TW_constraints(TWAircraftInput user_aircraft_TW_input, Double selectedArea) {

        double Gravity = 9.80665;

        double pi = 3.141592653589793238462643383;

        if (user_aircraft_TW_input.Wing_area_raw <= 0 || !Double.isFinite(user_aircraft_TW_input.Wing_area_raw))
            throw new IllegalArgumentException("Starting wing area must be positive.");
        if (selectedArea != null && (!Double.isFinite(selectedArea) || selectedArea <= 0))
            throw new IllegalArgumentException("Selected wing area must be positive.");

        twResults TW = new twResults();

        double mass_loss_on_TO = user_aircraft_TW_input.Fuel_spent_ground_to_TO
                * user_aircraft_TW_input.Fuel_mass_per_gallon;

        user_aircraft_TW_input.Wing_area_final = user_aircraft_TW_input.Wing_area_raw * 2;

        int size = selectedArea == null ? (int) Math.round((user_aircraft_TW_input.Wing_area_final - user_aircraft_TW_input.Wing_area_raw) / 0.1) + 1 : 1;

        if (size < 1 || size > 100000) throw new IllegalArgumentException("Wing area sweep is too large.");

        user_aircraft_TW_input.Wing_area = new double[size];

        double[] Wing_skin_area_total = new double[size];
        double[] Wing_skin_volume = new double[size];
        double[] Wing_skin_mass = new double[size];
        double[] Mass_aircraft = new double[size];
        double[] Mass_TO = new double[size];

        TW.Weight_TO = new double[size];

        double[] Wing_loading = new double[size];
        double[] AR_wing = new double[size];

        for (int i = 0; i < size; i++) {

            user_aircraft_TW_input.Wing_area[i] = selectedArea == null ? user_aircraft_TW_input.Wing_area_raw + i * 0.1 : selectedArea;

            Wing_skin_area_total[i] = 2 * user_aircraft_TW_input.Wing_area[i];

            Wing_skin_volume[i] = Wing_skin_area_total[i] * user_aircraft_TW_input.Wing_skin_thickness;

            Wing_skin_mass[i] = Wing_skin_volume[i] * user_aircraft_TW_input.Wing_material_density;

            Mass_aircraft[i] = user_aircraft_TW_input.Mass_without_wing_skin + Wing_skin_mass[i];

            Mass_TO[i] = Mass_aircraft[i] - mass_loss_on_TO;

            TW.Weight_TO[i] = Mass_TO[i] * Gravity;

            Wing_loading[i] = TW.Weight_TO[i] / user_aircraft_TW_input.Wing_area[i];

            AR_wing[i] = Math.pow(user_aircraft_TW_input.Span, 2)
                    / user_aircraft_TW_input.Wing_area[i];
        }

        TW.e = new double[size];

        if (user_aircraft_TW_input.Sweep_angle == 0) {

            for (int i = 0; i < size; i++) {
                TW.e[i] = 1.78 * (1 - 0.045 * Math.pow(AR_wing[i], 0.68)) - 0.64;
            }

        } else if (user_aircraft_TW_input.Sweep_angle >= 30) {

            for (int i = 0; i < size; i++) {
                TW.e[i] = 4.61 * (1 - 0.045 * Math.pow(AR_wing[i], 0.68))
                        * Math.pow(Math.cos(Math.toRadians(user_aircraft_TW_input.Sweep_angle)), 0.15) - 3.1;
            }

        } else if ((user_aircraft_TW_input.Sweep_angle > 0) &&
                (user_aircraft_TW_input.Sweep_angle < 30)) {

            TW.e0 = new double[size];
            TW.e30 = new double[size];

            for (int i = 0; i < size; i++) {
                TW.e0[i] = 1.78 * (1 - 0.045 * Math.pow(AR_wing[i], 0.68)) - 0.64;

                TW.e30[i] = 4.61 * (1 - 0.045 * Math.pow(AR_wing[i], 0.68))
                        * Math.pow(Math.cos(Math.toRadians(30)), 0.15) - 3.1;

                TW.e[i] = TW.e0[i] + (user_aircraft_TW_input.Sweep_angle / 30.0) * (TW.e30[i] - TW.e0[i]);
            }

        } else {

            throw new IllegalArgumentException("Sweep angle is out of range");

        }

        TW.K_1 = new double[size];
        TW.C_D0 = new double[size];
        TW.K_2 = new double[size];

        for (int i = 0; i < size; i++) {
            TW.K_1[i] = 1.0 / (pi * AR_wing[i] * TW.e[i]);

            TW.C_D0[i] = user_aircraft_TW_input.C_Dmin + TW.K_1[i] * Math.pow(user_aircraft_TW_input.C_Lmin, 2);

            TW.K_2[i] = -2 * TW.K_1[i] * user_aircraft_TW_input.C_Lmin;
        }

        user_aircraft_TW_input.rho_TO = altitude_find_rho(user_aircraft_TW_input.altitude_TO);

        TW.Velocity_stall = new double[size];
        TW.velocity_TO = new double[size];
        TW.Velocity_avg_TO = new double[size];
        TW.q_avg_TO = new double[size];
        TW.C_L_required_TO = new double[size];
        TW.C_DTO = new double[size];

        double[] Acceleration_TO = new double[size];
        double[] Thrust_to_Weight_TO = new double[size];

        for (int i = 0; i < size; i++) {
            TW.Velocity_stall[i] = Math.sqrt((2 * TW.Weight_TO[i]) / (user_aircraft_TW_input.rho_TO *
                    user_aircraft_TW_input.Wing_area[i] * user_aircraft_TW_input.C_Lmax_TO));

            TW.velocity_TO[i] = user_aircraft_TW_input.K_TO * TW.Velocity_stall[i];

            TW.Velocity_avg_TO[i] = TW.velocity_TO[i] / Math.sqrt(2);

            TW.q_avg_TO[i] = 0.5 * user_aircraft_TW_input.rho_TO * Math.pow(TW.Velocity_avg_TO[i], 2);

            TW.C_L_required_TO[i] = 2 * TW.Weight_TO[i] / (user_aircraft_TW_input.rho_TO *
                    Math.pow(TW.velocity_TO[i], 2) * user_aircraft_TW_input.Wing_area[i]);

            TW.C_DTO[i] = TW.C_D0[i] + (TW.K_1[i] * Math.pow(TW.C_L_required_TO[i], 2))
                    + TW.K_2[i] * TW.C_L_required_TO[i];

            Acceleration_TO[i] = Math.pow(TW.velocity_TO[i], 2) / (2 * user_aircraft_TW_input.S_G);

            Thrust_to_Weight_TO[i] = (Acceleration_TO[i] / Gravity) +
                    (TW.q_avg_TO[i] * TW.C_DTO[i]) / Wing_loading[i]
                    + user_aircraft_TW_input.Rolling_friction_coefficient
                            * (1 - (TW.q_avg_TO[i] * TW.C_L_required_TO[i]) / Wing_loading[i]);
        }

        double alpha = 1;

        double n = 1;

        user_aircraft_TW_input.rho_climb = altitude_find_rho(user_aircraft_TW_input.altitude_climb);

        double climbMs = conv_knts_to_ms(user_aircraft_TW_input.velocity_climb);

        double q_climb = 0.5 * user_aircraft_TW_input.rho_climb *
                Math.pow(climbMs, 2);

        double[] Beta = new double[size];

        double[] Thrust_to_Weight_climb = new double[size];

        for (int i = 0; i < size; i++) {
            Beta[i] = Mass_TO[i] / Mass_aircraft[i];

            Thrust_to_Weight_climb[i] = Beta[i] / alpha * (((TW.K_1[i] * Math.pow(n, 2) * Beta[i]) /
                    q_climb) * (TW.Weight_TO[i] / user_aircraft_TW_input.Wing_area[i]) + TW.K_2[i] *
                            n
                    + TW.C_D0[i] / ((Beta[i] / q_climb) * Wing_loading[i]) +
                    user_aircraft_TW_input.rate_of_climb /
                            climbMs);
        }

        user_aircraft_TW_input.rho_cruise = altitude_find_rho(user_aircraft_TW_input.altitude_cruise);

        double cruiseMs = conv_knts_to_ms(user_aircraft_TW_input.velocity_cruise);

        double q_cruise = 0.5 * user_aircraft_TW_input.rho_cruise *
                Math.pow(cruiseMs, 2);

        double[] C_Lcruise = new double[size];

        double[] C_D_cruise = new double[size];

        double[] Thrust_to_Weight_cruise = new double[size];

        for (int i = 0; i < size; i++) {
            C_Lcruise[i] = Wing_loading[i] / q_cruise;

            C_D_cruise[i] = TW.C_D0[i] + (TW.K_1[i] * Math.pow(C_Lcruise[i], 2)) + TW.K_2[i] * C_Lcruise[i];

            Thrust_to_Weight_cruise[i] = (q_cruise * C_D_cruise[i]) / Wing_loading[i];
        }

        user_aircraft_TW_input.rho_turn = altitude_find_rho(user_aircraft_TW_input.altitude_turn);

        double C_Lmax_turn = user_aircraft_TW_input.C_Lmax_turn;

        double[] n_turn = new double[size];
        double[] velocity_safe_turn = new double[size];
        double[] update_load_factor = new double[size];

        for (int i = 0; i < size; i++) {
            n_turn[i] = 1;
        }

        for (int refine_loop = 1; refine_loop <= 1000; refine_loop++) {

            double[] n_old = n_turn.clone();

            double maxDifference = 0;

            for (int i = 0; i < size; i++) {

                double velocity_stall_turn = Math.sqrt((2 * Wing_loading[i] * n_turn[i]) /
                        (user_aircraft_TW_input.rho_turn * C_Lmax_turn));

                velocity_safe_turn[i] = user_aircraft_TW_input.K_turn * velocity_stall_turn;

                update_load_factor[i] = 1.0 / Math.cos(Math.atan(Math.pow(velocity_safe_turn[i], 2) /
                        (user_aircraft_TW_input.radius_turn * Gravity)));

                n_turn[i] = update_load_factor[i];

                maxDifference = Math.max(maxDifference, Math.abs(n_turn[i] - n_old[i]));
            }

            if (maxDifference < 0.0001) {
                break;
            }
        }

        TW.update_load_factor = update_load_factor;

        double[] q_turn = new double[size];

        double[] C_L_turn = new double[size];

        double[] C_D_turn = new double[size];

        double[] Thrust_to_Weight_turn = new double[size];

        boolean aircraftWillStall = false;

        for (int i = 0; i < size; i++) {
            q_turn[i] = 0.5 * user_aircraft_TW_input.rho_turn * Math.pow(velocity_safe_turn[i], 2);

            C_L_turn[i] = TW.update_load_factor[i] * Wing_loading[i] / q_turn[i];

            C_D_turn[i] = TW.C_D0[i] + TW.K_1[i] * Math.pow(C_L_turn[i], 2) + TW.K_2[i] * C_L_turn[i];

            Thrust_to_Weight_turn[i] = (q_turn[i] * C_D_turn[i]) / Wing_loading[i];

            if (C_L_turn[i] > C_Lmax_turn) {
                aircraftWillStall = true;
            }
        }

        if (aircraftWillStall) {

            throw new IllegalArgumentException("The aircraft will stall due to the turn needing to be higher than"
                    + " the lift coefficent. This aircraft I would not recommend to use"
                    + " this any design from this graph unless you found out which aircraft"
                    + "was causing the problem.");
        }

        user_aircraft_TW_input.rho_horiz_accel = altitude_find_rho(user_aircraft_TW_input.altitude_horiz_accel);

        double accelMs = conv_knts_to_ms(user_aircraft_TW_input.velocity_accel);

        double q_accel = 0.5 * user_aircraft_TW_input.rho_horiz_accel *
                Math.pow(accelMs, 2);

        double[] C_L_accel = new double[size];

        double[] C_D_accel = new double[size];

        double[] Thrust_to_Weight_horiz_accel = new double[size];

        for (int i = 0; i < size; i++) {
            C_L_accel[i] = Wing_loading[i] / q_accel;

            C_D_accel[i] = TW.C_D0[i] + TW.K_1[i] * Math.pow(C_L_accel[i], 2) + TW.K_2[i] * C_L_accel[i];

            Thrust_to_Weight_horiz_accel[i] = (q_accel * C_D_accel[i]) / Wing_loading[i]
                    + user_aircraft_TW_input.accel_horiz / Gravity;
        }

        user_aircraft_TW_input.rho_approach = altitude_find_rho(user_aircraft_TW_input.altitude_approach);

        double approachMs = conv_knts_to_ms(user_aircraft_TW_input.velocity_approach);

        double velocity_stall_approach = approachMs /
                user_aircraft_TW_input.K_approach;

        double q_approach = 0.5 * user_aircraft_TW_input.rho_approach *
                Math.pow(velocity_stall_approach, 2);

        double Wing_loading_approach = q_approach * user_aircraft_TW_input.C_Lmax_approach;

        TW.Takeoff_constraint = Thrust_to_Weight_TO;

        TW.Climb_constraint = Thrust_to_Weight_climb;

        TW.Cruise_constraint = Thrust_to_Weight_cruise;

        TW.Turn_constraint = Thrust_to_Weight_turn;

        TW.Horizontal_acceleration_constraint = Thrust_to_Weight_horiz_accel;

        TW.Approach_wing_loading_constraint = Wing_loading_approach;

        TW.Wing_loading_x_axis = Wing_loading;

        TW.q_TO = new double[size];

        for (int i = 0; i < size; i++) {
            TW.q_TO[i] = 0.5 * user_aircraft_TW_input.rho_TO * Math.pow(TW.velocity_TO[i], 2);
        }

        TW.rho_cruise = user_aircraft_TW_input.rho_cruise;

        TW.velocity_cruise = cruiseMs;

        for (int i = 0; i < size; i++) {
            if (!Double.isFinite(TW.Takeoff_constraint[i]) || !Double.isFinite(TW.Climb_constraint[i]) ||
                    !Double.isFinite(TW.Cruise_constraint[i]) || !Double.isFinite(TW.Turn_constraint[i]) ||
                    !Double.isFinite(TW.Horizontal_acceleration_constraint[i]))
                throw new IllegalArgumentException("T/W calculation produced a non-finite value. Check speeds, altitude and geometry.");
        }
        return TW;
    }

    public static double altitude_find_rho(double altitude) {

        double rho_SL = 1.225;
        double Gravity = 9.80665;
        double temp_SL = 288.15;
        double temp_lapse_rate = 0.0065;
        double air_gas = 287.05;

        double rho = rho_SL
                * Math.pow(1 - (temp_lapse_rate * altitude) / temp_SL, (Gravity / (air_gas * temp_lapse_rate)) - 1);

        return rho;
    }

    public static double conv_knts_to_ms(double velocity_knots) {

        double velocity_ms = velocity_knots * 0.5144;

        return velocity_ms;

    }

}
