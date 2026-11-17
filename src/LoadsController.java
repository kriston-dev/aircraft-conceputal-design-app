package com.kriston.test1;
import java.io.IOException;
import javafx.fxml.FXML;
import javafx.scene.layout.GridPane;
import com.kriston.test1.master.Aircraft_constraint_states;

public class LoadsController {
    @FXML private GridPane formGrid;
    private FormFields form;
    private static final String[][] SPECS = {
        {"Propeller_mass", "Propeller mass (kg)"},
        {"X_propeller", "X propeller (m from nose)"},
        {"Engine_mass", "Engine mass (kg)"},
        {"X_engine", "X engine (m from nose)"},
        {"Fuselage_mass", "Fuselage mass (kg)"},
        {"X_fuselage", "X fuselage (m from nose)"},
        {"Wing_mass", "Wing mass (kg)"},
        {"X_wing", "X wing (m from nose)"},
        {"HS_mass", "HS mass (kg)"},
        {"X_HS", "X HS (m from nose)"},
        {"VS_mass", "VS mass (kg)"},
        {"X_VS", "X VS (m from nose)"},
        {"Landing_main_gear_mass", "Landing main gear mass (kg)"},
        {"X_main_landing_gear", "X main landing gear (m from nose)"},
        {"Landing_nose_gear_mass", "Landing nose gear mass (kg)"},
        {"X_nose_landing_gear", "X nose landing gear (m from nose)"},
        {"Avionics_mass", "Avionics mass (kg)"},
        {"X_avionics", "X avionics (m from nose)"},
        {"Battery_mass", "Battery mass (kg)"},
        {"X_battery", "X battery (m from nose)"},
        {"Fuel_mass", "Fuel mass (kg)"},
        {"X_fuel", "X fuel (m from nose)"},
        {"Pilot_mass", "Pilot mass (kg)"},
        {"X_pilot", "X pilot (m from nose)"},
        {"Front_passenger_mass", "Front passenger mass (kg)"},
        {"X_front_passenger", "X front passenger (m from nose)"},
        {"Rear_passenger_mass", "Rear passenger mass (kg)"},
        {"X_rear_passenger", "X rear passenger (m from nose)"},
        {"Baggage_mass", "Baggage mass (kg)"},
        {"X_baggage", "X baggage (m from nose)"},
        {"min_static_margin", "min static margin"},
        {"C_M_AC_TO", "C M AC (takeoff)"},
        {"tail_incidence", "tail incidence (deg)"},
        {"wing_incidence", "wing incidence (deg)"},
        {"max_elevator_up", "max elevator up (deg)"},
        {"elevator_efficiency", "elevator efficiency"},
        {"alpha_L0_wing", "alpha L0 wing (deg)"},
        {"AoA_L0_HS", "AoA L0 HS (deg)"},
        {"C_L_AoA_TO", "C L AoA (takeoff)"},
        {"C_M_AoA_TO", "C M AoA (takeoff)"},
        {"downwash_TO", "downwash (takeoff) (deg)"},
        {"C_M0", "C M0"},
        {"C_M_delta_e", "C M delta e"},
        {"limit_load_factor", "limit load factor"},
        {"gust_velocity", "gust velocity (m/s)"},
        {"gust_alt", "gust alt (m)"},
        {"velocity_aircraft_gust", "velocity aircraft gust (m/s)"},
        {"touchdown_sink_rate", "touchdown sink rate (m/s)"},
        {"gear_effective_stroke", "gear effective stroke (m)"}
    };
    @FXML private void initialize() {
        form = new FormFields(formGrid, SPECS, master.user_aircraft_loads_input, master.hasLoadsInput);
        if (!master.hasLoadsInput && master.datcomCoefficients != null) {
            DatcomParser.Coefficients data = master.datcomCoefficients;
            if (Double.isFinite(data.claPerDegree())) form.setValue("C_L_AoA_TO", data.claPerDegree());
            if (Double.isFinite(data.cmaPerDegree())) form.setValue("C_M_AoA_TO", data.cmaPerDegree());
            if (Double.isFinite(data.downwashDeg())) form.setValue("downwash_TO", data.downwashDeg());
            if (Double.isFinite(master.datcomCm0)) form.setValue("C_M0", master.datcomCm0);
        }
    }
    @FXML private void calculate() throws IOException {
        try {
            if (master.ST == null) throw new IllegalArgumentException("Calculate stability and trim first.");
            master.user_aircraft_loads_input = form.collect(LoadsAircraftInput.class);
            App.changeState(Aircraft_constraint_states.CALCULATE_LOADS);
        } catch (IllegalArgumentException e) { UI.error(e.getMessage()); }
    }
    @FXML private void back() throws IOException { App.changeState(master.ST != null ? Aircraft_constraint_states.DISPLAY_ST : Aircraft_constraint_states.MAIN_MENU); }
    @FXML private void home() throws IOException { App.changeState(Aircraft_constraint_states.MAIN_MENU); }
}
