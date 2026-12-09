package io.github.doraemonw1th1ne.keyloom.core.sampler;

import java.util.Arrays;

/**
 * Zero-allocation 10-second sliding-window trigger burst tracker using 1-second circular buckets.
 */
public final class BurstWindowTracker {
    private static final int WINDOW_SECONDS = 10;
    private static final int TICKS_PER_SECOND = 20;

    private final int[] buckets = new int[WINDOW_SECONDS];
    private long lastBucketSec = -1L;
    private int currentSum = 0;
    private int maxBurst10s = 0;

    /**
     * Records a single logical trigger at the supplied active gameplay tick.
     */
    public void recordEvent(long activeTick) {
        long clampedTick = Math.max(0L, activeTick);
        long sec = clampedTick / TICKS_PER_SECOND;
        if (lastBucketSec < 0L) {
            lastBucketSec = sec;
        } else if (sec > lastBucketSec) {
            long delta = sec - lastBucketSec;
            if (delta >= WINDOW_SECONDS) {
                Arrays.fill(buckets, 0);
                currentSum = 0;
            } else {
                for (long s = lastBucketSec + 1L; s <= sec; s++) {
                    int idx = (int) (s % WINDOW_SECONDS);
                    currentSum -= buckets[idx];
                    buckets[idx] = 0;
                }
            }
            lastBucketSec = sec;
        }
        int idx = (int) (sec % WINDOW_SECONDS);
        buckets[idx]++;
        currentSum++;
        if (currentSum > maxBurst10s) {
            maxBurst10s = currentSum;
        }
    }

    public int getMaxBurst10s() {
        return maxBurst10s;
    }

    /**
     * Resets burst counters in place without allocating memory.
     */
    public void reset() {
        Arrays.fill(buckets, 0);
        lastBucketSec = -1L;
        currentSum = 0;
        maxBurst10s = 0;
    }
}
