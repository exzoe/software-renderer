package ru.vsu.cs.geometry;

import ru.vsu.cs.math.Vector3f;

import java.util.ArrayList;
import java.util.List;

public class Normals {

    /**
     * Корректное сглаживание с учетом "жестких" ребер:
     * - Строим нормаль каждой грани (треугольника)
     * - Для каждого угла треугольника усредняем нормали соседних граней вокруг этой вершины,
     *   но только если угол между нормалями <= creaseAngleDeg
     * - В результате: normals = per-corner, polygon.normalIndices = новые индексы (по 3 на треугольник)
     */
    public static void recomputeSmoothNormalsWithCrease(Model model, float creaseAngleDeg) {
        if (model == null || model.vertices == null || model.polygons == null) return;
        if (model.vertices.isEmpty() || model.polygons.isEmpty()) return;

        float cosCrease = (float) Math.cos(Math.toRadians(creaseAngleDeg));

        int polyCount = model.polygons.size();

        // 1) face normals
        Vector3f[] faceN = new Vector3f[polyCount];

        // adjacency: vertex -> polygons using it
        @SuppressWarnings("unchecked")
        ArrayList<Integer>[] v2p = new ArrayList[model.vertices.size()];
        for (int i = 0; i < v2p.length; i++) v2p[i] = new ArrayList<>();

        for (int pi = 0; pi < polyCount; pi++) {
            Polygon p = model.polygons.get(pi);
            List<Integer> vi = p.getVertexIndices();
            if (vi == null || vi.size() != 3) {
                // если вдруг не треугольник — лучше заранее триангулировать модель
                faceN[pi] = new Vector3f(0, 0, 1);
                continue;
            }

            int i0 = vi.get(0), i1 = vi.get(1), i2 = vi.get(2);
            Vector3f v0 = model.vertices.get(i0);
            Vector3f v1 = model.vertices.get(i1);
            Vector3f v2 = model.vertices.get(i2);

            Vector3f fn = v1.sub(v0).cross(v2.sub(v0));
            if (fn.getLength() < 1e-8f) fn = new Vector3f(0, 0, 1);
            faceN[pi] = fn.normalize(); // нормализуем (можно оставить без normalize и делать area-weight)

            v2p[i0].add(pi);
            v2p[i1].add(pi);
            v2p[i2].add(pi);
        }

        // 2) generate per-corner normals
        model.normals = new ArrayList<>();
        for (int pi = 0; pi < polyCount; pi++) {
            Polygon p = model.polygons.get(pi);
            List<Integer> vi = p.getVertexIndices();
            if (vi == null || vi.size() != 3) continue;

            Vector3f base = faceN[pi];
            ArrayList<Integer> ni = new ArrayList<>(3);

            for (int corner = 0; corner < 3; corner++) {
                int vIdx = vi.get(corner);

                Vector3f sum = new Vector3f(0, 0, 0);

                // усредняем только близкие по углу грани
                for (int adjPi : v2p[vIdx]) {
                    Vector3f n = faceN[adjPi];
                    if (n == null) continue;
                    if (base.dot(n) >= cosCrease) {
                        sum = sum.add(n);
                    }
                }

                if (sum.getLength() < 1e-8f) sum = new Vector3f(base);

                Vector3f cornerNormal = sum.normalize();
                model.normals.add(cornerNormal);
                ni.add(model.normals.size() - 1);
            }

            p.setNormalIndices(ni);
        }
    }
}
