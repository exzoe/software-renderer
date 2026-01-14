package ru.vsu.cs.bocharovss;

import ru.vsu.cs.bocharovss.Model;
import java.util.ArrayList;

public class Scene3D {
    private ArrayList<Model> models;
    private ArrayList<Camera> cameras;
    private ArrayList<LightSource> lightSources;

    public Scene3D() {
        models = new ArrayList<>();
        cameras = new ArrayList<>();
        lightSources = new ArrayList<>();
    }

    public void clear() {
        models.clear();
        lightSources.clear();
    }

    public void addModel(Model model) {
        models.add(model);
    }

    public void removeModel(Model model) {
        models.remove(model);
    }

    public ArrayList<Model> getModels() {
        return models;
    }
}