package com.galad.smoothanimations.anim;

import com.galad.smoothanimations.SmoothAnimations;
import com.galad.smoothanimations.smanim.SmanimParser;
import com.galad.smoothanimations.smanim.SmanimScript;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public final class AnimationRegistry
        extends SimplePreparableReloadListener<Map<String, SmanimScript>> {

    public static final AnimationRegistry INSTANCE = new AnimationRegistry();

    private volatile Map<String, SmanimScript> cache = Map.of();

    private AnimationRegistry() {
    }

    @Override
    protected Map<String, SmanimScript> prepare(ResourceManager manager, ProfilerFiller profiler) {
        Map<String, SmanimScript> loaded = new HashMap<>();

        var resources = manager.listResources("animations",
                id -> id.getPath().endsWith(".smanim"));

        for (var entry : resources.entrySet()) {
            ResourceLocation resourceId = entry.getKey();
            String path = resourceId.toString();
            try (InputStream input = entry.getValue().open()) {
                String source = new String(input.readAllBytes(), StandardCharsets.UTF_8);
                SmanimScript script = SmanimParser.parse(source, path);
                if (script == null) continue;

                String shortId = script.name();
                String qualifiedId = resourceId.getNamespace() + ":" + shortId;
                loaded.put(qualifiedId, script);

                if (!loaded.containsKey(shortId)
                        || resourceId.getNamespace().equals(SmoothAnimations.MOD_ID)) {
                    loaded.put(shortId, script);
                }

                SmoothAnimations.LOGGER.debug(
                        "[SmoothAnimations] Parsed animation '{}' as '{}' from {}",
                        script.name(), qualifiedId, path);
            } catch (Exception exception) {
                SmoothAnimations.LOGGER.error(
                        "[SmoothAnimations] Failed to load '{}': {}",
                        path, exception.getMessage());
            }
        }
        return Collections.unmodifiableMap(loaded);
    }

    @Override
    protected void apply(Map<String, SmanimScript> data,
                         ResourceManager manager,
                         ProfilerFiller profiler) {
        cache = data;
        SmoothAnimations.LOGGER.info(
                "[SmoothAnimations] Loaded {} animation IDs from resource packs and mod resources.",
                data.size());
    }

    public Optional<SmanimScript> get(String name) {
        return Optional.ofNullable(cache.get(name));
    }

    public int count() {
        return cache.size();
    }

    public Set<String> ids() {
        return cache.keySet();
    }
}
