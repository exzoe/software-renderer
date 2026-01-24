package ru.vsu.cs.core;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.image.PixelReader;
import javafx.scene.image.PixelWriter;
import javafx.scene.paint.Color;
import ru.vsu.cs.geometry.*;
import ru.vsu.cs.math.*;
import ru.vsu.cs.render.SupersampleBuffer;
import ru.vsu.cs.render.ZBuffer;
import ru.vsu.cs.texture.Texture;

import java.lang.reflect.Method;
import java.util.List;

public class RenderEngine {

    // ---------------- PUBLIC API ----------------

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

        // Оси (оставляем)
        renderAxes(gc, camera, width, height);

        // матрицы 1 раз на сцену
        Matrix4f view = GraphicConveyor.getViewMatrix(camera);
        Matrix4f proj = GraphicConveyor.getProjectionMatrix(camera);

        PixelWriter pw = gc.getPixelWriter();
        LightSource light = getMainLightSafe(scene);

        for (ModelContainer container : scene.getModelContainers()) {
            if (container == null || container.getModel() == null) continue;
            renderModelNormal(pw, container, width, height, zBuffer, view, proj,
                    wireframe, useTexture, useLighting, light);
        }
    }

    /**
     * SSAA pipeline: рисуем в ssaa. resolve делает MainWindow.
     */
    public static void renderSceneSSAA(
            final GraphicsContext gc, // оставлен для совместимости вызова
            final SupersampleBuffer ssaa,
            final Camera camera,
            final Scene3D scene,
            final int width,
            final int height,
            final boolean wireframe,
            final boolean useTexture,
            final boolean useLighting
    ) {
        if (ssaa == null || camera == null || scene == null) return;

        ssaa.clear(0xFF000000);

        Matrix4f view = GraphicConveyor.getViewMatrix(camera);
        Matrix4f proj = GraphicConveyor.getProjectionMatrix(camera);

        LightSource light = getMainLightSafe(scene);

        for (ModelContainer container : scene.getModelContainers()) {
            if (container == null || container.getModel() == null) continue;
            renderModelSSAA(ssaa, container, width, height, view, proj,
                    wireframe, useTexture, useLighting, light);
        }

        // axes рисуем ПОСЛЕ resolve в MainWindow
    }

    // ---------------- NORMAL PIPELINE ----------------

    private static void renderModelNormal(
            final PixelWriter pw,
            final ModelContainer container,
            final int width,
            final int height,
            final ZBuffer zBuffer,
            final Matrix4f view,
            final Matrix4f proj,
            final boolean wireframe,
            final boolean useTexture,
            final boolean useLighting,
            final LightSource light
    ) {
        Model mesh = container.getModel();
        Placement placement = container.getPlacement();

        Matrix4f model = GraphicConveyor.getModelMatrix(placement);
        Matrix4f mv = view.mul(model);
        Matrix4f mvp = proj.mul(mv);

        TexInfo texInfo = getTexInfo(container.getTexture());

        for (Polygon p : mesh.polygons) {
            List<Integer> vi = p.getVertexIndices();
            if (vi == null || vi.size() != 3) continue;

            int i0 = vi.get(0), i1 = vi.get(1), i2 = vi.get(2);

            Vector3f v0 = mesh.vertices.get(i0);
            Vector3f v1 = mesh.vertices.get(i1);
            Vector3f v2 = mesh.vertices.get(i2);

            // view-space позиции (для L из камеры)
            Vector3f p0v = mulPoint(mv, v0);
            Vector3f p1v = mulPoint(mv, v1);
            Vector3f p2v = mulPoint(mv, v2);

            // нормали вершин (если нет — fallback на face)
            Vector3f n0 = getVertexNormal(mesh, p, 0, v0, v1, v2);
            Vector3f n1 = getVertexNormal(mesh, p, 1, v0, v1, v2);
            Vector3f n2 = getVertexNormal(mesh, p, 2, v0, v1, v2);

            // корректно переносим нормали в view-space
            Vector3f n0v = transformNormalToView(placement, n0, view).normalize();
            Vector3f n1v = transformNormalToView(placement, n1, view).normalize();
            Vector3f n2v = transformNormalToView(placement, n2, view).normalize();

            ScreenV s0 = toScreen(mvp, width, height, v0, p, mesh, 0, p0v, n0v);
            ScreenV s1 = toScreen(mvp, width, height, v1, p, mesh, 1, p1v, n1v);
            ScreenV s2 = toScreen(mvp, width, height, v2, p, mesh, 2, p2v, n2v);
            if (s0 == null || s1 == null || s2 == null) continue;

            // Fill + Z
            if (zBuffer != null) {
                rasterizeTrianglePhongNormal(pw, zBuffer, s0, s1, s2, texInfo, useTexture, useLighting, light);
            }

            // Wireframe + Z (как у тебя)
            if (wireframe && zBuffer != null) {
                int lineArgb = 0xFF000000;
                drawDepthLineNormal(pw, zBuffer, s0, s1, lineArgb);
                drawDepthLineNormal(pw, zBuffer, s1, s2, lineArgb);
                drawDepthLineNormal(pw, zBuffer, s2, s0, lineArgb);
            }
        }
    }

    private static void rasterizeTrianglePhongNormal(
            PixelWriter pw,
            ZBuffer z,
            ScreenV a, ScreenV b, ScreenV c,
            TexInfo tex,
            boolean useTexture,
            boolean useLighting,
            LightSource light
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

        final int baseArgb = 0xFFD0D0D0;

        // параметры света
        float ambient = 0.25f;
        float intensity = 1.0f;
        if (light != null) {
            intensity = light.getIntensity();
        }

        for (int y = minY; y <= maxY; y++) {
            float py = y + 0.5f;
            for (int x = minX; x <= maxX; x++) {
                float px = x + 0.5f;

                float w0 = edge(bx, by, cx, cy, px, py) * sign;
                float w1 = edge(cx, cy, ax, ay, px, py) * sign;
                float w2 = edge(ax, ay, bx, by, px, py) * sign;
                if (w0 < 0 || w1 < 0 || w2 < 0) continue;

                float b0 = w0 * invArea, b1 = w1 * invArea, b2 = w2 * invArea;

                // perspective correct
                float invW = b0 * a.invW + b1 * b.invW + b2 * c.invW;
                if (invW <= 1e-8f) continue;

                float zOverW = b0 * a.zOverW + b1 * b.zOverW + b2 * c.zOverW;
                float zNdc = zOverW / invW;
                float depth01 = (zNdc + 1f) * 0.5f;

                if (!z.testAndSet(x, y, depth01)) continue;

                int argb = baseArgb;

                // texture
                if (useTexture && tex.pr != null && a.hasUV && b.hasUV && c.hasUV) {
                    float uOverW = b0 * a.uOverW + b1 * b.uOverW + b2 * c.uOverW;
                    float vOverW = b0 * a.vOverW + b1 * b.vOverW + b2 * c.vOverW;
                    float u = uOverW / invW;
                    float v = vOverW / invW;
                    argb = sampleTextureARGB(tex, u, v);
                }

                // lighting (Phong)
                float k = 1.0f;
                if (useLighting) {
                    // нормаль в пикселе (perspective-correct)
                    float nx = (b0 * a.nxOverW + b1 * b.nxOverW + b2 * c.nxOverW) / invW;
                    float ny = (b0 * a.nyOverW + b1 * b.nyOverW + b2 * c.nyOverW) / invW;
                    float nz = (b0 * a.nzOverW + b1 * b.nzOverW + b2 * c.nzOverW) / invW;
                    Vector3f n = new Vector3f(nx, ny, nz).normalize();

                    // позиция в пикселе (view-space) чтобы свет "из камеры"
                    float pxv = (b0 * a.pxOverW + b1 * b.pxOverW + b2 * c.pxOverW) / invW;
                    float pyv = (b0 * a.pyOverW + b1 * b.pyOverW + b2 * c.pyOverW) / invW;
                    float pzv = (b0 * a.pzOverW + b1 * b.pzOverW + b2 * c.pzOverW) / invW;

                    // L: из точки к камере (0,0,0)
                    Vector3f L = new Vector3f(-pxv, -pyv, -pzv).normalize();

                    float ndotl = Math.max(0f, n.dot(L));
                    float diffuse = ndotl * intensity;

                    // specular (дешево)
                    float spec = 0f;
                    if (ndotl > 0f) {
                        float shininess = 32f;
                        spec = (float) Math.pow(ndotl, shininess) * 0.35f;
                    }

                    k = clamp01(ambient + diffuse + spec);
                }

                argb = applyLightArgb(argb, k);
                pw.setArgb(x, y, argb);
            }
        }
    }

    private static void drawDepthLineNormal(PixelWriter pw, ZBuffer z, ScreenV a, ScreenV b, int argb) {
        int x0 = Math.round(a.x), y0 = Math.round(a.y);
        int x1 = Math.round(b.x), y1 = Math.round(b.y);

        int dx = Math.abs(x1 - x0);
        int dy = Math.abs(y1 - y0);
        int steps = Math.max(dx, dy);
        if (steps == 0) {
            float depth01 = clamp01((a.zNdc + 1f) * 0.5f);
            if (z.testAndSet(x0, y0, depth01)) pw.setArgb(x0, y0, argb);
            return;
        }

        for (int i = 0; i <= steps; i++) {
            float t = i / (float) steps;
            int x = Math.round(x0 + (x1 - x0) * t);
            int y = Math.round(y0 + (y1 - y0) * t);

            float zNdc = a.zNdc + (b.zNdc - a.zNdc) * t;
            float depth01 = clamp01((zNdc + 1f) * 0.5f);

            if (z.testAndSet(x, y, depth01)) {
                pw.setArgb(x, y, argb);
            }
        }
    }

    // ---------------- SSAA PIPELINE ----------------

    private static void renderModelSSAA(
            final SupersampleBuffer ssaa,
            final ModelContainer container,
            final int width,
            final int height,
            final Matrix4f view,
            final Matrix4f proj,
            final boolean wireframe,
            final boolean useTexture,
            final boolean useLighting,
            final LightSource light
    ) {
        Model mesh = container.getModel();
        Placement placement = container.getPlacement();

        Matrix4f model = GraphicConveyor.getModelMatrix(placement);
        Matrix4f mv = view.mul(model);
        Matrix4f mvp = proj.mul(mv);

        TexInfo texInfo = getTexInfo(container.getTexture());
        int factor = ssaa.getFactor();

        float ambient = 0.25f;
        float intensity = 1.0f;
        if (light != null) intensity = light.getIntensity();

        for (Polygon p : mesh.polygons) {
            List<Integer> vi = p.getVertexIndices();
            if (vi == null || vi.size() != 3) continue;

            int i0 = vi.get(0), i1 = vi.get(1), i2 = vi.get(2);
            Vector3f v0 = mesh.vertices.get(i0);
            Vector3f v1 = mesh.vertices.get(i1);
            Vector3f v2 = mesh.vertices.get(i2);

            Vector3f p0v = mulPoint(mv, v0);
            Vector3f p1v = mulPoint(mv, v1);
            Vector3f p2v = mulPoint(mv, v2);

            Vector3f n0 = getVertexNormal(mesh, p, 0, v0, v1, v2);
            Vector3f n1 = getVertexNormal(mesh, p, 1, v0, v1, v2);
            Vector3f n2 = getVertexNormal(mesh, p, 2, v0, v1, v2);

            Vector3f n0v = transformNormalToView(placement, n0, view).normalize();
            Vector3f n1v = transformNormalToView(placement, n1, view).normalize();
            Vector3f n2v = transformNormalToView(placement, n2, view).normalize();

            ScreenV s0 = toScreen(mvp, width, height, v0, p, mesh, 0, p0v, n0v);
            ScreenV s1 = toScreen(mvp, width, height, v1, p, mesh, 1, p1v, n1v);
            ScreenV s2 = toScreen(mvp, width, height, v2, p, mesh, 2, p2v, n2v);
            if (s0 == null || s1 == null || s2 == null) continue;

            rasterizeTriangleSSAA_Phong(ssaa, s0, s1, s2, texInfo, useTexture, useLighting, ambient, intensity);

            if (wireframe) {
                int lineArgb = 0xFF000000;
                drawDepthLineSSAA(ssaa, s0, s1, lineArgb, factor);
                drawDepthLineSSAA(ssaa, s1, s2, lineArgb, factor);
                drawDepthLineSSAA(ssaa, s2, s0, lineArgb, factor);
            }
        }
    }

    private static void rasterizeTriangleSSAA_Phong(
            SupersampleBuffer ssaa,
            ScreenV a, ScreenV b, ScreenV c,
            TexInfo tex,
            boolean useTexture,
            boolean useLighting,
            float ambient,
            float intensity
    ) {
        int factor = ssaa.getFactor();
        int hiW = ssaa.getHiW();
        int hiH = ssaa.getHiH();

        float ax = a.x * factor, ay = a.y * factor;
        float bx = b.x * factor, by = b.y * factor;
        float cx = c.x * factor, cy = c.y * factor;

        int minX = (int) Math.max(0, Math.floor(Math.min(ax, Math.min(bx, cx))));
        int maxX = (int) Math.min(hiW - 1, Math.ceil(Math.max(ax, Math.max(bx, cx))));
        int minY = (int) Math.max(0, Math.floor(Math.min(ay, Math.min(by, cy))));
        int maxY = (int) Math.min(hiH - 1, Math.ceil(Math.max(ay, Math.max(by, cy))));

        float area = edge(ax, ay, bx, by, cx, cy);
        if (Math.abs(area) < 1e-6f) return;

        float sign = area > 0 ? 1f : -1f;
        area *= sign;
        float invArea = 1f / area;

        final int baseArgb = 0xFFD0D0D0;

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
                float zNdc = zOverW / invW;
                float depth01 = (zNdc + 1f) * 0.5f;

                int argb = baseArgb;

                if (useTexture && tex.pr != null && a.hasUV && b.hasUV && c.hasUV) {
                    float uOverW = b0 * a.uOverW + b1 * b.uOverW + b2 * c.uOverW;
                    float vOverW = b0 * a.vOverW + b1 * b.vOverW + b2 * c.vOverW;
                    float u = uOverW / invW;
                    float v = vOverW / invW;
                    argb = sampleTextureARGB(tex, u, v);
                }

                float k = 1.0f;
                if (useLighting) {
                    float nx = (b0 * a.nxOverW + b1 * b.nxOverW + b2 * c.nxOverW) / invW;
                    float ny = (b0 * a.nyOverW + b1 * b.nyOverW + b2 * c.nyOverW) / invW;
                    float nz = (b0 * a.nzOverW + b1 * b.nzOverW + b2 * c.nzOverW) / invW;
                    Vector3f n = new Vector3f(nx, ny, nz).normalize();

                    float pxv = (b0 * a.pxOverW + b1 * b.pxOverW + b2 * c.pxOverW) / invW;
                    float pyv = (b0 * a.pyOverW + b1 * b.pyOverW + b2 * c.pyOverW) / invW;
                    float pzv = (b0 * a.pzOverW + b1 * b.pzOverW + b2 * c.pzOverW) / invW;

                    Vector3f L = new Vector3f(-pxv, -pyv, -pzv).normalize();
                    float ndotl = Math.max(0f, n.dot(L));
                    float diffuse = ndotl * intensity;

                    float spec = 0f;
                    if (ndotl > 0f) {
                        float shininess = 32f;
                        spec = (float) Math.pow(ndotl, shininess) * 0.35f;
                    }

                    k = clamp01(ambient + diffuse + spec);
                }

                argb = applyLightArgb(argb, k);
                ssaa.testAndSet(x, y, depth01, argb);
            }
        }
    }

    private static void drawDepthLineSSAA(SupersampleBuffer ssaa, ScreenV a, ScreenV b, int argb, int factor) {
        int x0 = Math.round(a.x * factor);
        int y0 = Math.round(a.y * factor);
        int x1 = Math.round(b.x * factor);
        int y1 = Math.round(b.y * factor);

        int dx = Math.abs(x1 - x0);
        int dy = Math.abs(y1 - y0);
        int steps = Math.max(dx, dy);

        if (steps == 0) {
            float depth01 = clamp01((a.zNdc + 1f) * 0.5f);
            ssaa.testAndSet(x0, y0, depth01, argb);
            return;
        }

        for (int i = 0; i <= steps; i++) {
            float t = i / (float) steps;
            int x = Math.round(x0 + (x1 - x0) * t);
            int y = Math.round(y0 + (y1 - y0) * t);

            float zNdc = a.zNdc + (b.zNdc - a.zNdc) * t;
            float depth01 = clamp01((zNdc + 1f) * 0.5f);

            ssaa.testAndSet(x, y, depth01, argb);
        }
    }

    // ---------------- Screen Vertex ----------------

    private static class ScreenV {
        float x, y;      // screen
        float invW;      // 1/clipW
        float zOverW;    // ndcZ * invW
        float zNdc;      // ndcZ (lines)

        boolean hasUV;
        float uOverW, vOverW;

        // view position (perspective-correct)
        float pxOverW, pyOverW, pzOverW;

        // view normal (perspective-correct)
        float nxOverW, nyOverW, nzOverW;
    }

    private static ScreenV toScreen(
            Matrix4f mvp, int width, int height, Vector3f v,
            Polygon p, Model mesh, int corner,
            Vector3f posView,
            Vector3f normalView
    ) {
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
        s.zNdc = ndcZ;
        s.zOverW = ndcZ * s.invW;

        // view pos
        s.pxOverW = posView.getX() * s.invW;
        s.pyOverW = posView.getY() * s.invW;
        s.pzOverW = posView.getZ() * s.invW;

        // view normal
        s.nxOverW = normalView.getX() * s.invW;
        s.nyOverW = normalView.getY() * s.invW;
        s.nzOverW = normalView.getZ() * s.invW;

        // UV
        if (p.getTextureVertexIndices() != null
                && p.getTextureVertexIndices().size() == 3
                && mesh.textureVertices != null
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

    // ---------------- Normals ----------------

    private static Vector3f getVertexNormal(Model mesh, Polygon p, int corner, Vector3f v0, Vector3f v1, Vector3f v2) {
        if (mesh.normals != null && !mesh.normals.isEmpty()
                && p.getNormalIndices() != null && p.getNormalIndices().size() == 3) {
            int ni = p.getNormalIndices().get(corner);
            if (ni >= 0 && ni < mesh.normals.size()) return mesh.normals.get(ni);
        }
        // fallback: face normal
        return v1.sub(v0).cross(v2.sub(v0)).normalize();
    }

    /**
     * Корректный перенос нормали:
     * world: nW = R * (nLocal / S)
     * view:  nV = viewRotation * nW
     */
    private static Vector3f transformNormalToView(Placement pl, Vector3f nLocal, Matrix4f view) {
        Vector3f s = pl.getS();
        float sx = Math.max(1e-6f, s.getX());
        float sy = Math.max(1e-6f, s.getY());
        float sz = Math.max(1e-6f, s.getZ());

        Vector3f n = new Vector3f(nLocal.getX() / sx, nLocal.getY() / sy, nLocal.getZ() / sz);

        Vector3f r = pl.getR();
        Quaternion q = Quaternion.fromEuler(r.getX(), r.getY(), r.getZ());
        Vector3f nWorld = q.rotateVector(n).normalize();

        float[][] vm = view.getMatrix();
        float x = vm[0][0]*nWorld.getX() + vm[0][1]*nWorld.getY() + vm[0][2]*nWorld.getZ();
        float y = vm[1][0]*nWorld.getX() + vm[1][1]*nWorld.getY() + vm[1][2]*nWorld.getZ();
        float z = vm[2][0]*nWorld.getX() + vm[2][1]*nWorld.getY() + vm[2][2]*nWorld.getZ();
        return new Vector3f(x, y, z).normalize();
    }

    // ---------------- Texture ----------------

    private static class TexInfo {
        PixelReader pr;
        int w;
        int h;
    }

    private static TexInfo getTexInfo(Texture tex) {
        TexInfo info = new TexInfo();
        if (tex == null || !tex.isValid()) return info;

        Image img = tex.getImage();
        if (img == null) return info;

        info.pr = img.getPixelReader();
        info.w = (int) img.getWidth();
        info.h = (int) img.getHeight();
        return info;
    }

    private static int sampleTextureARGB(TexInfo tex, float u, float v) {
        if (tex.pr == null || tex.w <= 0 || tex.h <= 0) return 0xFFFFFFFF;

        float uu = u - (float) Math.floor(u);
        float vv = v - (float) Math.floor(v);
        vv = 1f - vv;

        int x = (int) (uu * (tex.w - 1) + 0.5f);
        int y = (int) (vv * (tex.h - 1) + 0.5f);

        Color c = tex.pr.getColor(clampInt(x, 0, tex.w - 1), clampInt(y, 0, tex.h - 1));
        return colorToArgb(c);
    }

    // ---------------- Helpers (оставляем) ----------------

    private static float edge(float ax, float ay, float bx, float by, float px, float py) {
        return (bx - ax) * (py - ay) - (by - ay) * (px - ax);
    }

    private static Vector3f mulPoint(Matrix4f m, Vector3f v) {
        Vector4f r = m.mul(new Vector4f(v.getX(), v.getY(), v.getZ(), 1f));
        float w = r.getW();
        if (Math.abs(w) < 1e-6f) w = 1e-6f;
        return new Vector3f(r.getX() / w, r.getY() / w, r.getZ() / w);
    }

    private static float clamp01(float v) {
        return Math.max(0f, Math.min(1f, v));
    }

    private static int clampInt(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    private static int colorToArgb(Color c) {
        int a = (int) Math.round(c.getOpacity() * 255.0);
        int r = (int) Math.round(c.getRed() * 255.0);
        int g = (int) Math.round(c.getGreen() * 255.0);
        int b = (int) Math.round(c.getBlue() * 255.0);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private static int applyLightArgb(int argb, float k) {
        int a = (argb >>> 24) & 255;
        int r = (argb >>> 16) & 255;
        int g = (argb >>> 8) & 255;
        int b = (argb) & 255;

        r = (int) (r * k);
        g = (int) (g * k);
        b = (int) (b * k);

        r = clampInt(r, 0, 255);
        g = clampInt(g, 0, 255);
        b = clampInt(b, 0, 255);

        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    // ---------------- Light access ----------------

    private static LightSource getMainLightSafe(Scene3D scene) {
        if (scene == null) return null;

        try {
            Method m = scene.getClass().getMethod("getMainLight");
            Object o = m.invoke(scene);
            if (o instanceof LightSource ls) return ls;
        } catch (Exception ignored) {}

        try {
            Method m = scene.getClass().getMethod("getLightSources");
            Object o = m.invoke(scene);
            if (o instanceof java.util.List<?> list && !list.isEmpty() && list.get(0) instanceof LightSource ls) {
                return ls;
            }
        } catch (Exception ignored) {}

        return null;
    }

    // ---------------- Axes (оставил твою логику) ----------------

    public static void renderAxes(
            final GraphicsContext gc,
            final Camera camera,
            final int width,
            final int height
    ) {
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
