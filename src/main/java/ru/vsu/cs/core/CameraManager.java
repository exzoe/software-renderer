package ru.vsu.cs.core;

import ru.vsu.cs.math.Vector3f;
import java.util.ArrayList;
import java.util.List;
import ru.vsu.cs.Config;

public class CameraManager {
    private final List<Camera> cameras = new ArrayList<>();
    private int activeCameraIndex = 0;

    public CameraManager() {
        // можно добавить камеру по умолчанию
        Camera defaultCam = new Camera(
                new Vector3f(0, 0, 50),
                new Vector3f(0, 0, 0),
                Config.cameraFov,
                16f/9f, // можно потом передавать актуальное соотношение
                Config.cameraNearPlane,
                Config.cameraFarPlane
        );
        cameras.add(defaultCam);
        activeCameraIndex = 0;
    }

    public List<Camera> getCameras() {
        return cameras;
    }

    public Camera getActiveCamera() {
        if (cameras.isEmpty()) return null;
        return cameras.get(activeCameraIndex);
    }

    public int getActiveCameraIndex() {
        return activeCameraIndex;
    }

    public void setActiveCamera(int index) {
        if (index >= 0 && index < cameras.size()) {
            activeCameraIndex = index;
        }
    }

    public void addCamera(Camera camera) {
        cameras.add(camera);
        activeCameraIndex = cameras.size() - 1;
    }

    public void removeCamera(int index) {
        if (index >= 0 && index < cameras.size()) {
            cameras.remove(index);
            if (cameras.isEmpty()) {
                activeCameraIndex = -1;
            } else if (activeCameraIndex >= cameras.size()) {
                activeCameraIndex = cameras.size() - 1;
            }
        }
    }
}
