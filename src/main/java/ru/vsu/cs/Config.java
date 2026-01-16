package ru.vsu.cs;

import ru.vsu.cs.math.Vector3f;

public class Config {
    public static Vector3f cameraPosition = new Vector3f(0, 0,100.0f);
    public static Vector3f cameraTarget = new Vector3f(0, 0,0);
    public static float cameraFov = 1.0f;
    public static float cameraNearPlane = 0.1f;
    public static float cameraFarPlane = 300.0f;


    public static final float placementRotationDelta = 0.05f;
    public static final float placementTranslationDelta = 0.2f;
    public static float placementScaleDelta = 0.1f;
}
