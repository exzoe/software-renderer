package ru.vsu.cs.render;

import javafx.scene.image.PixelWriter;

/**
 * SupersampleBuffer: хранит hi-res буферы цвета и глубины.
 * depth хранится в диапазоне [0..1], где 0 ближе, 1 дальше.
 */
public class SupersampleBuffer {

    private final int outW;
    private final int outH;
    private final int factor;

    private final int hiW;
    private final int hiH;

    private final int[] color;   // ARGB, размер hiW*hiH
    private final float[] depth; // depth01, размер hiW*hiH

    public SupersampleBuffer(int outW, int outH, int factor) {
        if (outW <= 0 || outH <= 0) throw new IllegalArgumentException("Invalid out size");
        if (factor < 1) throw new IllegalArgumentException("factor must be >= 1");

        this.outW = outW;
        this.outH = outH;
        this.factor = factor;

        this.hiW = outW * factor;
        this.hiH = outH * factor;

        this.color = new int[hiW * hiH];
        this.depth = new float[hiW * hiH];
        clear(0xFF000000);
    }

    public int getOutW() { return outW; }
    public int getOutH() { return outH; }
    public int getFactor() { return factor; }

    public int getHiW() { return hiW; }
    public int getHiH() { return hiH; }

    /** Очистка цветом + глубиной (depth=1.0f) */
    public void clear(int argb) {
        java.util.Arrays.fill(color, argb);
        java.util.Arrays.fill(depth, 1.0f);
    }

    /**
     * Depth test + set в hi-res координатах.
     * x,y: [0..hiW-1], [0..hiH-1]
     */
    public boolean testAndSet(int x, int y, float depth01, int argb) {
        if (x < 0 || x >= hiW || y < 0 || y >= hiH) return false;
        if (depth01 < 0f || depth01 > 1f) return false;

        int idx = y * hiW + x;
        if (depth01 < depth[idx]) {
            depth[idx] = depth01;
            color[idx] = argb;
            return true;
        }
        return false;
    }

    /** Только запись цвета (без depth test) */
    public void setColor(int x, int y, int argb) {
        if (x < 0 || x >= hiW || y < 0 || y >= hiH) return;
        color[y * hiW + x] = argb;
    }

    /** Downsample (box filter) -> PixelWriter */
    public void resolveTo(PixelWriter pw) {
        if (pw == null) return;

        // усреднение factor*factor
        for (int y = 0; y < outH; y++) {
            int baseY = y * factor;
            for (int x = 0; x < outW; x++) {
                int baseX = x * factor;

                int sumA = 0, sumR = 0, sumG = 0, sumB = 0;

                for (int yy = 0; yy < factor; yy++) {
                    int row = (baseY + yy) * hiW;
                    for (int xx = 0; xx < factor; xx++) {
                        int c = color[row + (baseX + xx)];
                        sumA += (c >>> 24) & 255;
                        sumR += (c >>> 16) & 255;
                        sumG += (c >>> 8) & 255;
                        sumB += (c) & 255;
                    }
                }

                int div = factor * factor;
                int a = sumA / div;
                int r = sumR / div;
                int g = sumG / div;
                int b = sumB / div;

                pw.setArgb(x, y, (a << 24) | (r << 16) | (g << 8) | b);
            }
        }
    }

    /**
     * Опционально: перенос глубины из SSAA в обычный ZBuffer (min по блоку).
     * Это полезно, если ты хочешь потом поверх рисовать что-то с обычным zBuffer.
     */
    public void resolveDepthTo(ru.vsu.cs.render.ZBuffer zBuffer) {
        if (zBuffer == null) return;
        if (zBuffer.getWidth() != outW || zBuffer.getHeight() != outH) return;

        for (int y = 0; y < outH; y++) {
            int baseY = y * factor;
            for (int x = 0; x < outW; x++) {
                int baseX = x * factor;

                float best = 1.0f;
                for (int yy = 0; yy < factor; yy++) {
                    int row = (baseY + yy) * hiW;
                    for (int xx = 0; xx < factor; xx++) {
                        float d = depth[row + (baseX + xx)];
                        if (d < best) best = d;
                    }
                }

                // записываем через testAndSet, чтобы соблюсти логику ZBuffer
                zBuffer.testAndSet(x, y, best);
            }
        }
    }

    /** Чтобы WireframeAA не ругался на toArgb */
    public static int toArgb(javafx.scene.paint.Color c) {
        int a = (int) Math.round(c.getOpacity() * 255.0);
        int r = (int) Math.round(c.getRed() * 255.0);
        int g = (int) Math.round(c.getGreen() * 255.0);
        int b = (int) Math.round(c.getBlue() * 255.0);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }
}
