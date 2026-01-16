package ru.vsu.cs.core;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import ru.vsu.cs.math.Vector3f;

public class Rasterizer {
    private final ZBuffer zBuffer;

    public Rasterizer(int width, int height) {
        zBuffer = new ZBuffer(width, height);
    }

    public void clear() {
        zBuffer.clear();
    }

    public void drawTriangle(GraphicsContext gc, Vector3f v0, Vector3f v1, Vector3f v2, Color color) {
        int minX = (int) Math.max(0, Math.min(v0.getX(), Math.min(v1.getX(), v2.getX())));
        int minY = (int) Math.max(0, Math.min(v0.getY(), Math.min(v1.getY(), v2.getY())));
        int maxX = (int) Math.min(gc.getCanvas().getWidth() - 1, Math.max(v0.getX(), Math.max(v1.getX(), v2.getX())));
        int maxY = (int) Math.min(gc.getCanvas().getHeight() - 1, Math.max(v0.getY(), Math.max(v1.getY(), v2.getY())));

        float denom = edgeFunction(v0, v1, v2);

        for (int y = minY; y <= maxY; y++) {
            for (int x = minX; x <= maxX; x++) {
                Vector3f p = new Vector3f(x + 0.5f, y + 0.5f, 0);

                float w0 = edgeFunction(v1, v2, p);
                float w1 = edgeFunction(v2, v0, p);
                float w2 = edgeFunction(v0, v1, p);

                if (w0 >= 0 && w1 >= 0 && w2 >= 0) {
                    w0 /= denom;
                    w1 /= denom;
                    w2 /= denom;

                    float z = w0 * v0.getZ() + w1 * v1.getZ() + w2 * v2.getZ();

                    if (zBuffer.testAndSet(x, y, z)) {
                        gc.getPixelWriter().setColor(x, y, color);
                    }
                }
            }
        }
    }

    private float edgeFunction(Vector3f a, Vector3f b, Vector3f c) {
        return (c.getX() - a.getX()) * (b.getY() - a.getY()) - (c.getY() - a.getY()) * (b.getX() - a.getX());
    }
}
