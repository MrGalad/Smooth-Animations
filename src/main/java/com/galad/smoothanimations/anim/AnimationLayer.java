package com.galad.smoothanimations.anim;

public enum AnimationLayer {
    LOCOMOTION(10), FULL_BODY(20), UPPER_BODY(30), HEAD(40), ITEM(50), FIRST_PERSON(60), EQUIPMENT(70);
    private final int priority;
    AnimationLayer(int priority) { this.priority = priority; }
    public int priority() { return priority; }
}
