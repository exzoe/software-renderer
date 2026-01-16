package ru.vsu.cs.geometry;

import ru.vsu.cs.core.GraphicConveyor;
import ru.vsu.cs.math.Matrix3f;
import ru.vsu.cs.math.Matrix4f;
import ru.vsu.cs.math.Vector2f;
import ru.vsu.cs.math.Vector3f;
import ru.vsu.cs.math.Vector4f;

import java.util.*;

public class Model {
    public ArrayList<Vector3f> vertices = new ArrayList<Vector3f>();
    public ArrayList<Vector2f> textureVertices = new ArrayList<Vector2f>();
    public ArrayList<Vector3f> normals = new ArrayList<Vector3f>();
    public ArrayList<Polygon> polygons = new ArrayList<Polygon>();

}
