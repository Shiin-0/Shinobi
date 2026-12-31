package com.hamzazengin.shinobi;

import com.hamzazengin.shinobi.config.ShinobiConfig;
import com.hamzazengin.shinobi.network.NotificationCategory;
import com.hamzazengin.shinobi.network.NotificationThrottle;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;

/**
 * Unit tests for per-player, per-key 3-second notification throttling,
 * client verbosity filtering, and cache lifecycle cleanup.
 */
public class NotificationThrottleTest {

    private static final UUID PLAYER_A = UUID.fromString("00000000-0000-0000-0000-0000000000a1");
    private static final UUID PLAYER_B = UUID.fromString("00000000-0000-0000-0000-0000000000b2");

    @BeforeEach
    @AfterEach
    void resetState() {
        NotificationThrottle.clearAll();
    }

    @Test
    void testSameKeySuppressedWithinThreeSecondsAndAllowedAtBoundary() {
        long t0 = 10_000L;
        Assertions.assertTrue(NotificationThrottle.shouldAllow(
                PLAYER_A, "jutsu.fail.notenoughchakra", NotificationCategory.ROUTINE_ACTION_BAR, t0));
        Assertions.assertFalse(NotificationThrottle.shouldAllow(
                PLAYER_A, "jutsu.fail.notenoughchakra", NotificationCategory.ROUTINE_ACTION_BAR, t0 + 1L));
        Assertions.assertFalse(NotificationThrottle.shouldAllow(
                PLAYER_A, "jutsu.fail.notenoughchakra", NotificationCategory.ROUTINE_ACTION_BAR, t0 + 2999L));
        Assertions.assertTrue(NotificationThrottle.shouldAllow(
                PLAYER_A, "jutsu.fail.notenoughchakra", NotificationCategory.ROUTINE_ACTION_BAR, t0 + 3000L));
    }

    @Test
    void testDifferentKeysDoNotBlockEachOther() {
        long t0 = 20_000L;
        Assertions.assertTrue(NotificationThrottle.shouldAllow(
                PLAYER_A, "insufficient_chakra", NotificationCategory.ROUTINE_ACTION_BAR, t0));
        Assertions.assertFalse(NotificationThrottle.shouldAllow(
                PLAYER_A, "insufficient_chakra", NotificationCategory.ROUTINE_ACTION_BAR, t0 + 500L));

        Assertions.assertTrue(NotificationThrottle.shouldAllow(
                PLAYER_A, "ability_locked", NotificationCategory.ROUTINE_ACTION_BAR, t0 + 500L));
        Assertions.assertTrue(NotificationThrottle.shouldAllow(
                PLAYER_A, "out_of_range", NotificationCategory.AMBIENT_HINT, t0 + 600L));
    }

    @Test
    void testDifferentPlayersTrackedIndependently() {
        long t0 = 30_000L;
        Assertions.assertTrue(NotificationThrottle.shouldAllow(
                PLAYER_A, "jutsu.fail.rank", NotificationCategory.ROUTINE_ACTION_BAR, t0));
        Assertions.assertFalse(NotificationThrottle.shouldAllow(
                PLAYER_A, "jutsu.fail.rank", NotificationCategory.ROUTINE_ACTION_BAR, t0 + 100L));
        Assertions.assertTrue(NotificationThrottle.shouldAllow(
                PLAYER_B, "jutsu.fail.rank", NotificationCategory.ROUTINE_ACTION_BAR, t0 + 100L));
    }

    @Test
    void testCriticalBypassesThrottleAndMinimalVerbosity() {
        long t0 = 40_000L;
        Assertions.assertTrue(NotificationThrottle.shouldAllow(
                PLAYER_A, "rank.up", NotificationCategory.CRITICAL, t0));
        Assertions.assertTrue(NotificationThrottle.shouldAllow(
                PLAYER_A, "rank.up", NotificationCategory.CRITICAL, t0 + 50L));
        Assertions.assertEquals(0, NotificationThrottle.getTrackedPlayerCount(),
                "CRITICAL notifications should not allocate throttle state");

        Assertions.assertTrue(NotificationThrottle.shouldDisplayOnClient(
                NotificationCategory.CRITICAL, ShinobiConfig.MessageVerbosity.NORMAL));
        Assertions.assertTrue(NotificationThrottle.shouldDisplayOnClient(
                NotificationCategory.CRITICAL, ShinobiConfig.MessageVerbosity.MINIMAL));
    }

    @Test
    void testClientVerbosityFiltering() {
        Assertions.assertTrue(NotificationThrottle.shouldDisplayOnClient(
                NotificationCategory.ROUTINE_ACTION_BAR, ShinobiConfig.MessageVerbosity.NORMAL));
        Assertions.assertTrue(NotificationThrottle.shouldDisplayOnClient(
                NotificationCategory.AMBIENT_HINT, ShinobiConfig.MessageVerbosity.NORMAL));

        Assertions.assertFalse(NotificationThrottle.shouldDisplayOnClient(
                NotificationCategory.ROUTINE_ACTION_BAR, ShinobiConfig.MessageVerbosity.MINIMAL));
        Assertions.assertFalse(NotificationThrottle.shouldDisplayOnClient(
                NotificationCategory.AMBIENT_HINT, ShinobiConfig.MessageVerbosity.MINIMAL));

        Assertions.assertTrue(NotificationThrottle.shouldDisplayOnClient(
                NotificationCategory.ROUTINE_ACTION_BAR, null));
    }

    @Test
    void testClearPlayerAndClearAllLifecycle() {
        long t0 = 50_000L;
        NotificationThrottle.shouldAllow(PLAYER_A, "k1", NotificationCategory.ROUTINE_ACTION_BAR, t0);
        NotificationThrottle.shouldAllow(PLAYER_B, "k1", NotificationCategory.ROUTINE_ACTION_BAR, t0);
        Assertions.assertEquals(2, NotificationThrottle.getTrackedPlayerCount());

        NotificationThrottle.clearPlayer(PLAYER_A);
        Assertions.assertEquals(1, NotificationThrottle.getTrackedPlayerCount());
        Assertions.assertTrue(NotificationThrottle.shouldAllow(
                PLAYER_A, "k1", NotificationCategory.ROUTINE_ACTION_BAR, t0 + 100L),
                "Cleared player should immediately be allowed again");

        NotificationThrottle.clearAll();
        Assertions.assertEquals(0, NotificationThrottle.getTrackedPlayerCount());
    }

    @Test
    void testCategoryFromOrdinalClampsSafely() {
        Assertions.assertEquals(NotificationCategory.CRITICAL, NotificationCategory.fromOrdinal(0));
        Assertions.assertEquals(NotificationCategory.ROUTINE_ACTION_BAR, NotificationCategory.fromOrdinal(1));
        Assertions.assertEquals(NotificationCategory.AMBIENT_HINT, NotificationCategory.fromOrdinal(2));
        Assertions.assertEquals(NotificationCategory.ROUTINE_ACTION_BAR, NotificationCategory.fromOrdinal(-1));
        Assertions.assertEquals(NotificationCategory.ROUTINE_ACTION_BAR, NotificationCategory.fromOrdinal(99));
    }
}
