package com.kriston.test1;

import java.io.IOException;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import com.kriston.test1.master.Aircraft_constraint_states;

public class App extends Application {
    private static Scene scene;
    public static Aircraft_constraint_states currState = Aircraft_constraint_states.MAIN_MENU;

    @Override
    public void start(Stage stage) throws IOException {
        scene = new Scene(loadFXML("mainMenu"), 960, 680);
        stage.setTitle("Aircraft Conceptual Designer");
        stage.setScene(scene);
        stage.setMaximized(true);
        stage.show();
    }

    public static void setRoot(String fxml) throws IOException {
        scene.setRoot(loadFXML(fxml));
    }

    private static Parent loadFXML(String fxml) throws IOException {
        return new FXMLLoader(App.class.getResource(fxml + ".fxml")).load();
    }

    public static void changeState(Aircraft_constraint_states state) throws IOException {
        currState = state;
        switch (state) {
            case MAIN_MENU -> setRoot("mainMenu");
            case GET_TW_AIRCRAFT_DATA -> setRoot("get_tw_data_disp");
            case CALCULATE_TW -> {
                master.main(state);
                changeState(Aircraft_constraint_states.GRAPH_TW);
            }
            case GRAPH_TW -> {
                if (master.TW == null) master.main(Aircraft_constraint_states.CALCULATE_TW);
                setRoot("graphTW");
            }
            case SAVED_TW_AIRCRAFT_DATA -> setRoot("saved_tw_data_disp");
            case GET_ST_AIRCRAFT_DATA -> setRoot("stInput");
            case CALCULATE_ST -> {
                master.main(state);
                master.hasSTInput = true;
                changeState(Aircraft_constraint_states.DISPLAY_ST);
            }
            case DISPLAY_ST -> setRoot("designResults");
            case GET_LOADS_AIRCRAFT_DATA -> setRoot("loadsInput");
            case CALCULATE_LOADS -> {
                master.main(state);
                master.hasLoadsInput = true;
                changeState(Aircraft_constraint_states.DISPLAY_LOADS);
            }
            case DISPLAY_LOADS -> setRoot("designResults");
            case DATCOM -> setRoot("datcom");
        }
    }

    public static void main(String[] args) {
        launch();
    }
}
