package com.kriston.test1;

import java.io.IOException;
import javafx.fxml.FXML;
import javafx.geometry.Point2D;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.control.TextInputDialog;
import com.kriston.test1.master.Aircraft_constraint_states;

public class graphTWController {
    @FXML private LineChart<Number, Number> lineChart;
    @FXML private NumberAxis xAxis;
    @FXML private NumberAxis yAxis;
    @FXML private Label coordinateLabel;
    @FXML private Label selectionLabel;

    @FXML private void initialize() {
        twResults t = master.TW;
        if (t == null) return;
        lineChart.setCreateSymbols(false);
        lineChart.setAnimated(false);
        plot("Takeoff", t.Wing_loading_x_axis, t.Takeoff_constraint);
        plot("Climb", t.Wing_loading_x_axis, t.Climb_constraint);
        plot("Cruise", t.Wing_loading_x_axis, t.Cruise_constraint);
        plot("Turn", t.Wing_loading_x_axis, t.Turn_constraint);
        plot("Horizontal Acceleration", t.Wing_loading_x_axis, t.Horizontal_acceleration_constraint);
        double top = 0.5;
        for (double[] curve : new double[][] { t.Takeoff_constraint, t.Climb_constraint,
                t.Cruise_constraint, t.Turn_constraint, t.Horizontal_acceleration_constraint }) {
            for (double v : curve) if (Double.isFinite(v)) top = Math.max(top, v * 1.25);
        }
        plot("Approach limit", new double[]{ t.Approach_wing_loading_constraint,
                t.Approach_wing_loading_constraint }, new double[]{0, top});
        if (Double.isFinite(master.selectedWingArea)) {
            selectionLabel.setText(String.format("Selected: W/S %.2f N/m² | T/W %.4f | Wing area %.3f m²",
                    master.selectedWingLoading, master.selectedTW, master.selectedWingArea));
        }
        lineChart.setOnMouseMoved(event -> {
            double[] coord = convert(event.getSceneX(), event.getSceneY());
            if (coord != null) coordinateLabel.setText(String.format("Cursor: W/S %.2f N/m²  |  T/W %.4f", coord[0], coord[1]));
            else coordinateLabel.setText("Move over the plot; click a feasible point above every curve");
        });
        lineChart.setOnMouseClicked(event -> {
            double[] coord = convert(event.getSceneX(), event.getSceneY());
            if (coord == null) return;
            try {
                master.selectDesign(coord[0], coord[1]);
                selectionLabel.setText(String.format("Selected: W/S %.2f N/m² | T/W %.4f | Wing area %.3f m²",
                        master.selectedWingLoading, master.selectedTW, master.selectedWingArea));
            } catch (IllegalArgumentException e) {
                selectionLabel.setText("Not feasible: " + e.getMessage());
            }
        });
    }

    private double[] convert(double sceneX, double sceneY) {
        Point2D x = xAxis.sceneToLocal(sceneX, sceneY);
        Point2D y = yAxis.sceneToLocal(sceneX, sceneY);
        if (x.getX() < 0 || x.getX() > xAxis.getWidth() ||
                y.getY() < 0 || y.getY() > yAxis.getHeight()) return null;
        Number px = xAxis.getValueForDisplay(x.getX());
        Number py = yAxis.getValueForDisplay(y.getY());
        if (px == null || py == null) return null;
        return new double[] { px.doubleValue(), py.doubleValue() };
    }

    private void plot(String name, double[] xs, double[] ys) {
        XYChart.Series<Number,Number> series = new XYChart.Series<>();
        series.setName(name);
        for (int i = 0; i < Math.min(xs.length, ys.length); i++)
            if (Double.isFinite(xs[i]) && Double.isFinite(ys[i]))
                series.getData().add(new XYChart.Data<>(xs[i], ys[i]));
        lineChart.getData().add(series);
    }

    @FXML private void continueST() throws IOException {
        if (!Double.isFinite(master.selectedWingArea)) {
            UI.error("Click a feasible design point above every T/W curve and left of the approach limit first.");
            return;
        }
        App.changeState(Aircraft_constraint_states.GET_ST_AIRCRAFT_DATA);
    }
    @FXML private void save() {
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Save aircraft");
        dialog.setHeaderText("Save design inputs");
        dialog.setContentText("Project name:");
        dialog.showAndWait().ifPresent(name -> {
            try { ProjectStore.save(name); selectionLabel.setText("Saved: " + name); }
            catch (Exception e) { UI.error(e.getMessage()); }
        });
    }
    @FXML private void back() throws IOException { App.changeState(Aircraft_constraint_states.GET_TW_AIRCRAFT_DATA); }
    @FXML private void home() throws IOException { App.changeState(Aircraft_constraint_states.MAIN_MENU); }
}
