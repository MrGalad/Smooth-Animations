package com.galad.smoothanimations.smanim;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class SmanimRuntimeMetadataRegistry {
    private static final Map<String, SmanimRuntimeMetadata> DATA = new ConcurrentHashMap<>();

    private SmanimRuntimeMetadataRegistry() {}

    public static void put(String animationId, SmanimRuntimeMetadata metadata) {
        if (animationId != null && metadata != null) DATA.put(animationId, metadata);
    }

    public static SmanimRuntimeMetadata get(String animationId) {
        return DATA.getOrDefault(animationId, SmanimRuntimeMetadata.DEFAULT);
    }

    public static void clear() {
        DATA.clear();
    }
}
