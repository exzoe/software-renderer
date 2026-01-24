package ru.vsu.cs.geometry;

import ru.vsu.cs.math.Vector3f;

import java.util.*;

public class Normals {

    /**
     * Сглаживание "по уму":
     * - Weld по позиции (вершины с одинаковыми координатами считаем одной группой)
     * - Crease angle: сглаживаем только с полигонами, у которых угол <= creaseAngleDeg
     * - Нормали per-corner: polygon.normalIndices указывают на нормали для каждого угла треугольника
     *
     * Если хочешь гладить ВСЁ — поставь creaseAngleDeg = 180.
     */
    public static void recomputeSmoothNormalsWelded(Model model, float creaseAngleDeg, float epsilon) {
        if (model == null || model.vertices == null || model.polygons == null) return;
        if (model.vertices.isEmpty() || model.polygons.isEmpty()) return;

        final float cosCrease = (float) Math.cos(Math.toRadians(creaseAngleDeg));

        // 1) face normals (для треугольников)
        int faceCount = model.polygons.size();
        Vector3f[] faceN = new Vector3f[faceCount];

        for (int fi = 0; fi < faceCount; fi++) {
            Polygon p = model.polygons.get(fi);
            List<Integer> vi = p.getVertexIndices();
            if (vi == null || vi.size() != 3) {
                faceN[fi] = new Vector3f(0, 1, 0);
                continue;
            }
            Vector3f v0 = model.vertices.get(vi.get(0));
            Vector3f v1 = model.vertices.get(vi.get(1));
            Vector3f v2 = model.vertices.get(vi.get(2));
            faceN[fi] = v1.sub(v0).cross(v2.sub(v0)).normalize();
        }

        // 2) adjacency: какие faces прилегают к каждому vertex index
        List<Integer>[] facesByVertex = new ArrayList[model.vertices.size()];
        for (int i = 0; i < model.vertices.size(); i++) facesByVertex[i] = new ArrayList<>();

        for (int fi = 0; fi < faceCount; fi++) {
            Polygon p = model.polygons.get(fi);
            List<Integer> vi = p.getVertexIndices();
            if (vi == null) continue;
            for (int v : vi) {
                if (v >= 0 && v < facesByVertex.length) facesByVertex[v].add(fi);
            }
        }

        // 3) weld-группы по позиции
        Map<Long, ArrayList<Integer>> groupVerts = new HashMap<>();
        for (int vi = 0; vi < model.vertices.size(); vi++) {
            Vector3f v = model.vertices.get(vi);
            long key = posKey(v, epsilon);
            groupVerts.computeIfAbsent(key, k -> new ArrayList<>()).add(vi);
        }

        // быстрый доступ: vertexIndex -> groupKey
        long[] vGroupKey = new long[model.vertices.size()];
        for (Map.Entry<Long, ArrayList<Integer>> e : groupVerts.entrySet()) {
            for (int vi : e.getValue()) vGroupKey[vi] = e.getKey();
        }

        // 4) пересобираем normals и normalIndices per-corner
        model.normals = new ArrayList<>();
        for (int fi = 0; fi < faceCount; fi++) {
            Polygon p = model.polygons.get(fi);
            List<Integer> vi = p.getVertexIndices();
            if (vi == null || vi.size() != 3) continue;

            ArrayList<Integer> ni = new ArrayList<>(3);
            Vector3f nFace = faceN[fi];

            for (int corner = 0; corner < 3; corner++) {
                int vIndex = vi.get(corner);
                long gKey = vGroupKey[vIndex];
                ArrayList<Integer> group = groupVerts.get(gKey);

                // собираем кандидатов-фейсы из всей weld-группы
                Vector3f acc = new Vector3f(0, 0, 0);
                int count = 0;

                for (int gv : group) {
                    for (int f2 : facesByVertex[gv]) {
                        Vector3f n2 = faceN[f2];
                        // crease test
                        if (nFace.dot(n2) >= cosCrease) {
                            acc = acc.add(n2);
                            count++;
                        }
                    }
                }

                Vector3f smooth = (count > 0) ? acc.normalize() : nFace;

                model.normals.add(smooth);
                ni.add(model.normals.size() - 1);
            }

            p.setNormalIndices(ni);
        }
    }

    private static long posKey(Vector3f v, float eps) {
        int ix = quant(v.getX(), eps);
        int iy = quant(v.getY(), eps);
        int iz = quant(v.getZ(), eps);
        // pack 3 ints into one long (с запасом по битам)
        return (((long) ix) & 0x1FFFFF) << 42
                | (((long) iy) & 0x1FFFFF) << 21
                | (((long) iz) & 0x1FFFFF);
    }

    private static int quant(float a, float eps) {
        return Math.round(a / eps);
    }
}
