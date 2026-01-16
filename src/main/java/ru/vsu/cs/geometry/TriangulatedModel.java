package ru.vsu.cs.geometry;

import java.util.ArrayList;

public class TriangulatedModel extends Model {

    public TriangulatedModel(Model source) {
        this.vertices = new ArrayList<>(source.vertices);
        this.textureVertices = new ArrayList<>(source.textureVertices);
        this.normals = new ArrayList<>(source.normals);

        this.polygons = new ArrayList<>();
        triangulate(source.polygons);
    }

    private void triangulate(ArrayList<Polygon> src) {
        for (Polygon p : src) {
            int n = p.getVertexIndices().size();
            if (n < 3) continue;

            int v0 = p.getVertexIndices().get(0);
            ArrayList<Integer> tex = p.getTextureVertexIndices();
            ArrayList<Integer> norm = p.getNormalIndices();

            for (int i = 1; i < n - 1; i++) {
                Polygon tri = new Polygon();

                ArrayList<Integer> v = new ArrayList<>(3);
                v.add(v0);
                v.add(p.getVertexIndices().get(i));
                v.add(p.getVertexIndices().get(i + 1));
                tri.setVertexIndices(v);

                if (tex != null && !tex.isEmpty()) {
                    ArrayList<Integer> t = new ArrayList<>(3);
                    t.add(tex.get(0));
                    t.add(tex.get(i));
                    t.add(tex.get(i + 1));
                    tri.setTextureVertexIndices(t);
                }

                if (norm != null && !norm.isEmpty()) {
                    ArrayList<Integer> nrm = new ArrayList<>(3);
                    nrm.add(norm.get(0));
                    nrm.add(norm.get(i));
                    nrm.add(norm.get(i + 1));
                    tri.setNormalIndices(nrm);
                }

                polygons.add(tri);
            }
        }
    }
}

