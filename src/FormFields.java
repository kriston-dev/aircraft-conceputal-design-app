package com.kriston.test1;

//import java.lang.reflect.Field;
import java.util.LinkedHashMap;
import java.util.Map;
import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;

public class FormFields {
    private final LinkedHashMap<String, TextField> fields = new LinkedHashMap<>();

    public FormFields(GridPane grid, String[][] specs, Object source, boolean prefill) {
        grid.setHgap(16);
        grid.setVgap(12);
        grid.setPadding(new Insets(18));
        ColumnConstraints left = new ColumnConstraints();
        left.setPercentWidth(60);
        ColumnConstraints right = new ColumnConstraints();
        right.setPercentWidth(40);
        grid.getColumnConstraints().setAll(left, right);
        for (int i = 0; i < specs.length; i++) {
            String fieldName = specs[i][0];
            grid.add(new Label(specs[i][1]), 0, i);
            TextField input = new TextField();
            input.setPromptText(specs[i].length > 2 ? specs[i][2] : "Enter number");
            input.setMaxWidth(Double.MAX_VALUE);
            GridPane.setHgrow(input, Priority.ALWAYS);
            if (prefill) {
                try {
                    Object value = source.getClass().getField(fieldName).get(source);
                    if (value instanceof Number n && Double.isFinite(n.doubleValue()))
                        input.setText(Double.toString(n.doubleValue()));
                } catch (ReflectiveOperationException e) {
                    throw new IllegalArgumentException(e);
                }
            }
            grid.add(input, 1, i);
            fields.put(fieldName, input);
        }
    }

    public void setValue(String fieldName, double value) {
        TextField field = fields.get(fieldName);
        if (field != null)
            field.setText(Double.toString(value));
    }

    public <T> T collect(Class<T> type) {
        try {
            T data = type.getDeclaredConstructor().newInstance();
            for (Map.Entry<String, TextField> e : fields.entrySet()) {
                String text = e.getValue().getText().strip();
                if (text.isEmpty())
                    throw new IllegalArgumentException("Enter a value for: " + e.getKey());
                double value = Double.parseDouble(text);
                if (!Double.isFinite(value))
                    throw new IllegalArgumentException("Invalid value for: " + e.getKey());
                type.getField(e.getKey()).setDouble(data, value);
            }
            return data;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Enter valid numbers in all fields.");
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Form field configuration error.", e);
        }
    }
}
