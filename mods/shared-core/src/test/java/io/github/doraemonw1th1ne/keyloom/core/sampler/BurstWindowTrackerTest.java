package io.github.doraemonw1th1ne.keyloom.core.sampler;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class BurstWindowTrackerTest {
    @Test
    void tracksSliding10SecondPeakAcrossBucketsAndIdleGaps() {
        BurstWindowTracker tracker = new BurstWindowTracker();

        // 3 triggers in second 0 (tick 5..15) + 4 triggers in second 5 (tick 100..110) = 7 in [0s..5s]
        tracker.recordEvent(5);
        tracker.recordEvent(10);
        tracker.recordEvent(15);
        tracker.recordEvent(100);
        tracker.recordEvent(102);
        tracker.recordEvent(105);
        tracker.recordEvent(110);
        assertEquals(7, tracker.getMaxBurst10s());

        // Second 12 (tick 240) evicts second 0..2 from the 10-second window (4 remain from sec 5 + 2 in sec 12 = 6)
        tracker.recordEvent(240);
        tracker.recordEvent(241);
        assertEquals(7, tracker.getMaxBurst10s());

        // Jump ahead 30 seconds and fire 9 rapid triggers in second 45 -> new peak 9
        for (int i = 0; i < 9; i++) {
            tracker.recordEvent(900 + i);
        }
        assertEquals(9, tracker.getMaxBurst10s());

        tracker.reset();
        assertEquals(0, tracker.getMaxBurst10s());
        tracker.recordEvent(1000);
        assertEquals(1, tracker.getMaxBurst10s());
    }
}
