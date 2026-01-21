package ru.vsu.cs.core;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import ru.vsu.cs.geometry.Model;
import ru.vsu.cs.geometry.ModelContainer;
import ru.vsu.cs.geometry.Placement;
import ru.vsu.cs.geometry.Polygon;
import ru.vsu.cs.math.Matrix4f;
import ru.vsu.cs.math.Point2f;
import ru.vsu.cs.math.Vector3f;
import ru.vsu.cs.math.Vector4f;

import java.util.ArrayList;
import java.util.List;

public class RenderEngine {

    public static void renderScene(
            final GraphicsContext graphicsContext,
            final Camera camera,
            final Scene3D scene,
            final int width,
            final int height
    ) {
        if (graphicsContext == null || camera == null) return;

        graphicsContext.clearRect(0, 0, width, height);

        // Оси
        renderAxes(graphicsContext, camera, width, height);

        if (scene == null) return;

        // Модели
        for (ModelContainer container : scene.getModelContainers()) {
            if (container == null) continue;

            Model mesh = container.getModel();
            Placement placement = container.getPlacement();

            if (mesh != null && mesh.vertices != null && mesh.polygons != null) {
                renderModel(graphicsContext, camera, mesh, width, height, placement);
            }
        }
    }

    public static void renderModel(
            final GraphicsContext graphicsContext,
            final Camera camera,
            final Model mesh,
            final int width,
            final int height,
            final Placement placement
    ) {
        Matrix4f modelMatrix = GraphicConveyor.getModelMatrix(placement);
        Matrix4f viewMatrix = GraphicConveyor.getViewMatrix(camera);
        Matrix4f projectionMatrix = GraphicConveyor.getProjectionMatrix(camera);

        Matrix4f mvp = projectionMatrix.mul(viewMatrix).mul(modelMatrix);

        graphicsContext.setStroke(Color.BLACK);

        final int nPolygons = mesh.polygons.size();
        for (int polygonInd = 0; polygonInd < nPolygons; polygonInd++) {
            Polygon polygon = mesh.polygons.get(polygonInd);
            if (polygon == null || polygon.getVertexIndices() == null) continue;

            List<Integer> indices = polygon.getVertexIndices();
            if (indices.size() < 2) continue;

            // Проекция всех вершин полигона (Point2f или null)
            ArrayList<Point2f> projected = new ArrayList<>(indices.size());
            for (Integer idx : indices) {
                if (idx == null || idx < 0 || idx >= mesh.vertices.size()) {
                    projected.add(null);
                    continue;
                }
                Vector3f v = mesh.vertices.get(idx);
                projected.add(projectToScreenPoint(v, mvp, width, height));
            }

            drawPolygonWireframe(graphicsContext, projected);
        }
    }

    /**
     * Рисует контур полигона, но соединяет только валидные пары (a!=null && b!=null).
     */
    private static void drawPolygonWireframe(GraphicsContext gc, ArrayList<Point2f> pts) {
        int n = pts.size();
        if (n < 2) return;

        for (int i = 0; i < n; i++) {
            Point2f a = pts.get(i);
            Point2f b = pts.get((i + 1) % n);
            if (a == null || b == null) continue;
            gc.strokeLine(a.x, a.y, b.x, b.y);
        }
    }

    public static void renderAxes(
            final GraphicsContext graphicsContext,
            final Camera camera,
            final int width,
            final int height
    ) {
        Matrix4f viewMatrix = GraphicConveyor.getViewMatrix(camera);
        Matrix4f projectionMatrix = GraphicConveyor.getProjectionMatrix(camera);
        Matrix4f vp = projectionMatrix.mul(viewMatrix);

        float axisLength = 20.0f;

        Vector3f origin = new Vector3f(0, 0, 0);
        Vector3f xEnd = new Vector3f(axisLength, 0, 0);
        Vector3f yEnd = new Vector3f(0, axisLength, 0);
        Vector3f zEnd = new Vector3f(0, 0, axisLength);

        Point2f o = projectToScreenPoint(origin, vp, width, height);
        if (o == null) return;

        Point2f px = projectToScreenPoint(xEnd, vp, width, height);
        Point2f py = projectToScreenPoint(yEnd, vp, width, height);
        Point2f pz = projectToScreenPoint(zEnd, vp, width, height);

        if (px != null) {
            graphicsContext.setStroke(Color.RED);
            graphicsContext.strokeLine(o.x, o.y, px.x, px.y);
            graphicsContext.fillText("X", px.x + 5, px.y + 5);
        }

        if (py != null) {
            graphicsContext.setStroke(Color.GREEN);
            graphicsContext.strokeLine(o.x, o.y, py.x, py.y);
            graphicsContext.fillText("Y", py.x + 5, py.y + 5);
        }

        if (pz != null) {
            graphicsContext.setStroke(Color.BLUE);
            graphicsContext.strokeLine(o.x, o.y, pz.x, pz.y);
            graphicsContext.fillText("Z", pz.x + 5, pz.y + 5);
        }

        graphicsContext.setStroke(Color.BLACK);
    }

    /**
     * Проецирует 3D точку через mvp в экран.
     * Возвращает null если точка за камерой/вне клипа.
     */
    private static Point2f projectToScreenPoint(Vector3f worldPoint, Matrix4f mvp, int width, int height) {
        Vector4f clip = mvp.mul(new Vector4f(worldPoint.getX(), worldPoint.getY(), worldPoint.getZ(), 1.0f));

        float w = clip.getW();
        if (w <= 1e-6f) return null; // за камерой

        float ndcX = clip.getX() / w;
        float ndcY = clip.getY() / w;
        float ndcZ = clip.getZ() / w;

        // Простая отсечка (без клиппинга)
        if (ndcX < -1f || ndcX > 1f || ndcY < -1f || ndcY > 1f || ndcZ < -1f || ndcZ > 1f) {
            return null;
        }

        float screenX = (ndcX * 0.5f + 0.5f) * width;
        float screenY = (1f - (ndcY * 0.5f + 0.5f)) * height;

        return new Point2f(screenX, screenY);
    }
}
