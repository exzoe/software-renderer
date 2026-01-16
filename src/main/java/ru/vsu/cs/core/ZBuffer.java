package ru.vsu.cs.core;

public class ZBuffer {
    private final int width;
    private final int height;
    private final float[][] buffer;

    public ZBuffer(int width, int height) {
        this.width = width;
        this.height = height;
        buffer = new float[height][width];
        clear();
    }

    public void clear() {
        for (int y = 0; y < height; y++)
            for (int x = 0; x < width; x++)
                buffer[y][x] = Float.POSITIVE_INFINITY;
    }

    public boolean testAndSet(int x, int y, float z) {
        if (x < 0 || x >= width || y < 0 || y >= height) return false;
        if (z < buffer[y][x]) {
            buffer[y][x] = z;
            return true;
        }
        return false;
    }
}
