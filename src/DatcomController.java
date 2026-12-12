package com.kriston.test1;

import java.io.IOException;
import java.nio.file.Path;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.stage.FileChooser;
import com.kriston.test1.master.Aircraft_constraint_states;

public class DatcomController {
    @FXML private GridPane formGrid;
    @FXML private TextField executablePath;
    @FXML private TextField wingAirfoil;
    @FXML private TextField horizontalAirfoil;
    @FXML private TextField verticalAirfoil;
    @FXML private TextArea output;
    @FXML private Label status;
    @FXML private Button runButton;
    @FXML private TextField takeoffAoa;
    private java.util.List<DatcomParser.Coefficients> coefficients = java.util.List.of();
    private FormFields form;
    private final DatcomWrapper wrapper = new DatcomWrapper();

    private static final String[][] SPECS = {
        {"mach","Mach number (subsonic)"},
        {"altitudeM","Flight altitude (m)"},
        {"alphaStartDeg","Starting AoA (deg)"},
        {"alphaStepDeg","AoA increment (deg)"},
        {"alphaCount","Number of AoA samples"},
        {"wingAreaM2","Wing area (m²)"},
        {"wingSpanM","Wing span (m)"},
        {"macM","Mean aerodynamic chord (m)"},
        {"wingRootChordM","Wing root chord (m)"},
        {"wingTipChordM","Wing tip chord (m)"},
        {"wingSweepDeg","Wing sweep (deg)"},
        {"xCgM","Center of gravity x (m from nose)"},
        {"xWingM","Wing root x (m from nose)"},
        {"xHorizontalTailM","Horizontal tail x (m from nose)"},
        {"xVerticalTailM","Vertical tail x (m from nose)"},
        {"horizontalRootChordM","Horizontal tail root chord (m)"},
        {"horizontalTipChordM","Horizontal tail tip chord (m)"},
        {"horizontalSpanM","Horizontal tail span (m)"},
        {"verticalRootChordM","Vertical tail root chord (m)"},
        {"verticalTipChordM","Vertical tail tip chord (m)"},
        {"verticalSpanM","Vertical tail height (m)"},
        {"horizontalSweepDeg","Horizontal tail sweep (deg)"},
        {"verticalSweepDeg","Vertical tail sweep (deg)"}
    };

    @FXML private void initialize() {
        DatcomWrapper.Parameters params = new DatcomWrapper.Parameters();
        if (master.ST != null) {
            stResults st = master.ST;
            params.wingAreaM2 = master.user_aircraft_ST_input.Wing_area;
            params.wingSpanM = master.user_aircraft_TW_input.Span;
            params.macM = st.MAC_ref;
            params.wingRootChordM = st.root_chord;
            params.wingTipChordM = st.tip_chord;
            params.wingSweepDeg = master.user_aircraft_TW_input.Sweep_angle;
            params.xWingM = master.user_aircraft_ST_input.X_wing_root_LE;
            params.xHorizontalTailM = st.X_AC + st.Tail_moment_arm;
            params.xVerticalTailM = params.xHorizontalTailM;
            params.horizontalSpanM = st.HS_Span;
            params.verticalSpanM = st.VS_Span;
            params.horizontalRootChordM = st.HS_Wing_area / st.HS_Span;
            params.horizontalTipChordM = params.horizontalRootChordM;
            params.verticalRootChordM = st.VS_Wing_area / st.VS_Span;
            params.verticalTipChordM = params.verticalRootChordM;
        }
        if (master.loads != null) {
            params.xCgM = master.loads.X_CG;
            takeoffAoa.setText(Double.toString(master.loads.AoA_TO));
        } else {
            takeoffAoa.setText("0");
        }
        form = new FormFields(formGrid, SPECS, params, true);
        output.setText("Set the DATCOM executable, review aircraft geometry, and click Run.\n" +
                "This starter deck includes the wing and tails; fuselage and control-surface inputs are not yet modeled.");
    }

    @FXML private void browse() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Choose the Digital DATCOM executable");
        java.io.File file = chooser.showOpenDialog(executablePath.getScene().getWindow());
        if (file != null) executablePath.setText(file.getAbsolutePath());
    }

    @FXML private void preview() {
        coefficients = java.util.List.of();
        try {
            DatcomWrapper.Parameters p = form.collect(DatcomWrapper.Parameters.class);
            output.setText(wrapper.createInput(p,wingAirfoil.getText().trim(),
                    horizontalAirfoil.getText().trim(),verticalAirfoil.getText().trim()));
            status.setText("Generated for005.dat preview (no DATCOM run yet)");
        } catch (IllegalArgumentException e) { UI.error(e.getMessage()); }
    }

    @FXML private void run() {
        try {
            DatcomWrapper.Parameters p = form.collect(DatcomWrapper.Parameters.class);
            Path executable = Path.of(executablePath.getText().trim());
            String w = wingAirfoil.getText().trim(), h = horizontalAirfoil.getText().trim(), v = verticalAirfoil.getText().trim();
            wrapper.createInput(p,w,h,v);
            coefficients = java.util.List.of();
            runButton.setDisable(true);
            status.setText("Running Digital DATCOM...");
            Task<DatcomWrapper.Result> job = new Task<>() {
                @Override protected DatcomWrapper.Result call() throws Exception {
                    return wrapper.runDatcom(executable,p,w,h,v);
                }
            };
            job.setOnSucceeded(e -> {
                DatcomWrapper.Result result = job.getValue();
                coefficients = DatcomParser.parse(result.outputFile());
                output.setText(result.outputFile() + DatcomParser.summary(coefficients));
                status.setText("Completed; parsed " + coefficients.size() + " coefficient rows. Files in " + result.runDirectory());
                runButton.setDisable(false);
            });
            job.setOnFailed(e -> {
                runButton.setDisable(false);
                status.setText("DATCOM failed");
                UI.error(job.getException().getMessage());
            });
            Thread worker = new Thread(job,"digital-datcom-run");
            worker.setDaemon(true);
            worker.start();
        } catch (IllegalArgumentException e) { UI.error(e.getMessage()); }
    }

    @FXML private void applyToLoads() throws IOException {
        try {
            if (master.ST == null) throw new IllegalArgumentException("Calculate stability and trim before applying DATCOM outputs to loads.");
            double aoa = Double.parseDouble(takeoffAoa.getText().trim());
            DatcomParser.Coefficients selected = DatcomParser.exactAoA(coefficients, aoa);
            if (!Double.isFinite(selected.claPerDegree()) || !Double.isFinite(selected.cmaPerDegree()))
                throw new IllegalArgumentException("DATCOM did not provide CLA and CMA at that angle of attack.");
            master.datcomCoefficients = selected;
            master.datcomCm0 = Double.NaN;
            for (DatcomParser.Coefficients row : coefficients)
                if (Math.abs(row.alphaDeg()) < 1e-6 && Double.isFinite(row.cm())) {
                    master.datcomCm0 = row.cm();
                    break;
                }
            App.changeState(Aircraft_constraint_states.GET_LOADS_AIRCRAFT_DATA);
        } catch (NumberFormatException e) { UI.error("Enter a valid takeoff AoA."); }
          catch (IllegalArgumentException e) { UI.error(e.getMessage()); }
    }

    @FXML private void home() throws IOException { App.changeState(Aircraft_constraint_states.MAIN_MENU); }
}
