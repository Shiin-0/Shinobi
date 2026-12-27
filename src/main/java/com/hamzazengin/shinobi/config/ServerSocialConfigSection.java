package com.hamzazengin.shinobi.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Defines and caches the {@code server.squad} and {@code server.duel} configuration sections.
 */
final class ServerSocialConfigSection {

    final ModConfigSpec.IntValue squadMaxSize;
    final ModConfigSpec.IntValue squadInviteTimeoutSeconds;
    final ModConfigSpec.BooleanValue squadDefaultFriendlyFire;
    final ModConfigSpec.DoubleValue squadMissionShareRange;

    final ModConfigSpec.IntValue duelCountdownSeconds;
    final ModConfigSpec.IntValue duelMaxDurationSeconds;
    final ModConfigSpec.DoubleValue duelArenaRadius;
    final ModConfigSpec.IntValue duelOutOfBoundsGraceSeconds;

    ServerSocialConfigSection(ModConfigSpec.Builder builder) {
        builder.push(NarutoConfig.CATEGORY_SQUAD);
        squadMaxSize = builder.comment("Maximum number of players allowed in a squad")
                .defineInRange("squadMaxSize", 4, 2, 8);
        squadInviteTimeoutSeconds = builder.comment("Seconds before a pending squad invite expires")
                .defineInRange("squadInviteTimeoutSeconds", 60, 15, 300);
        squadDefaultFriendlyFire = builder.comment("Whether newly created squads allow friendly fire by default")
                .define("squadDefaultFriendlyFire", false);
        squadMissionShareRange = builder.comment("Max distance in blocks for shared squad mission progress")
                .defineInRange("squadMissionShareRange", 64.0D, 16.0D, 256.0D);
        builder.pop();

        builder.push(NarutoConfig.CATEGORY_DUEL);
        duelCountdownSeconds = builder.comment("Countdown seconds before a 1v1 PvP duel begins")
                .defineInRange("duelCountdownSeconds", 5, 3, 15);
        duelMaxDurationSeconds = builder.comment("Maximum duration in seconds for a PvP duel")
                .defineInRange("duelMaxDurationSeconds", 180, 60, 600);
        duelArenaRadius = builder.comment("Allowed radius in blocks from duel center before out-of-bounds warning")
                .defineInRange("duelArenaRadius", 32.0D, 12.0D, 96.0D);
        duelOutOfBoundsGraceSeconds = builder.comment("Grace seconds to return inside duel arena radius before forfeit")
                .defineInRange("duelOutOfBoundsGraceSeconds", 5, 2, 15);
        builder.pop();
    }

    void loadIntoCache() {
        NarutoConfig.squadMaxSize = squadMaxSize.get();
        NarutoConfig.squadInviteTimeoutSeconds = squadInviteTimeoutSeconds.get();
        NarutoConfig.squadDefaultFriendlyFire = squadDefaultFriendlyFire.get();
        NarutoConfig.squadMissionShareRange = squadMissionShareRange.get();

        NarutoConfig.duelCountdownSeconds = duelCountdownSeconds.get();
        NarutoConfig.duelMaxDurationSeconds = duelMaxDurationSeconds.get();
        NarutoConfig.duelArenaRadius = duelArenaRadius.get();
        NarutoConfig.duelOutOfBoundsGraceSeconds = duelOutOfBoundsGraceSeconds.get();
    }

    static void resetDefaults() {
        NarutoConfig.squadMaxSize = 4;
        NarutoConfig.squadInviteTimeoutSeconds = 60;
        NarutoConfig.squadDefaultFriendlyFire = false;
        NarutoConfig.squadMissionShareRange = 64.0D;

        NarutoConfig.duelCountdownSeconds = 5;
        NarutoConfig.duelMaxDurationSeconds = 180;
        NarutoConfig.duelArenaRadius = 32.0D;
        NarutoConfig.duelOutOfBoundsGraceSeconds = 5;
    }
}
