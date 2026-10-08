package com.galad.smoothanimations.anim;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

public final class AnimationEntry {
    private final String animationId;
    private final AnimationLayer layer;
    private final int priority;
    private final boolean blockVanilla;
    private final AnimationBehavior behavior;
    private final Set<String> mask;
    private final long playbackStartNanos;
    private final float durationSeconds;
    private final boolean loop;
    private final float blendInSeconds;
    private AnimationLifecycle lifecycle;
    private long transitionStartNanos;
    private float transitionStartWeight;
    private float transitionSeconds;
    private float progress;

    public AnimationEntry(String animationId, AnimationLayer layer, int priority, boolean blockVanilla,
                          AnimationBehavior behavior, Set<String> mask, float durationSeconds,
                          boolean loop, int blendInMs) {
        this.animationId = animationId;
        this.layer = layer == null ? AnimationLayer.FULL_BODY : layer;
        this.priority = priority;
        this.blockVanilla = blockVanilla;
        this.behavior = behavior == null ? AnimationBehavior.REPLACE : behavior;
        this.mask = Collections.unmodifiableSet(new LinkedHashSet<>(mask == null ? Set.of() : mask));
        this.playbackStartNanos = System.nanoTime();
        this.durationSeconds = Math.max(0f, durationSeconds);
        this.loop = loop;
        this.blendInSeconds = Math.max(0f, blendInMs / 1000f);
        this.lifecycle = this.blendInSeconds > 0f ? AnimationLifecycle.BLENDING_IN : AnimationLifecycle.PLAYING;
        this.transitionStartNanos = playbackStartNanos;
        this.transitionSeconds = this.blendInSeconds;
    }
    public String animationId() { return animationId; }
    public AnimationLayer layer() { return layer; }
    public int priority() { return priority; }
    public boolean blockVanilla() { return blockVanilla; }
    public AnimationBehavior behavior() { return behavior; }
    public Set<String> mask() { return mask; }
    public AnimationLifecycle lifecycle() { return lifecycle; }
    public float progress() { return progress; }
    public boolean owns(String bone) { return mask.isEmpty() || mask.contains(bone); }

    public float update(long nowNanos) {
        if (lifecycle == AnimationLifecycle.FINISHED || lifecycle == AnimationLifecycle.CANCELLED) return 0f;
        float elapsed = Math.max(0f, (nowNanos - playbackStartNanos) / 1_000_000_000f);
        progress = durationSeconds <= 0f ? 0f : Math.min(1f, elapsed / durationSeconds);
        if (lifecycle == AnimationLifecycle.BLENDING_IN) {
            float t = transitionSeconds <= 0f ? 1f : (nowNanos - transitionStartNanos) / 1_000_000_000f / transitionSeconds;
            if (t >= 1f) lifecycle = AnimationLifecycle.PLAYING;
            return Math.max(0f, Math.min(1f, t));
        }
        if (lifecycle == AnimationLifecycle.BLENDING_OUT) {
            float t = transitionSeconds <= 0f ? 1f : (nowNanos - transitionStartNanos) / 1_000_000_000f / transitionSeconds;
            if (t >= 1f) { lifecycle = AnimationLifecycle.FINISHED; return 0f; }
            return transitionStartWeight * (1f - Math.max(0f, t));
        }
        if (!loop && durationSeconds > 0f && elapsed >= durationSeconds) lifecycle = AnimationLifecycle.HOLDING;
        return 1f;
    }
    public void stop(int blendOutMs, long nowNanos) {
        if (lifecycle == AnimationLifecycle.FINISHED || lifecycle == AnimationLifecycle.CANCELLED) return;
        transitionStartWeight = update(nowNanos); transitionStartNanos = nowNanos;
        transitionSeconds = Math.max(0f, blendOutMs / 1000f);
        lifecycle = transitionSeconds <= 0f ? AnimationLifecycle.FINISHED : AnimationLifecycle.BLENDING_OUT;
    }
    public void cancel() { lifecycle = AnimationLifecycle.CANCELLED; }
}
