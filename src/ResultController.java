package com.kriston.test1;

import java.io.IOException;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import com.kriston.test1.master.Aircraft_constraint_states;

public class ResultController {
    @FXML private Label resultTitle;
    @FXML private TextArea output;
    @FXML private void initialize() {
        boolean stability = App.currState == Aircraft_constraint_states.DISPLAY_ST;
        resultTitle.setText(stability ? "Stability and Trim Results" : "Aircraft Loads Results");
        output.setText(UI.display(stability ? master.ST : master.loads));
        if (!stability && master.loads != null) {
            if (master.loads.turnExceedsLimit) output.appendText("\nWARNING: Turn load factor exceeds the limit load factor.\n");
            if (master.loads.turnExceedsUltimate) output.appendText("WARNING: Turn load factor exceeds ultimate load factor.\n");
        }
    }
    @FXML private void next() throws IOException {
        App.changeState(App.currState == Aircraft_constraint_states.DISPLAY_ST
                ? Aircraft_constraint_states.GET_LOADS_AIRCRAFT_DATA : Aircraft_constraint_states.DATCOM);
    }
    @FXML private void edit() throws IOException {
        App.changeState(App.currState == Aircraft_constraint_states.DISPLAY_ST
                ? Aircraft_constraint_states.GET_ST_AIRCRAFT_DATA : Aircraft_constraint_states.GET_LOADS_AIRCRAFT_DATA);
    }
    @FXML private void datcom() throws IOException { App.changeState(Aircraft_constraint_states.DATCOM); }
    @FXML private void save() {
        javafx.scene.control.TextInputDialog dialog = new javafx.scene.control.TextInputDialog();
        dialog.setHeaderText("Save aircraft design");
        dialog.setContentText("Project name:");
        dialog.showAndWait().ifPresent(name -> {
            try { ProjectStore.save(name); } catch (Exception e) { UI.error(e.getMessage()); }
        });
    }
    @FXML private void home() throws IOException { App.changeState(Aircraft_constraint_states.MAIN_MENU); }
}
