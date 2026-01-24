package ru.vsu.cs.render;

import javafx.scene.paint.Color;

public class WireframeAA {

    public static void drawDepthLineSSAA(
            SupersampleBuffer buf,
            float x0, float y0, float z0,
            float x1, float y1, float z1,
            Color color
    ) {
        int argb = SupersampleBuffer.toArgb(color);

        int ix0 = Math.round(x0);
        int iy0 = Math.round(y0);
        int ix1 = Math.round(x1);
        int iy1 = Math.round(y1);

        int dx = Math.abs(ix1 - ix0);
        int dy = Math.abs(iy1 - iy0);
        int steps = Math.max(dx, dy);

        // ✅ bias чтобы wireframe не "проигрывал" заливке
        final float bias = 1e-5f;

        if (steps == 0) {
            float zz = clamp01(z0 - bias);
            buf.testAndSet(ix0, iy0, zz, argb);
            return;
        }

        for (int i = 0; i <= steps; i++) {
            float t = i / (float) steps;
            int x = Math.round(ix0 + (ix1 - ix0) * t);
            int y = Math.round(iy0 + (iy1 - iy0) * t);

            float z = z0 + (z1 - z0) * t;
            z = clamp01(z - bias);

            buf.testAndSet(x, y, z, argb);
        }
    }

    private static float clamp01(float v) {
        return Math.max(0f, Math.min(1f, v));
    }
}
