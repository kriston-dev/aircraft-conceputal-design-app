package com.kriston.test1;
import java.io.IOException;
import javafx.fxml.FXML;
import javafx.scene.control.TextField;
import com.kriston.test1.master.Aircraft_constraint_states;

public class TWDataInputController {
    @FXML private TextField Engine_power_HPInput;
    @FXML private TextField SpanInput;
    @FXML private TextField Wing_area_rawInput;
    @FXML private TextField Sweep_angleInput;
    @FXML private TextField Mass_without_wing_skinInput;
    @FXML private TextField Wing_material_densityInput;
    @FXML private TextField Wing_skin_thicknessInput;
    @FXML private TextField C_DminInput;
    @FXML private TextField C_LminInput;
    @FXML private TextField C_Lmax_TOInput;
    @FXML private TextField S_GInput;
    @FXML private TextField K_TOInput;
    @FXML private TextField Rolling_friction_coefficientInput;
    @FXML private TextField Propeller_efficiency_TOInput;
    @FXML private TextField altitude_TOInput;
    @FXML private TextField Fuel_spent_ground_to_TOInput;
    @FXML private TextField Fuel_mass_per_gallonInput;
    @FXML private TextField rate_of_climbInput;
    @FXML private TextField velocity_climbInput;
    @FXML private TextField altitude_climbInput;
    @FXML private TextField velocity_cruiseInput;
    @FXML private TextField altitude_cruiseInput;
    @FXML private TextField radius_turnInput;
    @FXML private TextField altitude_turnInput;
    @FXML private TextField C_Lmax_turnInput;
    @FXML private TextField K_turnInput;
    @FXML private TextField velocity_accelInput;
    @FXML private TextField accel_horizInput;
    @FXML private TextField altitude_horiz_accelInput;
    @FXML private TextField velocity_approachInput;
    @FXML private TextField K_approachInput;
    @FXML private TextField C_Lmax_approachInput;
    @FXML private TextField altitude_approachInput;

    @FXML private void initialize() {
        TWAircraftInput data = master.user_aircraft_TW_input;
        if (data.Wing_area_raw > 0) {
            Engine_power_HPInput.setText(Double.toString(data.Engine_power_HP));
            SpanInput.setText(Double.toString(data.Span));
            Wing_area_rawInput.setText(Double.toString(data.Wing_area_raw));
            Sweep_angleInput.setText(Double.toString(data.Sweep_angle));
            Mass_without_wing_skinInput.setText(Double.toString(data.Mass_without_wing_skin));
            Wing_material_densityInput.setText(Double.toString(data.Wing_material_density));
            Wing_skin_thicknessInput.setText(Double.toString(data.Wing_skin_thickness));
            C_DminInput.setText(Double.toString(data.C_Dmin));
            C_LminInput.setText(Double.toString(data.C_Lmin));
            C_Lmax_TOInput.setText(Double.toString(data.C_Lmax_TO));
            S_GInput.setText(Double.toString(data.S_G));
            K_TOInput.setText(Double.toString(data.K_TO));
            Rolling_friction_coefficientInput.setText(Double.toString(data.Rolling_friction_coefficient));
            Propeller_efficiency_TOInput.setText(Double.toString(data.Propeller_efficiency_TO));
            altitude_TOInput.setText(Double.toString(data.altitude_TO));
            Fuel_spent_ground_to_TOInput.setText(Double.toString(data.Fuel_spent_ground_to_TO));
            Fuel_mass_per_gallonInput.setText(Double.toString(data.Fuel_mass_per_gallon));
            rate_of_climbInput.setText(Double.toString(data.rate_of_climb));
            velocity_climbInput.setText(Double.toString(data.velocity_climb));
            altitude_climbInput.setText(Double.toString(data.altitude_climb));
            velocity_cruiseInput.setText(Double.toString(data.velocity_cruise));
            altitude_cruiseInput.setText(Double.toString(data.altitude_cruise));
            radius_turnInput.setText(Double.toString(data.radius_turn));
            altitude_turnInput.setText(Double.toString(data.altitude_turn));
            C_Lmax_turnInput.setText(Double.toString(data.C_Lmax_turn));
            K_turnInput.setText(Double.toString(data.K_turn));
            velocity_accelInput.setText(Double.toString(data.velocity_accel));
            accel_horizInput.setText(Double.toString(data.accel_horiz));
            altitude_horiz_accelInput.setText(Double.toString(data.altitude_horiz_accel));
            velocity_approachInput.setText(Double.toString(data.velocity_approach));
            K_approachInput.setText(Double.toString(data.K_approach));
            C_Lmax_approachInput.setText(Double.toString(data.C_Lmax_approach));
            altitude_approachInput.setText(Double.toString(data.altitude_approach));
        }
    }

    private double parse(TextField input, String label) {
        String text = input.getText().trim();
        if (text.isEmpty()) throw new IllegalArgumentException("Enter " + label);
        try {
            double value = Double.parseDouble(text);
            if (!Double.isFinite(value)) throw new IllegalArgumentException("Invalid " + label);
            return value;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Enter a valid number for " + label);
        }
    }

    @FXML private void handleTWGraph() throws IOException {
        try {
            TWAircraftInput data = new TWAircraftInput();
            data.Engine_power_HP = parse(Engine_power_HPInput, "Engine power (HP)");
            data.Span = parse(SpanInput, "Reference wing span (m)");
            data.Wing_area_raw = parse(Wing_area_rawInput, "Starting wing area (m²)");
            data.Sweep_angle = parse(Sweep_angleInput, "Wing sweep angle (deg)");
            data.Mass_without_wing_skin = parse(Mass_without_wing_skinInput, "Mass without wing skin (kg)");
            data.Wing_material_density = parse(Wing_material_densityInput, "Wing skin density (kg/m³)");
            data.Wing_skin_thickness = parse(Wing_skin_thicknessInput, "Wing skin thickness (m)");
            data.C_Dmin = parse(C_DminInput, "Minimum drag coefficient C_Dmin");
            data.C_Lmin = parse(C_LminInput, "Lift coefficient at minimum drag C_Lmin");
            data.C_Lmax_TO = parse(C_Lmax_TOInput, "Maximum takeoff lift coefficient");
            data.S_G = parse(S_GInput, "Takeoff ground roll distance (m)");
            data.K_TO = parse(K_TOInput, "Takeoff stall speed factor");
            data.Rolling_friction_coefficient = parse(Rolling_friction_coefficientInput, "Rolling friction coefficient");
            data.Propeller_efficiency_TO = parse(Propeller_efficiency_TOInput, "Takeoff propeller efficiency");
            data.altitude_TO = parse(altitude_TOInput, "Takeoff altitude (m)");
            data.Fuel_spent_ground_to_TO = parse(Fuel_spent_ground_to_TOInput, "Fuel consumed before/during takeoff (gal)");
            data.Fuel_mass_per_gallon = parse(Fuel_mass_per_gallonInput, "Fuel mass per gallon (kg/gal)");
            data.rate_of_climb = parse(rate_of_climbInput, "Required rate of climb (m/s)");
            data.velocity_climb = parse(velocity_climbInput, "Climb airspeed (knots)");
            data.altitude_climb = parse(altitude_climbInput, "Climb altitude (m)");
            data.velocity_cruise = parse(velocity_cruiseInput, "Cruise airspeed (knots)");
            data.altitude_cruise = parse(altitude_cruiseInput, "Cruise altitude (m)");
            data.radius_turn = parse(radius_turnInput, "Turn radius (m)");
            data.altitude_turn = parse(altitude_turnInput, "Turn altitude (m)");
            data.C_Lmax_turn = parse(C_Lmax_turnInput, "Maximum turn lift coefficient");
            data.K_turn = parse(K_turnInput, "Turn stall speed factor");
            data.velocity_accel = parse(velocity_accelInput, "Horizontal acceleration airspeed (knots)");
            data.accel_horiz = parse(accel_horizInput, "Required horizontal acceleration (m/s²)");
            data.altitude_horiz_accel = parse(altitude_horiz_accelInput, "Horizontal acceleration altitude (m)");
            data.velocity_approach = parse(velocity_approachInput, "Approach airspeed (knots)");
            data.K_approach = parse(K_approachInput, "Approach stall speed factor");
            data.C_Lmax_approach = parse(C_Lmax_approachInput, "Maximum approach lift coefficient");
            data.altitude_approach = parse(altitude_approachInput, "Approach altitude (m)");
            if (data.Span <= 0 || data.Wing_area_raw <= 0 || data.S_G <= 0 ||
                    data.C_Lmax_TO <= 0 || data.K_TO <= 0 || data.K_approach <= 0 ||
                    data.C_Lmax_turn <= 0 || data.C_Lmax_approach <= 0 ||
                    data.radius_turn <= 0 || data.velocity_climb <= 0 ||
                    data.velocity_cruise <= 0 || data.velocity_accel <= 0 ||
                    data.velocity_approach <= 0 || data.Mass_without_wing_skin <= 0 ||
                    data.Wing_skin_thickness < 0 || data.Wing_material_density <= 0)
                throw new IllegalArgumentException("Enter positive geometry, masses, speeds and lift factors; wing skin thickness cannot be negative.");
            master.user_aircraft_TW_input = data;
            master.selectedWingArea = Double.NaN;
            master.ST = null;
            master.loads = null;
            master.hasSTInput = false;
            master.hasLoadsInput = false;
            master.datcomCoefficients = null;
            master.datcomCm0 = Double.NaN;
            App.changeState(Aircraft_constraint_states.CALCULATE_TW);
        } catch (IllegalArgumentException e) {
            UI.error(e.getMessage());
        }
    }

    @FXML private void back() throws IOException { App.changeState(Aircraft_constraint_states.MAIN_MENU); }
}
