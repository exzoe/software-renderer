package ru.vsu.cs.core;

import ru.vsu.cs.geometry.Model;
import ru.vsu.cs.geometry.ModelContainer;

import java.util.ArrayList;

public class Scene3D {

    private final ArrayList<ModelContainer> modelContainers = new ArrayList<>();
    private final CameraManager cameraManager = new CameraManager();

    private LightSource mainLight;


    public ArrayList<ModelContainer> getModelContainers() {
        return modelContainers;
    }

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


    public CameraManager getCameraManager() {
        return cameraManager;
    }

    public Camera getActiveCamera() {
        return cameraManager.getActiveCamera();
    }


    public LightSource getMainLight() {
        return mainLight;
    }

    public void setMainLight(LightSource mainLight) {
        this.mainLight = mainLight;
    }
}
