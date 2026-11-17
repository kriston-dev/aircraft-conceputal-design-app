package com.kriston.test1;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
//import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.stream.Stream;

public class ProjectStore {
    private static final Path ROOT = Path.of(System.getProperty("user.home"), ".aircraft-designer", "projects");

    public static Path save(String name) throws IOException {
        if (name == null || !name.matches("[\\p{L}\\p{N} _.-]{1,80}") || name.equals(".") || name.equals(".."))
            throw new IllegalArgumentException("Use a project name containing letters, numbers, spaces, periods, underscores or hyphens.");
        Files.createDirectories(ROOT);
        Properties props = new Properties();
        writeFields(props, "tw", master.user_aircraft_TW_input);
        if (master.hasSTInput) writeFields(props, "st", master.user_aircraft_ST_input);
        if (master.hasLoadsInput) writeFields(props, "loads", master.user_aircraft_loads_input);
        props.setProperty("hasST", Boolean.toString(master.hasSTInput));
        props.setProperty("hasLoads", Boolean.toString(master.hasLoadsInput));
        props.setProperty("selectedWingArea", Double.toString(master.selectedWingArea));
        props.setProperty("selectedWingLoading", Double.toString(master.selectedWingLoading));
        props.setProperty("selectedTW", Double.toString(master.selectedTW));
        Path target = ROOT.resolve(name + ".properties");
        try (OutputStream out = Files.newOutputStream(target, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING)) {
            props.store(out, "Aircraft Conceptual Designer project");
        }
        return target;
    }

    private static void writeFields(Properties properties, String prefix, Object data) {
        for (Field field : data.getClass().getFields()) {
            if (field.getType() != double.class) continue;
            try { properties.setProperty(prefix + "." + field.getName(), Double.toString(field.getDouble(data))); }
            catch (IllegalAccessException e) { throw new IllegalStateException(e); }
        }
    }

    private static void readFields(Properties properties, String prefix, Object data) {
        for (Field field : data.getClass().getFields()) {
            if (field.getType() != double.class) continue;
            String value = properties.getProperty(prefix + "." + field.getName());
            if (value == null) continue;
            try { field.setDouble(data, Double.parseDouble(value)); }
            catch (IllegalAccessException e) { throw new IllegalStateException(e); }
        }
    }

    public static List<Path> projects() throws IOException {
        Files.createDirectories(ROOT);
        try (Stream<Path> files = Files.list(ROOT)) {
            return files.filter(x -> x.getFileName().toString().endsWith(".properties"))
                    .sorted().toList();
        }
    }

    public static void load(Path file) throws IOException {
        if (!file.toAbsolutePath().normalize().getParent().equals(ROOT.toAbsolutePath().normalize()))
            throw new IllegalArgumentException("Project must be in the application project directory.");
        Properties props = new Properties();
        try (InputStream in = Files.newInputStream(file)) { props.load(in); }
        TWAircraftInput tw = new TWAircraftInput();
        STAircraftInput st = new STAircraftInput();
        LoadsAircraftInput loads = new LoadsAircraftInput();
        try {
            readFields(props,"tw",tw);
            readFields(props,"st",st);
            readFields(props,"loads",loads);
            double area = Double.parseDouble(props.getProperty("selectedWingArea", "NaN"));
            double loading = Double.parseDouble(props.getProperty("selectedWingLoading", "NaN"));
            double ratio = Double.parseDouble(props.getProperty("selectedTW", "NaN"));
            if (!(tw.Wing_area_raw > 0)) throw new IllegalArgumentException("Project does not include valid T/W input.");
            twResults computed = master.calculate_TW_constraints(tw);
            master.user_aircraft_TW_input = tw;
            master.user_aircraft_ST_input = st;
            master.user_aircraft_loads_input = loads;
            master.TW = computed;
            master.selectedWingArea = area;
            master.selectedWingLoading = loading;
            master.selectedTW = ratio;
            master.hasSTInput = Boolean.parseBoolean(props.getProperty("hasST", "false"));
            master.hasLoadsInput = Boolean.parseBoolean(props.getProperty("hasLoads", "false"));
            master.ST = null;
            master.loads = null;
            master.datcomCoefficients = null;
            master.datcomCm0 = Double.NaN;
            if (master.hasSTInput && Double.isFinite(area)) master.main(master.Aircraft_constraint_states.CALCULATE_ST);
            if (master.hasLoadsInput && master.ST != null) master.main(master.Aircraft_constraint_states.CALCULATE_LOADS);
        } catch (NumberFormatException e) {
            throw new IOException("Project contains invalid numeric values.",e);
        }
    }

    public static void delete(Path file) throws IOException {
        if (!projects().contains(file)) throw new IllegalArgumentException("Unrecognized project.");
        Files.delete(file);
    }
}
