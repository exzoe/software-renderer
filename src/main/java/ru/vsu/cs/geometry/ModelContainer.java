package ru.vsu.cs.geometry;

public class ModelContainer {
    private Model model;
    private Placement placement;
    private String name;

    public ModelContainer(Model model, String name) {
        this.model = model;
        this.placement = new Placement(1, 1, 1, 0, 0, 0, 0, 0, 0);
        this.name = name;
    }

    public Model getModel() { return model; }
    public Placement getPlacement() { return placement; }
    public String getName() { return name; }

    public void setPlacement(Placement placement) { this.placement = placement; }
}