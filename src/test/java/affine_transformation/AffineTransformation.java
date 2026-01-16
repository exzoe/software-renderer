package affine_transformation;

import org.junit.jupiter.api.Test;
import ru.vsu.cs.geometry.Placement;
import ru.vsu.cs.math.Matrix4f;
import ru.vsu.cs.math.Quaternion;
import ru.vsu.cs.math.Vector3f;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

public class AffineTransformation {
    @Test
    public void testGetModelMatrix_IdentityPlacement() {
        Placement placement = new Placement();

        Matrix4f modelMatrix = getModelMatrix(placement);
        float[][] matrix = modelMatrix.getMatrix();

        assertArrayEquals(new float[]{1, 0, 0, 0}, matrix[0], 0.0001f);
        assertArrayEquals(new float[]{0, 1, 0, 0}, matrix[1], 0.0001f);
        assertArrayEquals(new float[]{0, 0, 1, 0}, matrix[2], 0.0001f);
        assertArrayEquals(new float[]{0, 0, 0, 1}, matrix[3], 0.0001f);
    }

    @Test
    public void testGetModelMatrix_TranslationOnly() {
        Placement placement = new Placement();
        placement.setTranslate(10, 20, 30);

        Matrix4f modelMatrix = getModelMatrix(placement);
        float[][] matrix = modelMatrix.getMatrix();

        assertArrayEquals(new float[]{1, 0, 0, 10}, matrix[0], 0.0001f);
        assertArrayEquals(new float[]{0, 1, 0, 20}, matrix[1], 0.0001f);
        assertArrayEquals(new float[]{0, 0, 1, 30}, matrix[2], 0.0001f);
        assertArrayEquals(new float[]{0, 0, 0, 1}, matrix[3], 0.0001f);
    }

    @Test
    public void testGetModelMatrix_ScaleOnly() {
        Placement placement = new Placement();
        placement.setScale(2, 3, 4);

        Matrix4f modelMatrix = getModelMatrix(placement);
        float[][] matrix = modelMatrix.getMatrix();

        assertArrayEquals(new float[]{2, 0, 0, 0}, matrix[0], 0.0001f);
        assertArrayEquals(new float[]{0, 3, 0, 0}, matrix[1], 0.0001f);
        assertArrayEquals(new float[]{0, 0, 4, 0}, matrix[2], 0.0001f);
        assertArrayEquals(new float[]{0, 0, 0, 1}, matrix[3], 0.0001f);
    }

    @Test
    public void testGetModelMatrix_UniformScale() {
        Placement placement = new Placement();
        placement.setScale(5, 5, 5);

        Matrix4f modelMatrix = getModelMatrix(placement);
        float[][] matrix = modelMatrix.getMatrix();

        assertArrayEquals(new float[]{5, 0, 0, 0}, matrix[0], 0.0001f);
        assertArrayEquals(new float[]{0, 5, 0, 0}, matrix[1], 0.0001f);
        assertArrayEquals(new float[]{0, 0, 5, 0}, matrix[2], 0.0001f);
        assertArrayEquals(new float[]{0, 0, 0, 1}, matrix[3], 0.0001f);
    }

    @Test
    public void testGetModelMatrix_RotationOnlyX() {
        Placement placement = new Placement();
        float radians90 = (float) Math.toRadians(90);
        placement.setRotation(0, 0, radians90);

        Matrix4f modelMatrix = getModelMatrix(placement);
        float[][] matrix = modelMatrix.getMatrix();

        float cos90 = (float) Math.cos(radians90);
        float sin90 = (float) Math.sin(radians90);

        assertArrayEquals(new float[]{1, 0, 0, 0}, matrix[0], 0.0001f);
        assertArrayEquals(new float[]{0, cos90, -sin90, 0}, matrix[1], 0.0001f);
        assertArrayEquals(new float[]{0, sin90, cos90, 0}, matrix[2], 0.0001f);
        assertArrayEquals(new float[]{0, 0, 0, 1}, matrix[3], 0.0001f);
    }

    @Test
    public void testGetModelMatrix_RotationOnlyY() {
        Placement placement = new Placement();
        float radians90 = (float) Math.toRadians(90);
        placement.setRotation(0, radians90, 0);

        Matrix4f modelMatrix = getModelMatrix(placement);
        float[][] matrix = modelMatrix.getMatrix();

        float cos90 = (float) Math.cos(radians90);
        float sin90 = (float) Math.sin(radians90);

        assertArrayEquals(new float[]{cos90, 0, sin90, 0}, matrix[0], 0.0001f);
        assertArrayEquals(new float[]{0, 1, 0, 0}, matrix[1], 0.0001f);
        assertArrayEquals(new float[]{-sin90, 0, cos90, 0}, matrix[2], 0.0001f);
        assertArrayEquals(new float[]{0, 0, 0, 1}, matrix[3], 0.0001f);
    }

    @Test
    public void testGetModelMatrix_RotationOnlyZ() {
        Placement placement = new Placement();
        float radians90 = (float) Math.toRadians(90);
        placement.setRotation(radians90, 0, 0);

        Matrix4f modelMatrix = getModelMatrix(placement);
        float[][] matrix = modelMatrix.getMatrix();

        float cos90 = (float) Math.cos(radians90);
        float sin90 = (float) Math.sin(radians90);

        assertArrayEquals(new float[]{cos90, -sin90, 0, 0}, matrix[0], 0.0001f);
        assertArrayEquals(new float[]{sin90, cos90, 0, 0}, matrix[1], 0.0001f);
        assertArrayEquals(new float[]{0, 0, 1, 0}, matrix[2], 0.0001f);
        assertArrayEquals(new float[]{0, 0, 0, 1}, matrix[3], 0.0001f);
    }

    @Test
    public void testGetModelMatrix_AllComponents() {
        float radians30 = (float) Math.toRadians(30);
        float radians45 = (float) Math.toRadians(45);
        float radians60 = (float) Math.toRadians(60);

        Placement placement = new Placement(2, 3, 4, radians60, radians45, radians30, 10, 20, 30);

        Matrix4f modelMatrix = getModelMatrix(placement);
        float[][] matrix = modelMatrix.getMatrix();

        assertNotNull(matrix);
        assertEquals(4, matrix.length);
        assertEquals(4, matrix[0].length);

        float cos30 = (float) Math.cos(radians30);
        float sin30 = (float) Math.sin(radians30);
        float cos45 = (float) Math.cos(radians45);
        float sin45 = (float) Math.sin(radians45);
        float cos60 = (float) Math.cos(radians60);
        float sin60 = (float) Math.sin(radians60);

        float r00 = cos60 * cos45;
        float r01 = cos60 * sin45 * sin30 - sin60 * cos30;
        float r02 = cos60 * sin45 * cos30 + sin60 * sin30;

        float r10 = sin60 * cos45;
        float r11 = sin60 * sin45 * sin30 + cos60 * cos30;
        float r12 = sin60 * sin45 * cos30 - cos60 * sin30;

        float r20 = -sin45;
        float r21 = cos45 * sin30;
        float r22 = cos45 * cos30;

        assertArrayEquals(new float[]{r00 * 2, r01 * 3, r02 * 4, 10}, matrix[0], 0.0001f);
        assertArrayEquals(new float[]{r10 * 2, r11 * 3, r12 * 4, 20}, matrix[1], 0.0001f);
        assertArrayEquals(new float[]{r20 * 2, r21 * 3, r22 * 4, 30}, matrix[2], 0.0001f);
        assertArrayEquals(new float[]{0, 0, 0, 1}, matrix[3], 0.0001f);
    }

    @Test
    public void testGetModelMatrix_NegativeScale() {
        Placement placement = new Placement();
        placement.setScale(-1, -2, -3);

        Matrix4f modelMatrix = getModelMatrix(placement);
        float[][] matrix = modelMatrix.getMatrix();

        assertArrayEquals(new float[]{-1, 0, 0, 0}, matrix[0], 0.0001f);
        assertArrayEquals(new float[]{0, -2, 0, 0}, matrix[1], 0.0001f);
        assertArrayEquals(new float[]{0, 0, -3, 0}, matrix[2], 0.0001f);
        assertArrayEquals(new float[]{0, 0, 0, 1}, matrix[3], 0.0001f);
    }

    @Test
    public void testGetModelMatrix_FractionalScale() {
        Placement placement = new Placement();
        placement.setScale(0.5f, 1.5f, 2.5f);

        Matrix4f modelMatrix = getModelMatrix(placement);
        float[][] matrix = modelMatrix.getMatrix();

        assertArrayEquals(new float[]{0.5f, 0, 0, 0}, matrix[0], 0.0001f);
        assertArrayEquals(new float[]{0, 1.5f, 0, 0}, matrix[1], 0.0001f);
        assertArrayEquals(new float[]{0, 0, 2.5f, 0}, matrix[2], 0.0001f);
        assertArrayEquals(new float[]{0, 0, 0, 1}, matrix[3], 0.0001f);
    }

    @Test
    public void testGetModelMatrix_ZeroScale() {
        Placement placement = new Placement();
        placement.setScale(0, 0, 0);

        Matrix4f modelMatrix = getModelMatrix(placement);
        float[][] matrix = modelMatrix.getMatrix();

        assertArrayEquals(new float[]{0, 0, 0, 0}, matrix[0], 0.0001f);
        assertArrayEquals(new float[]{0, 0, 0, 0}, matrix[1], 0.0001f);
        assertArrayEquals(new float[]{0, 0, 0, 0}, matrix[2], 0.0001f);
        assertArrayEquals(new float[]{0, 0, 0, 1}, matrix[3], 0.0001f);
    }

    @Test
    public void testGetModelMatrix_NegativeRotation() {
        Placement placement = new Placement();
        float radians30 = (float) Math.toRadians(30);
        float radians45 = (float) Math.toRadians(45);
        float radians60 = (float) Math.toRadians(60);

        // Отрицательные углы
        placement.setRotation(-radians60, -radians45, -radians30);

        Matrix4f modelMatrix = getModelMatrix(placement);
        float[][] matrix = modelMatrix.getMatrix();

        // Для отрицательных углов используем cos(-θ) = cos(θ), sin(-θ) = -sin(θ)
        float cos30 = (float) Math.cos(radians30);
        float sin30 = (float) Math.sin(radians30);
        float cos45 = (float) Math.cos(radians45);
        float sin45 = (float) Math.sin(radians45);
        float cos60 = (float) Math.cos(radians60);
        float sin60 = (float) Math.sin(radians60);

        // Для отрицательных углов: cos(-θ) = cos(θ), sin(-θ) = -sin(θ)
        float cosNeg30 = cos30;
        float sinNeg30 = -sin30;
        float cosNeg45 = cos45;
        float sinNeg45 = -sin45;
        float cosNeg60 = cos60;
        float sinNeg60 = -sin60;

        // Формулы для вращений с отрицательными углами
        float r00 = cosNeg60 * cosNeg45;
        float r01 = cosNeg60 * sinNeg45 * sinNeg30 - sinNeg60 * cosNeg30;
        float r02 = cosNeg60 * sinNeg45 * cosNeg30 + sinNeg60 * sinNeg30;

        float r10 = sinNeg60 * cosNeg45;
        float r11 = sinNeg60 * sinNeg45 * sinNeg30 + cosNeg60 * cosNeg30;
        float r12 = sinNeg60 * sinNeg45 * cosNeg30 - cosNeg60 * sinNeg30;

        float r20 = -sinNeg45;
        float r21 = cosNeg45 * sinNeg30;
        float r22 = cosNeg45 * cosNeg30;

        // Проверяем всю матрицу вращения
        assertArrayEquals(new float[]{r00, r01, r02, 0}, matrix[0], 0.0001f);
        assertArrayEquals(new float[]{r10, r11, r12, 0}, matrix[1], 0.0001f);
        assertArrayEquals(new float[]{r20, r21, r22, 0}, matrix[2], 0.0001f);
        assertArrayEquals(new float[]{0, 0, 0, 1}, matrix[3], 0.0001f);
    }

    @Test
    public void testGetModelMatrix_LargeRotation() {
        Placement placement = new Placement();
        float radians360 = (float) Math.toRadians(360);
        float radians720 = (float) Math.toRadians(720);
        float radians1080 = (float) Math.toRadians(1080);

        placement.setRotation(radians1080, radians720, radians360);

        Matrix4f modelMatrix = getModelMatrix(placement);
        float[][] matrix = modelMatrix.getMatrix();

        assertArrayEquals(new float[]{1, 0, 0, 0}, matrix[0], 0.0001f);
        assertArrayEquals(new float[]{0, 1, 0, 0}, matrix[1], 0.0001f);
        assertArrayEquals(new float[]{0, 0, 1, 0}, matrix[2], 0.0001f);
        assertArrayEquals(new float[]{0, 0, 0, 1}, matrix[3], 0.0001f);
    }

    @Test
    public void testGetModelMatrix_NegativeTranslation() {
        Placement placement = new Placement();
        placement.setTranslate(-10, -20, -30);

        Matrix4f modelMatrix = getModelMatrix(placement);
        float[][] matrix = modelMatrix.getMatrix();

        assertArrayEquals(new float[]{1, 0, 0, -10}, matrix[0], 0.0001f);
        assertArrayEquals(new float[]{0, 1, 0, -20}, matrix[1], 0.0001f);
        assertArrayEquals(new float[]{0, 0, 1, -30}, matrix[2], 0.0001f);
        assertArrayEquals(new float[]{0, 0, 0, 1}, matrix[3], 0.0001f);
    }

    @Test
    public void testGetModelMatrix_ScaleTranslateOnly() {
        Placement placement = new Placement();
        placement.setScale(2, 3, 4);
        placement.setTranslate(5, 6, 7);

        Matrix4f modelMatrix = getModelMatrix(placement);
        float[][] matrix = modelMatrix.getMatrix();

        assertArrayEquals(new float[]{2, 0, 0, 5}, matrix[0], 0.0001f);
        assertArrayEquals(new float[]{0, 3, 0, 6}, matrix[1], 0.0001f);
        assertArrayEquals(new float[]{0, 0, 4, 7}, matrix[2], 0.0001f);
        assertArrayEquals(new float[]{0, 0, 0, 1}, matrix[3], 0.0001f);
    }

    @Test
    public void testGetModelMatrix_RotationTranslateOnly() {
        Placement placement = new Placement();
        float radians90 = (float) Math.toRadians(90);
        placement.setRotation(0, radians90, 0);
        placement.setTranslate(5, 6, 7);

        Matrix4f modelMatrix = getModelMatrix(placement);
        float[][] matrix = modelMatrix.getMatrix();

        float cos90 = (float) Math.cos(radians90);
        float sin90 = (float) Math.sin(radians90);

        assertArrayEquals(new float[]{cos90, 0, sin90, 5}, matrix[0], 0.0001f);
        assertArrayEquals(new float[]{0, 1, 0, 6}, matrix[1], 0.0001f);
        assertArrayEquals(new float[]{-sin90, 0, cos90, 7}, matrix[2], 0.0001f);
        assertArrayEquals(new float[]{0, 0, 0, 1}, matrix[3], 0.0001f);
    }

    @Test
    public void testGetModelMatrix_ScaleRotationOnly() {
        Placement placement = new Placement();
        float radians90 = (float) Math.toRadians(90);
        placement.setScale(2, 3, 4);
        placement.setRotation(0, radians90, 0);

        Matrix4f modelMatrix = getModelMatrix(placement);
        float[][] matrix = modelMatrix.getMatrix();

        float cos90 = (float) Math.cos(radians90);
        float sin90 = (float) Math.sin(radians90);

        assertArrayEquals(new float[]{cos90 * 2, 0, sin90 * 4, 0}, matrix[0], 0.0001f);
        assertArrayEquals(new float[]{0, 3, 0, 0}, matrix[1], 0.0001f);
        assertArrayEquals(new float[]{-sin90 * 2, 0, cos90 * 4, 0}, matrix[2], 0.0001f);
        assertArrayEquals(new float[]{0, 0, 0, 1}, matrix[3], 0.0001f);
    }

    @Test
    public void testGetModelMatrix_CompositeOrder() {
        float radians30 = (float) Math.toRadians(30);
        float radians45 = (float) Math.toRadians(45);
        float radians60 = (float) Math.toRadians(60);

        Placement placement = new Placement(2, 3, 4, radians60, radians45, radians30, 10, 20, 30);

        Matrix4f modelMatrix = getModelMatrix(placement);

        Vector3f testPoint = new Vector3f(1, 2, 3);

        Vector3f scaled = new Vector3f(1 * 2, 2 * 3, 3 * 4);

        float cos30 = (float) Math.cos(radians30);
        float sin30 = (float) Math.sin(radians30);
        float cos45 = (float) Math.cos(radians45);
        float sin45 = (float) Math.sin(radians45);
        float cos60 = (float) Math.cos(radians60);
        float sin60 = (float) Math.sin(radians60);

        float rx = cos60 * cos45 * scaled.getX() +
                (cos60 * sin45 * sin30 - sin60 * cos30) * scaled.getY() +
                (cos60 * sin45 * cos30 + sin60 * sin30) * scaled.getZ();

        float ry = sin60 * cos45 * scaled.getX() +
                (sin60 * sin45 * sin30 + cos60 * cos30) * scaled.getY() +
                (sin60 * sin45 * cos30 - cos60 * sin30) * scaled.getZ();

        float rz = -sin45 * scaled.getX() +
                cos45 * sin30 * scaled.getY() +
                cos45 * cos30 * scaled.getZ();

        Vector3f rotated = new Vector3f(rx, ry, rz);

        Vector3f translated = new Vector3f(rotated.getX() + 10, rotated.getY() + 20, rotated.getZ() + 30);

        float[] testVector = new float[]{testPoint.getX(), testPoint.getY(), testPoint.getZ(), 1};
        float[] result = modelMatrix.getMatrix()[0].length == 4 ?
                multiplyMatrixVector(modelMatrix.getMatrix(), testVector) :
                new float[]{0, 0, 0, 0};

        assertEquals(translated.getX(), result[0], 0.0001f);
        assertEquals(translated.getY(), result[1], 0.0001f);
        assertEquals(translated.getZ(), result[2], 0.0001f);
    }

    @Test
    public void testGetModelMatrix_AfterModification() {
        Placement placement = new Placement();

        placement.setScale(2, 3, 4);
        Matrix4f afterScale = getModelMatrix(placement);

        float radians90 = (float) Math.toRadians(90);
        placement.setRotation(radians90, 0, 0);
        Matrix4f afterRotation = getModelMatrix(placement);

        placement.setTranslate(10, 20, 30);
        Matrix4f afterAll = getModelMatrix(placement);

        assertNotEquals(Arrays.deepToString(afterScale.getMatrix()),
                Arrays.deepToString(afterRotation.getMatrix()));
        assertNotEquals(Arrays.deepToString(afterRotation.getMatrix()),
                Arrays.deepToString(afterAll.getMatrix()));
        assertNotEquals(Arrays.deepToString(afterScale.getMatrix()),
                Arrays.deepToString(afterAll.getMatrix()));
    }

    private float[] multiplyMatrixVector(float[][] matrix, float[] vector) {
        float[] result = new float[4];
        for (int i = 0; i < 4; i++) {
            float sum = 0;
            for (int j = 0; j < 4; j++) {
                sum += matrix[i][j] * vector[j];
            }
            result[i] = sum;
        }
        return result;
    }

    public static Matrix4f getModelMatrix(Placement placement) {
        Vector3f r = placement.getR();
        Vector3f s = placement.getS();
        Vector3f t = placement.getT();
        Matrix4f S = new Matrix4f(new float[][]{
                {s.getX(), 0,  0,  0},
                {0,  s.getY(), 0,  0},
                {0,  0,  s.getZ(), 0},
                {0,  0,  0,  1}
        });

        Quaternion q = Quaternion.fromEuler(r.getX(), r.getY(), r.getZ());
        Matrix4f rotateMatrix = q.toRotationMatrix();

        Matrix4f T = new Matrix4f(new float[][]{
                {1, 0, 0, t.getX()},
                {0, 1, 0, t.getY()},
                {0, 0, 1, t.getZ()},
                {0, 0, 0, 1}
        });

        return T.mul(rotateMatrix.mul(S));
    }
}
