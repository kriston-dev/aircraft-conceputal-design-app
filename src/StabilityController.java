package com.kriston.test1;
import java.io.IOException;
import javafx.fxml.FXML;
import javafx.scene.layout.GridPane;
import com.kriston.test1.master.Aircraft_constraint_states;

public class StabilityController {
    @FXML private GridPane formGrid;
    private FormFields form;
    private static final String[][] SPECS = {
        {"Wing_area", "Selected wing area (m²)"},
        {"Horizontal_tail_volume_coeff", "Horizontal tail volume coefficient"},
        {"Vertical_tail_volume_coeff", "Vertical tail volume coefficient"},
        {"Cockpit_radius", "Cockpit radius (m)"},
        {"Fuselage_radius_near_tail", "Rear fuselage radius (m)"},
        {"AR_HS", "Horizontal stabilizer aspect ratio"},
        {"AR_VS", "Vertical stabilizer aspect ratio"},
        {"TR", "Reference wing taper ratio"},
        {"tail_efficiency", "Horizontal tail efficiency (0 to 1)"},
        {"X_wing_root_LE", "Wing root leading-edge x from nose (m)"},
        {"desire_TW", "Selected thrust-to-weight ratio"}
    };
    @FXML private void initialize() {
        form = new FormFields(formGrid, SPECS, master.user_aircraft_ST_input, master.hasSTInput);
        if (!master.hasSTInput && Double.isFinite(master.selectedWingArea)) {
            form.setValue("Wing_area", master.selectedWingArea);
            form.setValue("desire_TW", master.selectedTW);
        }
    }
    @FXML private void calculate() throws IOException {
        try {
            if (master.TW == null || !Double.isFinite(master.selectedWingArea))
                throw new IllegalArgumentException("Calculate T/W and choose a feasible point on its graph first.");
            master.user_aircraft_ST_input = form.collect(STAircraftInput.class);
            if (Math.abs(master.user_aircraft_ST_input.Wing_area-master.selectedWingArea) > 0.0001)
                throw new IllegalArgumentException("Wing area must match the selected T/W design. Select a different graph point to change it.");
            App.changeState(Aircraft_constraint_states.CALCULATE_ST);
        } catch (IllegalArgumentException e) { UI.error(e.getMessage()); }
    }
    @FXML private void back() throws IOException { App.changeState(master.TW != null ? Aircraft_constraint_states.GRAPH_TW : Aircraft_constraint_states.MAIN_MENU); }
    @FXML private void home() throws IOException { App.changeState(Aircraft_constraint_states.MAIN_MENU); }
}
