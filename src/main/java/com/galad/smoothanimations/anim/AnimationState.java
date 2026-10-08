package com.galad.smoothanimations.anim;

public final class AnimationState {

    public final String  animationId;
    public final boolean blockVanilla;
    private final long  startNanos;
    private final float blendInDurationSec;
    private long  blendOutStartNanos    = Long.MAX_VALUE;
    private float blendOutDurationSec   = 0f;
    private float weightAtBlendOutStart = 0f;

    private boolean blendingOut = false;
    public  boolean finished    = false;
    private final long playbackStartNanos;
    private volatile int  currentPhaseIndex = 0;
    private volatile long phaseStartNanos;   // resets on every phase advance

    public AnimationState(String animationId, boolean blockVanilla, int blendInMs) {
        this.animationId        = animationId;
        this.blockVanilla       = blockVanilla;
        this.startNanos         = System.nanoTime();
        this.playbackStartNanos = this.startNanos;
        this.phaseStartNanos    = this.startNanos;
        this.blendInDurationSec = blendInMs > 0 ? blendInMs / 1000f : 0f;
    }

    public float currentWeight() {
        if (finished) return 0f;

        long nowNanos = System.nanoTime();

        if (blendingOut) {
            if (blendOutDurationSec <= 0f) {
                finished = true;
                return 0f;
            }
            float elapsed = (nowNanos - blendOutStartNanos) / 1_000_000_000f;
            float t       = elapsed / blendOutDurationSec;
            float v       = weightAtBlendOutStart * (1f - Math.min(t, 1f));
            if (v <= 0f) {
                finished = true;
                return 0f;
            }
            return v;
        } else {
            if (blendInDurationSec <= 0f) return 1f;
            float elapsed = (nowNanos - startNanos) / 1_000_000_000f;
            return Math.min(1f, elapsed / blendInDurationSec);
        }
    }

    public float getPlaybackTime(float duration, boolean loop) {
        if (duration <= 0f) return 0f;
        float elapsed = (System.nanoTime() - playbackStartNanos) / 1_000_000_000f;
        return loop ? elapsed % duration : Math.min(elapsed, duration);
    }

    public boolean isReturnComplete(float duration) {
        if (duration <= 0f) return true;
        float elapsed = (System.nanoTime() - playbackStartNanos) / 1_000_000_000f;
        return elapsed >= duration;
    }

    public float getPhasePlaybackTime(float duration, boolean loop) {
        if (duration <= 0f) return 0f; // hold phase
        float elapsed = (System.nanoTime() - phaseStartNanos) / 1_000_000_000f;
        return loop ? elapsed % duration : Math.min(elapsed, duration);
    }

    public boolean isPhaseComplete(float duration) {
        if (duration <= 0f) return false;
        float elapsed = (System.nanoTime() - phaseStartNanos) / 1_000_000_000f;
        return elapsed >= duration;
    }

    public int getCurrentPhaseIndex() { return currentPhaseIndex; }

    public void advancePhase(int totalPhases) {
        if (finished) return;
        if (currentPhaseIndex < totalPhases - 1) {
            currentPhaseIndex++;
            phaseStartNanos = System.nanoTime();
        } else {
            // Reaching the last phase is a true terminal state. Do not start a hidden ping-pong cycle or an implicit fade-out.
            finished = true;
        }
    }

    public void setPhase(int index, int totalPhases) {
        if (finished) return;
        currentPhaseIndex = Math.max(0, Math.min(index, totalPhases - 1));
        phaseStartNanos   = System.nanoTime();
    }

    public void triggerBlendOut(int blendOutMs) {
        if (finished) return;
        weightAtBlendOutStart = currentWeight();
        blendOutDurationSec   = blendOutMs > 0 ? blendOutMs / 1000f : 0f;
        blendOutStartNanos    = System.nanoTime();
        blendingOut           = true;
    }

    public boolean isBlendingOut() { return blendingOut; }
}
