package ru.vsu.cs.core;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.PixelReader;
import javafx.scene.paint.Color;
import ru.vsu.cs.geometry.*;
import ru.vsu.cs.math.*;
import ru.vsu.cs.render.ZBuffer;
import ru.vsu.cs.texture.Texture;

import java.util.List;

public class RenderEngine {

    public static void renderScene(
            final GraphicsContext gc,
            final Camera camera,
            final Scene3D scene,
            final int width,
            final int height,
            final ZBuffer zBuffer,
            final boolean wireframe,
            final boolean useTexture,
            final boolean useLighting
    ) {
        if (gc == null || camera == null || scene == null) return;

        gc.clearRect(0, 0, width, height);
        if (zBuffer != null) zBuffer.clear();

        renderAxes(gc, camera, width, height);

        for (ModelContainer container : scene.getModelContainers()) {
            if (container == null || container.getModel() == null) continue;
            renderModel(gc, camera, scene, container, width, height, zBuffer, wireframe, useTexture, useLighting);
        }
    }

    private static void renderModel(
            final GraphicsContext gc,
            final Camera camera,
            final Scene3D scene,
            final ModelContainer container,
            final int width,
            final int height,
            final ZBuffer zBuffer,
            final boolean wireframe,
            final boolean useTexture,
            final boolean useLighting
    ) {
        Model mesh = container.getModel();
        Placement placement = container.getPlacement();

        Matrix4f model = GraphicConveyor.getModelMatrix(placement);
        Matrix4f view = GraphicConveyor.getViewMatrix(camera);
        Matrix4f proj = GraphicConveyor.getProjectionMatrix(camera);

        Matrix4f mv = view.mul(model);
        Matrix4f mvp = proj.mul(mv);

        Texture tex = container.getTexture();
        PixelReader pr = (tex != null && tex.isValid()) ? tex.getPixelReader() : null;
        int texW = (tex != null) ? tex.getWidth() : 0;
        int texH = (tex != null) ? tex.getHeight() : 0;


        LightSource light = scene.getMainLight();

        var pw = gc.getPixelWriter();

        // предполагаем, что модель уже триангулирована (у тебя так и есть)
        for (Polygon p : mesh.polygons) {
            List<Integer> vi = p.getVertexIndices();
            if (vi == null || vi.size() != 3) continue;

            int i0 = vi.get(0), i1 = vi.get(1), i2 = vi.get(2);
            Vector3f v0 = mesh.vertices.get(i0);
            Vector3f v1 = mesh.vertices.get(i1);
            Vector3f v2 = mesh.vertices.get(i2);

            // позиции в view-space для нормали
            Vector3f v0v = mulPoint(mv, v0);
            Vector3f v1v = mulPoint(mv, v1);
            Vector3f v2v = mulPoint(mv, v2);

            Vector3f n = v1v.sub(v0v).cross(v2v.sub(v0v)).normalize(); // face normal
            float lightFactor = 1.0f;

            if (useLighting && light != null) {
                Vector3f L = new Vector3f(light.getDirection()).normalize().negate(); // направление "к свету"
                float diffuse = Math.max(0f, n.dot(L)) * light.getIntensity();
                float ambient = 0.2f;
                lightFactor = clamp01(ambient + diffuse);
            }

            // screen-вершины + данные для перспективной интерполяции
            ScreenV s0 = toScreen(mvp, width, height, v0, p, mesh, 0);
            ScreenV s1 = toScreen(mvp, width, height, v1, p, mesh, 1);
            ScreenV s2 = toScreen(mvp, width, height, v2, p, mesh, 2);

            if (s0 == null || s1 == null || s2 == null) continue;

            // заливка + z-buffer
            rasterizeTriangle(pw, zBuffer, s0, s1, s2, pr, useTexture, lightFactor);

            // поверх можно нарисовать сетку
            if (wireframe) {
                gc.setStroke(Color.BLACK);
                gc.strokeLine(s0.x, s0.y, s1.x, s1.y);
                gc.strokeLine(s1.x, s1.y, s2.x, s2.y);
                gc.strokeLine(s2.x, s2.y, s0.x, s0.y);
            }
        }
    }

    // -------- Raster (fill + z) --------

    private static void rasterizeTriangle(
            javafx.scene.image.PixelWriter pw,
            ZBuffer z,
            ScreenV a, ScreenV b, ScreenV c,
            PixelReader pr,
            boolean useTexture,
            float lightFactor
    ) {
        int width = z.getWidth();
        int height = z.getHeight();

        float ax = a.x, ay = a.y;
        float bx = b.x, by = b.y;
        float cx = c.x, cy = c.y;

        int minX = (int) Math.max(0, Math.floor(Math.min(ax, Math.min(bx, cx))));
        int maxX = (int) Math.min(width - 1, Math.ceil(Math.max(ax, Math.max(bx, cx))));
        int minY = (int) Math.max(0, Math.floor(Math.min(ay, Math.min(by, cy))));
        int maxY = (int) Math.min(height - 1, Math.ceil(Math.max(ay, Math.max(by, cy))));

        float area = edge(ax, ay, bx, by, cx, cy);
        if (Math.abs(area) < 1e-6f) return;

        float sign = area > 0 ? 1f : -1f;
        area *= sign;
        float invArea = 1f / area;

        for (int y = minY; y <= maxY; y++) {
            float py = y + 0.5f;
            for (int x = minX; x <= maxX; x++) {
                float px = x + 0.5f;

                float w0 = edge(bx, by, cx, cy, px, py) * sign;
                float w1 = edge(cx, cy, ax, ay, px, py) * sign;
                float w2 = edge(ax, ay, bx, by, px, py) * sign;
                if (w0 < 0 || w1 < 0 || w2 < 0) continue;

                float b0 = w0 * invArea, b1 = w1 * invArea, b2 = w2 * invArea;

                float invW = b0 * a.invW + b1 * b.invW + b2 * c.invW;
                if (invW <= 1e-8f) continue;

                float zOverW = b0 * a.zOverW + b1 * b.zOverW + b2 * c.zOverW;
                float zNdc = zOverW / invW;          // [-1..1]
                float depth01 = (zNdc + 1f) * 0.5f;  // [0..1]

                if (!z.testAndSet(x, y, depth01)) continue;

                Color col = Color.LIGHTGRAY;

                if (useTexture && pr != null && a.hasUV && b.hasUV && c.hasUV) {
                    float uOverW = b0 * a.uOverW + b1 * b.uOverW + b2 * c.uOverW;
                    float vOverW = b0 * a.vOverW + b1 * b.vOverW + b2 * c.vOverW;
                    float u = uOverW / invW;
                    float v = vOverW / invW;
                    col = sampleTexture(pr, u, v);
                }

                // lighting
                col = applyLight(col, lightFactor);

                pw.setColor(x, y, col);
            }
        }
    }

    // -------- Screen vertex pack --------

    private static class ScreenV {
        float x, y;
        float invW;   // 1/clipW
        float zOverW; // ndcZ * invW
        boolean hasUV;
        float uOverW, vOverW;
    }

    private static ScreenV toScreen(Matrix4f mvp, int width, int height, Vector3f v,
                                    Polygon p, Model mesh, int corner) {
        Vector4f clip = mvp.mul(new Vector4f(v.getX(), v.getY(), v.getZ(), 1f));
        float w = clip.getW();
        if (w <= 1e-6f) return null;

        float ndcX = clip.getX() / w;
        float ndcY = clip.getY() / w;
        float ndcZ = clip.getZ() / w;

        if (ndcX < -1 || ndcX > 1 || ndcY < -1 || ndcY > 1 || ndcZ < -1 || ndcZ > 1) return null;

        ScreenV s = new ScreenV();
        s.x = (ndcX * 0.5f + 0.5f) * width;
        s.y = (1f - (ndcY * 0.5f + 0.5f)) * height;

        s.invW = 1f / w;
        s.zOverW = ndcZ * s.invW;

        // UV
        if (p.getTextureVertexIndices() != null && p.getTextureVertexIndices().size() == 3
                && !mesh.textureVertices.isEmpty()) {
            int tIndex = p.getTextureVertexIndices().get(corner);
            if (tIndex >= 0 && tIndex < mesh.textureVertices.size()) {
                Vector2f uv = mesh.textureVertices.get(tIndex);
                s.hasUV = true;
                s.uOverW = uv.getX() * s.invW;
                s.vOverW = uv.getY() * s.invW;
            }
        }

        return s;
    }

    // -------- Helpers --------

    private static float edge(float ax, float ay, float bx, float by, float px, float py) {
        return (bx - ax) * (py - ay) - (by - ay) * (px - ax);
    }

    private static Vector3f mulPoint(Matrix4f m, Vector3f v) {
        Vector4f r = m.mul(new Vector4f(v.getX(), v.getY(), v.getZ(), 1f));
        float w = r.getW();
        if (Math.abs(w) < 1e-6f) w = 1e-6f;
        return new Vector3f(r.getX() / w, r.getY() / w, r.getZ() / w);
    }

    private static Color sampleTexture(PixelReader pr, float u, float v) {
        float uu = u - (float)Math.floor(u);
        float vv = v - (float)Math.floor(v);
        vv = 1f - vv;

        int tw = (int) pr.getPixelFormat().getType().ordinal();
        return Color.WHITE;
    }

    private static Color applyLight(Color c, float k) {
        return new Color(
                clamp01((float) c.getRed() * k),
                clamp01((float) c.getGreen() * k),
                clamp01((float) c.getBlue() * k),
                c.getOpacity()
        );
    }

    private static float clamp01(float v) {
        return Math.max(0f, Math.min(1f, v));
    }

    // -------- Axes (оставил твой стиль) --------

    public static void renderAxes(final GraphicsContext gc, final Camera camera, final int width, final int height) {
        Matrix4f viewMatrix = GraphicConveyor.getViewMatrix(camera);
        Matrix4f projectionMatrix = GraphicConveyor.getProjectionMatrix(camera);
        Matrix4f mvp = projectionMatrix.mul(viewMatrix);

        float axisLength = 20.0f;

        Vector3f[] axisPoints = {
                new Vector3f(0, 0, 0),
                new Vector3f(axisLength, 0, 0),
                new Vector3f(0, axisLength, 0),
                new Vector3f(0, 0, axisLength)
        };

        Point2f[] screenPoints = new Point2f[4];
        for (int i = 0; i < 4; i++) {
            screenPoints[i] = worldToScreen(axisPoints[i], mvp, width, height);
        }

        gc.setStroke(Color.RED);
        gc.strokeLine(screenPoints[0].x, screenPoints[0].y, screenPoints[1].x, screenPoints[1].y);
        gc.fillText("X", screenPoints[1].x + 5, screenPoints[1].y + 5);

        gc.setStroke(Color.GREEN);
        gc.strokeLine(screenPoints[0].x, screenPoints[0].y, screenPoints[2].x, screenPoints[2].y);
        gc.fillText("Y", screenPoints[2].x + 5, screenPoints[2].y + 5);

        gc.setStroke(Color.BLUE);
        gc.strokeLine(screenPoints[0].x, screenPoints[0].y, screenPoints[3].x, screenPoints[3].y);
        gc.fillText("Z", screenPoints[3].x + 5, screenPoints[3].y + 5);

        gc.setStroke(Color.BLACK);
    }

    private static Point2f worldToScreen(Vector3f worldPoint, Matrix4f mvp, int width, int height) {
        Vector4f vec4 = new Vector4f(worldPoint.getX(), worldPoint.getY(), worldPoint.getZ(), 1.0f);
        Vector4f transformed = mvp.mul(vec4);
        float w = transformed.getW();
        if (Math.abs(w) < 0.0001f) w = 0.0001f;

        float x = transformed.getX() / w;
        float y = transformed.getY() / w;

        float screenX = (x * 0.5f + 0.5f) * width;
        float screenY = (1f - (y * 0.5f + 0.5f)) * height;

        return new Point2f(screenX, screenY);
    }
}
