package com.galad.smoothanimations.smanim;

import com.galad.smoothanimations.anim.AnimationBehavior;
import com.galad.smoothanimations.anim.AnimationLayer;

import java.util.Set;

public record SmanimRuntimeMetadata(AnimationLayer layer, int priority,
                                    AnimationBehavior behavior, Set<String> mask,
                                    float wsStrafe, float adStrafe) {
    public static final SmanimRuntimeMetadata DEFAULT = new SmanimRuntimeMetadata(
            AnimationLayer.FULL_BODY, 0, AnimationBehavior.REPLACE, Set.of(), 1f, 1f);
}
