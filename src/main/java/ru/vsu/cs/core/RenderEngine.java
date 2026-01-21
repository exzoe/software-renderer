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
            final GraphicsContext gc,
            final Camera camera,
            final Scene3D scene,
            final int width,
            final int height
    ) {
        if (gc == null || camera == null) return;

        gc.clearRect(0, 0, width, height);

        // Оси
        renderAxes(gc, camera, width, height);

        if (scene == null) return;

        // Модели
        for (ModelContainer container : scene.getModelContainers()) {
            if (container == null) continue;
            Model mesh = container.getModel();
            Placement placement = container.getPlacement();
            if (mesh != null && mesh.vertices != null && mesh.polygons != null) {
                renderModelWireframe(gc, camera, mesh, width, height, placement);
            }
        }
    }

    public static void renderModelWireframe(
            final GraphicsContext gc,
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

        gc.setStroke(Color.BLACK);

        for (Polygon polygon : mesh.polygons) {
            if (polygon == null || polygon.getVertexIndices() == null) continue;
            List<Integer> ids = polygon.getVertexIndices();
            if (ids.size() < 2) continue;

            // Проецируем вершины полигона в экранные координаты
            ArrayList<Point2f> pts = new ArrayList<>(ids.size());
            for (Integer id : ids) {
                if (id == null || id < 0 || id >= mesh.vertices.size()) {
                    pts.add(null);
                    continue;
                }
                Point2f p = projectToScreen(mesh.vertices.get(id), mvp, width, height);
                pts.add(p); // p может быть null, если вне клипа/за камерой
            }

            // Рисуем ребра: соединяем только те пары, где обе точки валидные
            for (int i = 0; i < pts.size(); i++) {
                Point2f a = pts.get(i);
                Point2f b = pts.get((i + 1) % pts.size());
                if (a == null || b == null) continue;
                gc.strokeLine(a.x, a.y, b.x, b.y);
            }
        }
    }

    // ---------- Оси ----------

    public static void renderAxes(
            final GraphicsContext gc,
            final Camera camera,
            final int width,
            final int height
    ) {
        if (new Vector3f(0, 0, 0).sub(camera.getPosition()).getLength() < 5) return;

        Matrix4f viewMatrix = GraphicConveyor.getViewMatrix(camera);
        Matrix4f projectionMatrix = GraphicConveyor.getProjectionMatrix(camera);
        Matrix4f vp = projectionMatrix.mul(viewMatrix);

        float axisLength = 5.0f;

        Vector3f o3 = new Vector3f(0, 0, 0);
        Vector3f x3 = new Vector3f(axisLength, 0, 0);
        Vector3f y3 = new Vector3f(0, axisLength, 0);
        Vector3f z3 = new Vector3f(0, 0, axisLength);

        Point2f o = projectToScreen(o3, vp, width, height);
        Point2f px = projectToScreen(x3, vp, width, height);
        Point2f py = projectToScreen(y3, vp, width, height);
        Point2f pz = projectToScreen(z3, vp, width, height);

        if (o == null) return;

        if (px != null) {
            gc.setStroke(Color.RED);
            gc.strokeLine(o.x, o.y, px.x, px.y);
            gc.fillText("X", px.x + 5, px.y + 5);
        }

        if (py != null) {
            gc.setStroke(Color.GREEN);
            gc.strokeLine(o.x, o.y, py.x, py.y);
            gc.fillText("Y", py.x + 5, py.y + 5);
        }

        if (pz != null) {
            gc.setStroke(Color.BLUE);
            gc.strokeLine(o.x, o.y, pz.x, pz.y);
            gc.fillText("Z", pz.x + 5, pz.y + 5);
        }

        gc.setStroke(Color.BLACK);
    }

    // ---------- Проекция ----------

    /**
     * Возвращает экранную точку или null, если вершина вне клипа / за камерой.
     */
    private static Point2f projectToScreen(Vector3f world, Matrix4f mvp, int width, int height) {
        Vector4f clip = mvp.mul(new Vector4f(world.getX(), world.getY(), world.getZ(), 1f));
        float w = clip.getW();
        if (w <= 1e-6f) return null; // за камерой

        float ndcX = clip.getX() / w;
        float ndcY = clip.getY() / w;
        float ndcZ = clip.getZ() / w;

        // Простая отсечка без клиппинга (частично видимые полигоны могут иметь "дырки" по краю — пока ок)
        if (ndcX < -1f || ndcX > 1f || ndcY < -1f || ndcY > 1f || ndcZ < -1f || ndcZ > 1f) {
            return null;
        }

        float screenX = (ndcX * 0.5f + 0.5f) * width;
        float screenY = (1f - (ndcY * 0.5f + 0.5f)) * height;

        return new Point2f(screenX, screenY);
    }
}
