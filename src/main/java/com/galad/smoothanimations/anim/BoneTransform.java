package com.galad.smoothanimations.anim;

public final class BoneTransform {

    public float posX, posY, posZ;

    public float rotX, rotY, rotZ;

    public float scaleX = 1f, scaleY = 1f, scaleZ = 1f;

    public BoneTransform() {}

    public BoneTransform(
        float posX, float posY, float posZ,
        float rotX, float rotY, float rotZ,
        float scaleX, float scaleY, float scaleZ
    ) {
        this.posX   = posX;   this.posY   = posY;   this.posZ   = posZ;
        this.rotX   = rotX;   this.rotY   = rotY;   this.rotZ   = rotZ;
        this.scaleX = scaleX; this.scaleY = scaleY; this.scaleZ = scaleZ;
    }
}
