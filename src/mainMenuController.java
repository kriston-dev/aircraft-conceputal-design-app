package com.kriston.test1;

import java.io.IOException;
import javafx.fxml.FXML;
import com.kriston.test1.master.Aircraft_constraint_states;

public class mainMenuController {
    @FXML private void getTW() throws IOException { App.changeState(Aircraft_constraint_states.GET_TW_AIRCRAFT_DATA); }
    @FXML private void getTwDocs() throws IOException { App.changeState(Aircraft_constraint_states.SAVED_TW_AIRCRAFT_DATA); }
    @FXML private void getDatcom() throws IOException { App.changeState(Aircraft_constraint_states.DATCOM); }
    @FXML private void getStability() throws IOException { if (!Double.isFinite(master.selectedWingArea)) { UI.error("Calculate T/W and select a feasible point before stability/trim."); return; } App.changeState(Aircraft_constraint_states.GET_ST_AIRCRAFT_DATA); }
    @FXML private void getLoads() throws IOException { if (master.ST == null) { UI.error("Calculate stability/trim before aircraft loads."); return; } App.changeState(Aircraft_constraint_states.GET_LOADS_AIRCRAFT_DATA); }
}
