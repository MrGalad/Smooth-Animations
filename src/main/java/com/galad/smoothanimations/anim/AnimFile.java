package com.galad.smoothanimations.anim;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public record AnimFile(
        String               name,
        float                duration,
        boolean              loop,
        List<AnimationKeyframe> keyframes,
        float[]              globalRotation  // [x, y, z] in degrees, applied to entire model
) {

    public AnimFile(String name, float duration, boolean loop, List<AnimationKeyframe> keyframes) {
        this(name, duration, loop, keyframes, new float[]{0f, 0f, 0f});
    }

    public List<AnimationKeyframe> keyframesForBone(String bone) {
        return keyframes.stream()
                .filter(kf -> kf.bone().equals(bone))
                .sorted((a, b) -> Float.compare(a.time(), b.time()))
                .toList();
    }

    public Set<String> getBones() {
        Set<String> set = new LinkedHashSet<>();
        keyframes.forEach(kf -> set.add(kf.bone()));
        return set;
    }
}