package com.kriston.test1;

import java.lang.reflect.Field;
import java.util.Locale;
import javafx.scene.control.Alert;

public class UI {
    public static void error(String message) {
        Alert dialog = new Alert(Alert.AlertType.ERROR);
        dialog.setHeaderText("Unable to complete operation");
        dialog.setContentText(message);
        dialog.showAndWait();
    }

    public static String display(Object obj) {
        if (obj == null) return "No results available.";
        StringBuilder result = new StringBuilder();
        for (Field field : obj.getClass().getFields()) {
            try {
                Object value = field.get(obj);
                if (value instanceof Number number) {
                    result.append(String.format(Locale.US, "%-34s  %.6f%n", field.getName(), number.doubleValue()));
                } else if (value instanceof Boolean flag) {
                    result.append(field.getName()).append(": ").append(flag).append('\n');
                }
            } catch (IllegalAccessException ignored) { }
        }
        return result.toString();
    }
}
