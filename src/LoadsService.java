package com.kriston.test1;
public class LoadsService {
    public static loadsResults calculate_loads(twResults TW, stResults ST, LoadsAircraftInput data,
            STAircraftInput stInput, TWAircraftInput twInput) {
        double[] mass = {
            data.Propeller_mass, data.Engine_mass, data.Fuselage_mass, data.Wing_mass,
            data.HS_mass, data.VS_mass, data.Landing_main_gear_mass, data.Landing_nose_gear_mass,
            data.Avionics_mass, data.Battery_mass, data.Fuel_mass, data.Pilot_mass,
            data.Front_passenger_mass, data.Rear_passenger_mass, data.Baggage_mass
        };
        double[] location = {
            data.X_propeller, data.X_engine, data.X_fuselage, data.X_wing,
            data.X_HS, data.X_VS, data.X_main_landing_gear, data.X_nose_landing_gear,
            data.X_avionics, data.X_battery, data.X_fuel, data.X_pilot,
            data.X_front_passenger, data.X_rear_passenger, data.X_baggage
        };
        loadsResults loads = new loadsResults();
        for (int i = 0; i < mass.length; i++) {
            if (mass[i] < 0) throw new IllegalArgumentException("Component masses cannot be negative.");
            loads.total_mass += mass[i];
            loads.X_CG += mass[i] * location[i];
        }
        if (loads.total_mass <= 0 || data.C_L_AoA_TO == 0 || data.C_M_delta_e == 0
                || data.gear_effective_stroke <= 0)
            throw new IllegalArgumentException("Check aircraft mass, aerodynamic derivatives and gear stroke.");
        loads.X_CG /= loads.total_mass;
        loads.static_margin = -data.C_M_AoA_TO / data.C_L_AoA_TO;
        loads.X_NP = loads.X_CG + loads.static_margin * ST.MAC_ref;
        loads.AFT_X_CG = loads.X_NP - data.min_static_margin * ST.MAC_ref;
        double downwash = Math.toRadians(data.downwash_TO);
        double wingZero = Math.toRadians(data.alpha_L0_wing);
        double tailZero = Math.toRadians(data.AoA_L0_HS);
        double tailIncidence = Math.toRadians(data.tail_incidence);
        double wingIncidence = Math.toRadians(data.wing_incidence);
        double weight = TW.Weight_TO[0];
        double qTo = TW.q_TO[0];
        loads.wing_pitching_moment = data.C_M_AC_TO * qTo * stInput.Wing_area * ST.MAC_ref;
        loads.X_tail_AC = ST.X_AC + ST.Tail_moment_arm;
        double wingLiftSlope = 2 * Math.PI * ST.wing_AR_ref /
                (2 + Math.sqrt(4 + ST.wing_AR_ref * ST.wing_AR_ref));
        double tailForce = 1.0;
        double aoa = 0.0;
        for (int i = 0; i < 100; i++) {
            double previous = tailForce;
            double wingLift = weight - tailForce;
            double clWing = wingLift / (qTo * stInput.Wing_area);
            double wingAoa = wingZero + clWing / wingLiftSlope;
            aoa = wingAoa - wingIncidence;
            double tailAoa = aoa + tailIncidence - downwash;
            double elevatorForward = -Math.toRadians(data.max_elevator_up);
            double clTail = ST.tail_lift_curve_slope *
                    (tailAoa - tailZero + data.elevator_efficiency * elevatorForward);
            tailForce = stInput.tail_efficiency * qTo * ST.HS_Wing_area * clTail;
            if (Math.abs(tailForce - previous) < 0.0001) break;
        }
        loads.tail_force = tailForce;
        loads.wing_ref_lift_required_TO = weight - tailForce;
        loads.AoA_TO = Math.toDegrees(aoa);
        loads.forward_X_CG = (ST.X_AC * loads.wing_ref_lift_required_TO +
                tailForce * loads.X_tail_AC - loads.wing_pitching_moment) /
                (loads.wing_ref_lift_required_TO + tailForce);
        loads.CG_range = loads.AFT_X_CG - loads.forward_X_CG;
        loads.elevator_deflection_trimmed = -(data.C_M0 + data.C_M_AoA_TO * loads.AoA_TO) / data.C_M_delta_e;
        loads.limit_load_force = data.limit_load_factor * weight;
        loads.ult_load_factor = 1.5 * data.limit_load_factor;
        loads.ult_load_force = 1.5 * loads.limit_load_force;
        loads.turnExceedsLimit = TW.update_load_factor[0] > data.limit_load_factor;
        loads.turnExceedsUltimate = TW.update_load_factor[0] > loads.ult_load_factor;
        double gravity = 9.80665;
        double rhoGust = master.altitude_find_rho(data.gust_alt);
        double wingLoading = weight / stInput.Wing_area;
        loads.mu_g = 2 * wingLoading / (rhoGust * ST.MAC_ref * ST.wing_lift_curve_slope * gravity);
        loads.gust_alleviation_factor = 0.88 * loads.mu_g / (5.3 + loads.mu_g);
        loads.delta_load_factor = (loads.gust_alleviation_factor * rhoGust *
                data.velocity_aircraft_gust * data.gust_velocity * ST.wing_lift_curve_slope) /
                (2 * wingLoading);
        loads.total_load_factor_pos = 1 + loads.delta_load_factor;
        loads.total_load_factor_neg = 1 - loads.delta_load_factor;
        loads.wing_load_factor = Math.max(TW.update_load_factor[0], loads.total_load_factor_pos);
        loads.moment_ref_wing_root = loads.wing_load_factor * weight * twInput.Span / 8;
        loads.landing_load_factor = 1 + data.touchdown_sink_rate * data.touchdown_sink_rate /
                (2 * gravity * data.gear_effective_stroke);
        loads.wheelbase = data.X_main_landing_gear - data.X_nose_landing_gear;
        if (loads.wheelbase == 0) throw new IllegalArgumentException("Nose and main gear locations must differ.");
        loads.main_weight_factor = (loads.X_CG - data.X_nose_landing_gear) / loads.wheelbase;
        loads.nose_weight_factor = (data.X_main_landing_gear - loads.X_CG) / loads.wheelbase;
        loads.main_gear_reaction_factor = loads.main_weight_factor * loads.landing_load_factor;
        loads.nose_gear_reaction_factor = loads.nose_weight_factor * loads.landing_load_factor;
        loads.landing_gear_vert_load = loads.landing_load_factor * weight;
        loads.Force_main_landing_gear_both = loads.main_weight_factor * loads.landing_gear_vert_load;
        loads.Force_main_landing_gear_each = loads.Force_main_landing_gear_both / 2;
        loads.Force_nose_landing_gear = loads.nose_gear_reaction_factor * weight;
        if (!Double.isFinite(loads.forward_X_CG) || !Double.isFinite(loads.moment_ref_wing_root))
            throw new IllegalArgumentException("Invalid loads calculation. Verify the input values.");
        return loads;
    }
}
