package ru.vsu.cs.core;

import ru.vsu.cs.math.Vector3f;

public class LightSource {
    private Vector3f direction;
    private float intensity;

    public LightSource(float x, float y, float z, float intensity) {
        this.direction = new Vector3f(x, y, z).normalize(); // ✅ нормализуем
        this.intensity = intensity;
    }

    public Vector3f getDirection() { return direction; }
    public float getIntensity() { return intensity; }

    public void setDirection(Vector3f direction) {
        if (direction == null) return;
        this.direction = new Vector3f(direction).normalize(); // ✅ нормализуем
    }

    public void setIntensity(float intensity) { this.intensity = intensity; }
}
