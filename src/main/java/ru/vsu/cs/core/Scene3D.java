package ru.vsu.cs.core;

import ru.vsu.cs.geometry.Model;
import ru.vsu.cs.geometry.ModelContainer;

import java.util.ArrayList;

public class Scene3D {
    private ArrayList<ModelContainer> modelContainers;
    private ArrayList<Camera> cameras;
    private ArrayList<LightSource> lightSources;

    public Scene3D() {
        modelContainers = new ArrayList<>();
        cameras = new ArrayList<>();
        lightSources = new ArrayList<>();

        lightSources.add(new ru.vsu.cs.core.LightSource(0, 1, 1, 1.0f));
    }

    public ru.vsu.cs.core.LightSource getMainLight() {
        return lightSources.isEmpty() ? null : lightSources.get(0);
    }


    public void clear() {
        modelContainers.clear();
        lightSources.clear();
    }

    public void addModelContainer(ModelContainer container) {
        modelContainers.add(container);
    }

    public void removeModelContainer(ModelContainer container) {
        modelContainers.remove(container);
    }

    public ArrayList<ModelContainer> getModelContainers() {
        return modelContainers;
    }

    public ArrayList<Model> getModels() {
        ArrayList<Model> models = new ArrayList<>();
        for (ModelContainer container : modelContainers) {
            models.add(container.getModel());
        }
        return models;
    }

    public void addModel(Model model) {
        String name = "Model_" + (modelContainers.size() + 1);
        modelContainers.add(new ModelContainer(model, name));
    }

    public void removeModel(Model model) {
        ModelContainer toRemove = null;
        for (ModelContainer container : modelContainers) {
            if (container.getModel() == model) {
                toRemove = container;
                break;
            }
        }
        if (toRemove != null) {
            modelContainers.remove(toRemove);
        }
    }
}