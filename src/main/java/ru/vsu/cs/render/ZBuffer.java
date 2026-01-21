package ru.vsu.cs.render;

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
            java.util.Arrays.fill(buffer[y], 1.0f); // far = 1
        }
    }

    public boolean testAndSet(int x, int y, float depth01) {
        if (x < 0 || x >= width || y < 0 || y >= height) return false;
        if (depth01 < 0f || depth01 > 1f) return false; // за клипом

        if (depth01 < buffer[y][x]) { // меньше = ближе
            buffer[y][x] = depth01;
            return true;
        }
        return false;
    }

    public int getWidth() { return width; }
    public int getHeight() { return height; }
}