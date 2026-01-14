package ru.vsu.cs.bocharovss;

import javafx.scene.control.Alert;

public class ErrorHandler {
    public static void showError(String title, String message, Exception e) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Ошибка");
        alert.setHeaderText(title);

        String content = message + "\n\n";
        if (e != null) {
            content += "Детали: " + e.getMessage();
        }

        alert.setContentText(content);
        alert.showAndWait();
    }

    public static void showWarning(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle("Предупреждение");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}