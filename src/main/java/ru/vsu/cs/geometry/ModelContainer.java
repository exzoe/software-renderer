package ru.vsu.cs.geometry;

import ru.vsu.cs.core.GraphicConveyor;
import ru.vsu.cs.math.Matrix4f;
import ru.vsu.cs.math.Vector3f;
import ru.vsu.cs.math.Vector4f;
import ru.vsu.cs.texture.Texture;

import java.util.ArrayList;

public class ModelContainer {
    private Model model;
    private Placement placement;
    private String name;

    private Texture texture = null; // ✅ явно

    public ModelContainer(Model model, String name) {
        this.model = model;
        this.placement = new Placement(1, 1, 1, 0, 0, 0, 0, 0, 0);
        this.name = name;
    }

    public Model getModel() { return model; }
    public Placement getPlacement() { return placement; }
    public String getName() { return name; }

    public void setPlacement(Placement placement) { this.placement = placement; }

    public Texture getTexture() { return texture; }
    public void setTexture(Texture texture) { this.texture = texture; }
    public void removeTexture() { this.texture = null; }
    public boolean hasTexture() { return texture != null && texture.isValid(); }

    public Model applyPlacementToModel() {
        Model transformedModel = new Model();
        Matrix4f modelMatrix = GraphicConveyor.getModelMatrix(placement);

        for (Vector3f vertex : model.vertices) {
            Vector4f vertex4f = vertex.to4f();
            Vector4f transformed = modelMatrix.mul(vertex4f);
            transformedModel.vertices.add(new Vector3f(transformed.getX(), transformed.getY(), transformed.getZ()));
        }

        transformedModel.textureVertices = new ArrayList<>(model.textureVertices);

        for (Vector3f normal : model.normals) {
            Vector4f transformedNormal = modelMatrix.mul(new Vector4f(normal.getX(), normal.getY(), normal.getZ(), 0));
            transformedNormal.normalize();
            transformedModel.normals.add(new Vector3f(transformedNormal.getX(), transformedNormal.getY(), transformedNormal.getZ()));
        }

        transformedModel.polygons = new ArrayList<>(model.polygons);
        return transformedModel;
    }
}
