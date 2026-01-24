package ru.vsu.cs.core;

import ru.vsu.cs.geometry.Model;
import ru.vsu.cs.geometry.ModelContainer;

import java.util.ArrayList;

public class Scene3D {

    // ---- модели ----
    private final ArrayList<ModelContainer> modelContainers = new ArrayList<>();

    // ---- камеры (добавлено) ----
    private final CameraManager cameraManager = new CameraManager();

    // ---- освещение (если у тебя есть LightSource, оставляем) ----
    private LightSource mainLight;

    // ========== MODELS API ==========

    public ArrayList<ModelContainer> getModelContainers() {
        return modelContainers;
    }

    /** если у тебя уже был addModel(Model) — оставляем совместимость */
    public void addModel(Model model) {
        if (model == null) return;
        modelContainers.add(new ModelContainer(model, "Model_" + modelContainers.size()));
    }

    public void addModelContainer(ModelContainer container) {
        if (container != null) modelContainers.add(container);
    }

    public void removeModelContainer(ModelContainer container) {
        modelContainers.remove(container);
    }

    public void clear() {
        modelContainers.clear();
    }

    // ========== CAMERA API (НОВОЕ) ==========

    public CameraManager getCameraManager() {
        return cameraManager;
    }

    public Camera getActiveCamera() {
        return cameraManager.getActiveCamera();
    }

    // ========== LIGHT API (если нужно) ==========

    public LightSource getMainLight() {
        return mainLight;
    }

    public void setMainLight(LightSource mainLight) {
        this.mainLight = mainLight;
    }
}
