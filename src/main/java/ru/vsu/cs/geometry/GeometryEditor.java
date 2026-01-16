package ru.vsu.cs.geometry;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class GeometryEditor {

    /**
     * Удаляет вершину и все полигоны, которые ее содержат
     */
    public static void deleteVertex(Model model, int vertexIndex) {
        if (vertexIndex < 0 || vertexIndex >= model.vertices.size()) {
            throw new IllegalArgumentException("Invalid vertex index: " + vertexIndex);
        }

        // Удаляем все полигоны, содержащие эту вершину
        List<Polygon> polygonsToRemove = new ArrayList<>();
        for (Polygon polygon : model.polygons) {
            for (int vertexNum : polygon.getVertexIndices()) {
                if (vertexNum == vertexIndex) {
                    polygonsToRemove.add(polygon);
                    break;
                }
            }
        }
        model.polygons.removeAll(polygonsToRemove);

        // Удаляем вершину
        model.vertices.remove(vertexIndex);

        // Обновляем индексы вершин в оставшихся полигонах
        for (Polygon polygon : model.polygons) {
            List<Integer> updatedIndices = new ArrayList<>();
            for (int vertexNum : polygon.getVertexIndices()) {
                if (vertexNum > vertexIndex) {
                    updatedIndices.add(vertexNum - 1);
                } else {
                    updatedIndices.add(vertexNum);
                }
            }
            polygon.setVertexIndices((ArrayList<Integer>) updatedIndices);
        }
    }

    /**
     * Удаляет полигон по индексу
     */
    public static void deletePolygon(Model model, int polygonIndex) {
        if (polygonIndex < 0 || polygonIndex >= model.polygons.size()) {
            throw new IllegalArgumentException("Invalid polygon index: " + polygonIndex);
        }

        model.polygons.remove(polygonIndex);
    }

    /**
     * Удаляет несколько полигонов по индексам
     */
    public static void deletePolygons(Model model, Set<Integer> polygonIndices) {
        // Сортируем в обратном порядке, чтобы удаление не сбивало индексы
        List<Integer> sortedIndices = new ArrayList<>(polygonIndices);
        sortedIndices.sort((a, b) -> b - a);

        for (int index : sortedIndices) {
            if (index >= 0 && index < model.polygons.size()) {
                model.polygons.remove(index);
            }
        }
    }

    /**
     * Находит вершины, которые не используются ни в одном полигоне
     */
    public static List<Integer> findOrphanVertices(Model model) {
        Set<Integer> usedVertices = new HashSet<>();

        // Собираем все используемые вершины
        for (Polygon polygon : model.polygons) {
            usedVertices.addAll(polygon.getVertexIndices());
        }

        // Находим неиспользуемые вершины
        List<Integer> orphanVertices = new ArrayList<>();
        for (int i = 0; i < model.vertices.size(); i++) {
            if (!usedVertices.contains(i)) {
                orphanVertices.add(i);
            }
        }

        return orphanVertices;
    }

    /**
     * Удаляет все неиспользуемые вершины
     */
    public static void removeOrphanVertices(Model model) {
        List<Integer> orphanVertices = findOrphanVertices(model);

        // Удаляем в обратном порядке
        orphanVertices.sort((a, b) -> b - a);
        for (int vertexIndex : orphanVertices) {
            deleteVertex(model, vertexIndex);
        }
    }
}