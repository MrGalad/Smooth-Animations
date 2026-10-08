package com.galad.smoothanimations.anim;

public record AnimationKeyframe(
    float    time,
    String   bone,
    float[]  position,
    float[]  rotation,
    float[]  scale
) {
    public static final float[] ZERO_POS   = {0f, 0f, 0f};
    public static final float[] ZERO_ROT   = {0f, 0f, 0f};
    public static final float[] ONE_SCALE  = {1f, 1f, 1f};
}
