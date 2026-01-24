package ru.vsu.cs.render;

import java.util.Arrays;

/**
 * ZBuffer хранит depth в диапазоне [0..1], где 0 ближе, 1 дальше.
 */
public class ZBuffer {
    private final float[][] buffer;
    private final int width;
    private final int height;

    public ZBuffer(int width, int height) {
        this.width = width;
        this.height = height;
        buffer = new float[height][width];
        clear();
    }

    public void clear() {
        for (int y = 0; y < height; y++) {
            Arrays.fill(buffer[y], 1.0f);
        }
    }

    public boolean testAndSet(int x, int y, float depth01) {
        if (x < 0 || x >= width || y < 0 || y >= height) return false;
        if (depth01 < 0f || depth01 > 1f) return false;

        if (depth01 < buffer[y][x]) {
            buffer[y][x] = depth01;
            return true;
        }
        return false;
    }

    public float getDepth(int x, int y) {
        if (x < 0 || x >= width || y < 0 || y >= height) return 1.0f;
        return buffer[y][x];
    }

    public int getWidth() { return width; }
    public int getHeight() { return height; }
}
