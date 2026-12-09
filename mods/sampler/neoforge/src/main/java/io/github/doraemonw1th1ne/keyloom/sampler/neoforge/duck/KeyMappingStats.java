package io.github.doraemonw1th1ne.keyloom.sampler.neoforge.duck;

import io.github.doraemonw1th1ne.keyloom.core.model.KeySliceMetrics;

/**
 * Duck interface injected into vanilla KeyMapping for zero-allocation primitive counting.
 */
public interface KeyMappingStats {
    void keyloom$onConsumeClickTrue(long activeTick, boolean inGui, String handModId);

    void keyloom$onSetDown(boolean newDown, long activeTick, boolean inGui, String handModId);

    void keyloom$onActiveHoldTick(long activeTick);

    void keyloom$onMatchesTrue(long activeTick, boolean inGui, String handModId);

    /**
     * Atomically extracts non-zero metrics for the closing slice and resets per-slice counters.
     * Returns null if this KeyMapping had zero activity in the current slice.
     */
    KeySliceMetrics keyloom$drainSliceMetrics();

    void keyloom$resetAllStats();

    int keyloom$getSessionTotalTriggers();
}
