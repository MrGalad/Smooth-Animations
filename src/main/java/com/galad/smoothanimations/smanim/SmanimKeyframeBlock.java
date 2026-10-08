package com.galad.smoothanimations.smanim;

import java.util.Map;

public record SmanimKeyframeBlock(float time, Map<String, Map<String, Float>> boneChannels) {}
