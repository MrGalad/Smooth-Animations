package com.galad.smoothanimations.smanim;

import java.util.List;

public record SmanimPhase(
        String name,
        float duration,
        boolean loop,
        List<SmanimKeyframeBlock> keyframes
) {}
