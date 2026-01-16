package ru.vsu.cs.geometry;

import ru.vsu.cs.math.Vector3f;

public class Placement {
    private Vector3f s;
    private Vector3f r;
    private Vector3f t;


    public Placement(float sx, float sy, float sz, float rx, float ry, float rz, float tx, float ty, float tz) {
        this.s = new Vector3f(sx, sy, sz);
        this.r = new Vector3f(rx, ry, rz);
        this.t = new Vector3f(tx, ty, tz);
    }

    public Placement() {
        this.s = new Vector3f(1, 1, 1);
        this.r = new Vector3f(0, 0, 0);
        this.t = new Vector3f(0, 0,0);
    }


    public void setRotation(float rx, float ry, float rz) {
        r.setVector(new float[]{rx, ry, rz});
    }


    public void setScale(float sx, float sy, float sz) {
        s.setVector(new float[]{sx, sy, sz});
    }

    public void setTranslate(float tx, float ty, float tz) {
        t.setVector(new float[]{tx, ty, tz});
    }

    public void addScaleToX(float deltaX) {
        if (s.getX() + deltaX > 0.1f) {
            s.addInPlace(new Vector3f(deltaX, 0, 0));
        }
    }

    public void addScaleToY(float deltaY) {
        if (s.getY() + deltaY > 0.1f) {
            s.addInPlace(new Vector3f(0, deltaY, 0));
        }
    }

    public void addScaleToZ(float deltaZ) {
        if (s.getZ() + deltaZ > 0.1f) {
            s.addInPlace(new Vector3f(0, 0, deltaZ));
        }
    }

    public void addScale(float delta) {
        if (s.getX() + delta > 0.1f && s.getY() + delta > 0.1f && s.getZ() + delta > 0.1f) {
            s.addInPlace(new Vector3f(delta, delta, delta));
        }
    }

    public void addRotationToX(float deltaX) {
        r.addInPlace(new Vector3f(deltaX, 0, 0));
    }

    public void addRotationToY(float deltaY) {
        r.addInPlace(new Vector3f(0, deltaY, 0));
    }

    public void addRotationToZ(float deltaZ) {
        r.addInPlace(new Vector3f(0, 0, deltaZ));
    }


    public void addTranslationToX(float deltaX) {
        t.addInPlace(new Vector3f(deltaX, 0, 0));
    }

    public void addTranslationToY(float deltaY) {
        t.addInPlace(new Vector3f(0, deltaY, 0));
    }

    public void addTranslationToZ(float deltaZ) {
        t.addInPlace(new Vector3f(0, 0, deltaZ));
    }





    public void setPlacement(float sx, float sy, float sz, float rx, float ry, float rz, float tx, float ty, float tz) {
        this.s = new Vector3f(sx, sy, sz);
        this.r = new Vector3f(rx, ry, rz);
        this.t = new Vector3f(tx, ty, tz);
    }


    public float getScaleX() { return s.getX(); }
    public float getScaleY() { return s.getY(); }
    public float getScaleZ() { return s.getZ(); }

    public float getRotationX() { return r.getX(); }
    public float getRotationY() { return r.getY(); }
    public float getRotationZ() { return r.getZ(); }

    public float getPositionX() { return t.getX(); }
    public float getPositionY() { return t.getY(); }
    public float getPositionZ() { return t.getZ(); }

    public Vector3f getS() {
        return s;
    }

    public Vector3f getR() {
        return r;
    }

    public Vector3f getT() {
        return t;
    }

    public float getScaleX() { return s.getX(); }
    public float getScaleY() { return s.getY(); }
    public float getScaleZ() { return s.getZ(); }

    public float getRotationX() { return r.getX(); }
    public float getRotationY() { return r.getY(); }
    public float getRotationZ() { return r.getZ(); }

    public float getPositionX() { return t.getX(); }
    public float getPositionY() { return t.getY(); }
    public float getPositionZ() { return t.getZ(); }

    public float[] getScaleArray() {
        return new float[]{s.getX(), s.getY(), s.getZ()};
    }

    public float[] getRotationArray() {
        return new float[]{r.getX(), r.getY(), r.getZ()};
    }

    public float[] getPositionArray() {
        return new float[]{t.getX(), t.getY(), t.getZ()};
    }
}
