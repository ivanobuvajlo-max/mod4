package me.armorhud;

import java.util.Arrays;

/** Накопитель вершин без лишних объектов: массив переиспользуется каждый кадр. */
final class DecorMesh {
    static final int STRIDE = 9; // x, y, z, u, v, цвет, нормаль nx, ny, nz (в локальных координатах фигуры)
    float[] data = new float[STRIDE * 2048];
    int size;

    void clear() {
        size = 0;
    }

    void vertex(float x, float y, float z, float u, float v, int argb) {
        vertex(x, y, z, u, v, argb, 0f, 1f, 0f);
    }

    void vertex(float x, float y, float z, float u, float v, int argb, float nx, float ny, float nz) {
        if (size + STRIDE > data.length) {
            data = Arrays.copyOf(data, data.length * 2);
        }
        data[size++] = x;
        data[size++] = y;
        data[size++] = z;
        data[size++] = u;
        data[size++] = v;
        data[size++] = Float.intBitsToFloat(argb);
        data[size++] = nx;
        data[size++] = ny;
        data[size++] = nz;
    }
}
