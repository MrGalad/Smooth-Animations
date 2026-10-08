package com.galad.smoothanimations.anim;

import java.util.List;

public final class KeyframeInterpolator {

    private KeyframeInterpolator() {}

    public static BoneTransform interpolate(List<AnimationKeyframe> keyframes, float time) {
        if (keyframes.isEmpty()) return new BoneTransform();
        if (keyframes.size() == 1) return singleKeyframe(keyframes.get(0));

        int i1 = findSegmentIndex(keyframes, time);

        int i0 = Math.max(0, i1 - 1);
        int i2 = Math.min(keyframes.size() - 1, i1 + 1);
        int i3 = Math.min(keyframes.size() - 1, i1 + 2);

        AnimationKeyframe k0 = keyframes.get(i0);
        AnimationKeyframe k1 = keyframes.get(i1);
        AnimationKeyframe k2 = keyframes.get(i2);
        AnimationKeyframe k3 = keyframes.get(i3);

        // Normalise t to [0,1] within the [k1, k2] segment
        float segLen = k2.time() - k1.time();
        float t = (segLen <= 0f) ? 0f : (time - k1.time()) / segLen;
        t = Math.clamp(t, 0f, 1f);

        return new BoneTransform(
            cr(k0.position()[0], k1.position()[0], k2.position()[0], k3.position()[0], t),
            cr(k0.position()[1], k1.position()[1], k2.position()[1], k3.position()[1], t),
            cr(k0.position()[2], k1.position()[2], k2.position()[2], k3.position()[2], t),
            cr(k0.rotation()[0], k1.rotation()[0], k2.rotation()[0], k3.rotation()[0], t),
            cr(k0.rotation()[1], k1.rotation()[1], k2.rotation()[1], k3.rotation()[1], t),
            cr(k0.rotation()[2], k1.rotation()[2], k2.rotation()[2], k3.rotation()[2], t),
            cr(k0.scale()[0], k1.scale()[0], k2.scale()[0], k3.scale()[0], t),
            cr(k0.scale()[1], k1.scale()[1], k2.scale()[1], k3.scale()[1], t),
            cr(k0.scale()[2], k1.scale()[2], k2.scale()[2], k3.scale()[2], t)
        );
    }

    private static int findSegmentIndex(List<AnimationKeyframe> kfs, float time) {
        int result = 0;
        for (int i = 0; i < kfs.size(); i++) {
            if (kfs.get(i).time() <= time) result = i;
            else break;
        }
        return result;
    }

    private static BoneTransform singleKeyframe(AnimationKeyframe kf) {
        return new BoneTransform(
            kf.position()[0], kf.position()[1], kf.position()[2],
            kf.rotation()[0], kf.rotation()[1], kf.rotation()[2],
            kf.scale()[0],    kf.scale()[1],    kf.scale()[2]
        );
    }

    public static float cr(float p0, float p1, float p2, float p3, float t) {
        float t2 = t * t;
        float t3 = t2 * t;
        return 0.5f * (
              (2f * p1)
            + (-p0 + p2)                    * t
            + (2f * p0 - 5f * p1 + 4f * p2 - p3) * t2
            + (-p0 + 3f * p1 - 3f * p2 + p3)     * t3
        );
    }
}
