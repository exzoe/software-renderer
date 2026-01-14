package ru.vsu.cs.bocharovss;

import javafx.scene.control.Label;
import javafx.scene.layout.HBox;

public class StatusBar extends HBox {
    private Label statusLabel;

    public StatusBar() {
        statusLabel = new Label("Готово");
        this.getChildren().add(statusLabel);
        this.setStyle("-fx-padding: 5; -fx-background-color: #f0f0f0;");
    }

    public void setStatus(String status) {
        statusLabel.setText(status);
    }

}