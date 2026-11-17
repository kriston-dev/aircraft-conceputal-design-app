package com.kriston.test1;

import java.io.IOException;
import java.nio.file.Path;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ListView;
import javafx.scene.control.ButtonType;
import com.kriston.test1.master.Aircraft_constraint_states;

public class SavedController {
    @FXML private ListView<Path> projects;
    @FXML private void initialize() { refresh(); }
    private void refresh() {
        try { projects.getItems().setAll(ProjectStore.projects()); }
        catch (IOException e) { UI.error(e.getMessage()); }
    }
    @FXML private void open() throws IOException {
        Path file = projects.getSelectionModel().getSelectedItem();
        if (file == null) { UI.error("Select a saved project."); return; }
        try {
            ProjectStore.load(file);
            App.changeState(Aircraft_constraint_states.GRAPH_TW);
        } catch (IllegalArgumentException | IOException e) { UI.error(e.getMessage()); }
    }
    @FXML private void delete() {
        Path file = projects.getSelectionModel().getSelectedItem();
        if (file == null) return;
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, "Delete " + file.getFileName() + "?", ButtonType.YES, ButtonType.NO);
        confirm.showAndWait().ifPresent(choice -> {
            if (choice == ButtonType.YES) {
                try { ProjectStore.delete(file); refresh(); }
                catch (IOException e) { UI.error(e.getMessage()); }
            }
        });
    }
    @FXML private void home() throws IOException { App.changeState(Aircraft_constraint_states.MAIN_MENU); }
}
