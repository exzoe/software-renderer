package ru.vsu.cs.core;

import javafx.scene.control.ComboBox;
import ru.vsu.cs.Config;

import java.util.ArrayList;

public class CameraManager {
    private final ArrayList<Camera> cameras = new ArrayList<>();
    private Camera currentCamera;
    private final ComboBox<String> cameraComboBox;

    public CameraManager(ComboBox<String> cameraComboBox) {
        this.cameraComboBox = cameraComboBox;
        addCamera();
        setupComboBoxListener();
    }

    private void setupComboBoxListener() {
        cameraComboBox.setOnAction(e -> {
            int index = cameraComboBox.getSelectionModel().getSelectedIndex();
            if (index >= 0 && index < cameras.size()) {
                currentCamera = cameras.get(index);
            }
        });
    }

    public Camera getCurrentCamera() {
        return currentCamera;
    }

    public void addCamera() {
        Camera newCam = new Camera(
                Config.cameraPosition,
                Config.cameraTarget,
                Config.cameraFov,
                1.0f,
                Config.cameraNearPlane,
                Config.cameraFarPlane
        );
        cameras.add(newCam);
        cameraComboBox.getItems().add("Камера " + cameras.size());
        cameraComboBox.getSelectionModel().select(cameras.size() - 1);
        currentCamera = newCam;
    }

    public void removeCurrentCamera() {
        if (currentCamera != null && cameras.size() > 1) {
            int index = cameras.indexOf(currentCamera);
            cameras.remove(index);
            cameraComboBox.getItems().remove(index);

            int newIndex = Math.min(index, cameras.size() - 1);
            cameraComboBox.getSelectionModel().select(newIndex);
            currentCamera = cameras.get(newIndex);
        }
    }

    public ArrayList<Camera> getCameras() {
        return cameras;
    }
}
