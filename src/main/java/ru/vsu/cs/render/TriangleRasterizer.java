package ru.vsu.cs.render;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import ru.vsu.cs.math.Vector4f;

public class TriangleRasterizer {
    private final GraphicsContext gc;
    private final ZBuffer zBuffer;
    private final int width;
    private final int height;

    public TriangleRasterizer(GraphicsContext gc, ZBuffer zBuffer) {
        this.gc = gc;
        this.zBuffer = zBuffer;
        this.width = zBuffer.getWidth();
        this.height = zBuffer.getHeight();
    }

    /**
     * a,b,c: Vector4f(screenX, screenY, zOverW, invW)
     */
    public void drawTriangle(Vector4f a, Vector4f b, Vector4f c, Color color) {
        float ax = a.getX(), ay = a.getY();
        float bx = b.getX(), by = b.getY();
        float cx = c.getX(), cy = c.getY();

        // bounding box
        int minX = (int) Math.max(0, Math.floor(Math.min(ax, Math.min(bx, cx))));
        int maxX = (int) Math.min(width - 1, Math.ceil(Math.max(ax, Math.max(bx, cx))));
        int minY = (int) Math.max(0, Math.floor(Math.min(ay, Math.min(by, cy))));
        int maxY = (int) Math.min(height - 1, Math.ceil(Math.max(ay, Math.max(by, cy))));

        float area = edge(ax, ay, bx, by, cx, cy);
        if (Math.abs(area) < 1e-6f) return;

        // фикс ориентации (CW/CCW)
        float sign = area > 0 ? 1f : -1f;
        area *= sign;
        float invArea = 1f / area;

        var pw = gc.getPixelWriter();

        for (int y = minY; y <= maxY; y++) {
            float py = y + 0.5f;
            for (int x = minX; x <= maxX; x++) {
                float px = x + 0.5f;

                float w0 = edge(bx, by, cx, cy, px, py) * sign;
                float w1 = edge(cx, cy, ax, ay, px, py) * sign;
                float w2 = edge(ax, ay, bx, by, px, py) * sign;

                if (w0 < 0 || w1 < 0 || w2 < 0) continue;

                float b0 = w0 * invArea;
                float b1 = w1 * invArea;
                float b2 = w2 * invArea;

                // perspective-correct depth
                float invW = b0 * a.getW() + b1 * b.getW() + b2 * c.getW();
                if (invW <= 1e-8f) continue;

                float zOverW = b0 * a.getZ() + b1 * b.getZ() + b2 * c.getZ();
                float zNdc = zOverW / invW;          // [-1..1]
                float depth01 = (zNdc + 1f) * 0.5f;  // [0..1], 0 ближе

                if (zBuffer.testAndSet(x, y, depth01)) {
                    pw.setColor(x, y, color);
                }
            }
        }
    }

    private static float edge(float ax, float ay, float bx, float by, float px, float py) {
        return (bx - ax) * (py - ay) - (by - ay) * (px - ax);
    }
}
