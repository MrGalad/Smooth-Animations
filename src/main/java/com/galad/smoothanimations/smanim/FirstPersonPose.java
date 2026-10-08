package com.galad.smoothanimations.smanim;

public record FirstPersonPose(float posX, float posY, float posZ,
                              float rotX, float rotY, float rotZ) {
    public static final FirstPersonPose ZERO = new FirstPersonPose(0f, 0f, 0f, 0f, 0f, 0f);

    public FirstPersonPose add(FirstPersonPose other) {
        return new FirstPersonPose(
                posX + other.posX,
                posY + other.posY,
                posZ + other.posZ,
                rotX + other.rotX,
                rotY + other.rotY,
                rotZ + other.rotZ
        );
    }
}
