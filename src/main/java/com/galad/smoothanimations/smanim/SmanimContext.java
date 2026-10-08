package com.galad.smoothanimations.smanim;

public final class SmanimContext {

    public static final int D0 = 0, D1 = 1, D2 = 2, D3 = 3, D4 = 4,
            D5 = 5, D6 = 6, D7 = 7, D8 = 8;

    private final float[] data;

    public SmanimContext(float d0, float d1, float d2, float d3, float d4) {
        this(d0, d1, d2, d3, d4, 0f, 0f, 0f, 0f);
    }

    public SmanimContext(float d0, float d1, float d2, float d3, float d4,
                         float d5, float d6, float d7, float d8) {
        data = new float[]{d0, d1, d2, d3, d4, d5, d6, d7, d8};
    }

    public float get(int slot) {
        return (slot >= 0 && slot < data.length) ? data[slot] : 0f;
    }
}
