package ru.vsu.cs.main;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;
import ru.vsu.cs.ui.MainWindow;

public class Main extends Application {
    @Override
    public void start(Stage primaryStage) {
        MainWindow mainWindow = new MainWindow();

        Scene scene = new Scene(mainWindow, 1280, 800);
        primaryStage.setTitle("Software Renderer v1.0");
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}