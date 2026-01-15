package ru.vsu.cs.geometry;

import ru.vsu.cs.math.Vector3f;

public class Placement {
    private Vector3f s;
    private Vector3f r; // в радианах!
    private Vector3f t;

    public Placement(float sx, float sy, float sz, float rx, float ry, float rz, float tx, float ty, float tz) {
        this.s = new Vector3f(sx, sy, sz);
        this.r = new Vector3f(rx, ry, rz); // радианы
        this.t = new Vector3f(tx, ty, tz);
    }


    public void setRotation(float rx, float ry, float rz) {
        this.r = new Vector3f(rx, ry, rz);
    }

    public void setRotationDegrees(float rxDeg, float ryDeg, float rzDeg) {
        this.r = new Vector3f(
                (float)Math.toRadians(rxDeg),
                (float)Math.toRadians(ryDeg),
                (float)Math.toRadians(rzDeg)
        );
    }


    public Vector3f getRotationDegrees() {
        return new Vector3f(
                (float)Math.toDegrees(r.getX()),
                (float)Math.toDegrees(r.getY()),
                (float)Math.toDegrees(r.getZ())
        );
    }

    public void setScale(float sx, float sy, float sz) {
        this.s = new Vector3f(sx, sy, sz);
    }

    public void setTranslate(float tx, float ty, float tz) {
        this.t = new Vector3f(tx, ty, tz);
    }

    public Vector3f getS() { return s; }
    public Vector3f getR() { return r; }
    public Vector3f getT() { return t; }
}