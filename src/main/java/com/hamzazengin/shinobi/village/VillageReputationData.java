package com.hamzazengin.shinobi.village;

import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.common.util.ValueIOSerializable;

import javax.annotation.Nullable;
import java.util.Arrays;

/**
 * Persistent per-player attachment storing standing with all five Shinobi villages
 * and the source village of the player's currently active mission.
 * Kept separate from {@code NinjaData} so the 33-bit sync mask and {@code dataVersion = 1} schema stay untouched.
 */
public class VillageReputationData implements ValueIOSerializable {

    private static final String TAG_SCORES_PREFIX = "Score_";
    private static final String TAG_MISSION_SOURCE_VILLAGE = "ActiveMissionSourceVillage";

    private final int[] scores = new int[ShinobiVillage.COUNT];
    @Nullable
    private String activeMissionSourceVillageId = null;

    public record MutationResult(ShinobiVillage village, int previousScore, int newScore,
                                 VillageReputationTier previousTier, VillageReputationTier newTier) {
        public int actualDelta() {
            return this.newScore - this.previousScore;
        }

        public boolean changed() {
            return this.newScore != this.previousScore;
        }

        public boolean tierChanged() {
            return this.newTier != this.previousTier;
        }

        public boolean tierIncreased() {
            return this.newTier.ordinal() > this.previousTier.ordinal();
        }
    }

    public int getScore(@Nullable ShinobiVillage village) {
        if (village == null) {
            return 0;
        }
        return this.scores[village.ordinal()];
    }

    public VillageReputationTier getTier(@Nullable ShinobiVillage village) {
        return VillageReputationTier.fromScore(getScore(village));
    }

    public MutationResult setScore(ShinobiVillage village, int score) {
        int prevScore = this.scores[village.ordinal()];
        int nextScore = VillageReputationTier.clampScore(score);
        this.scores[village.ordinal()] = nextScore;
        return new MutationResult(
                village,
                prevScore,
                nextScore,
                VillageReputationTier.fromScore(prevScore),
                VillageReputationTier.fromScore(nextScore)
        );
    }

    public MutationResult addScore(ShinobiVillage village, int delta) {
        int prevScore = this.scores[village.ordinal()];
        int nextScore = VillageReputationTier.clampScore((int) Math.max(
                VillageReputationTier.MIN_SCORE,
                Math.min(VillageReputationTier.MAX_SCORE, (long) prevScore + (long) delta)
        ));
        this.scores[village.ordinal()] = nextScore;
        return new MutationResult(
                village,
                prevScore,
                nextScore,
                VillageReputationTier.fromScore(prevScore),
                VillageReputationTier.fromScore(nextScore)
        );
    }

    public int[] getAllScores() {
        return Arrays.copyOf(this.scores, this.scores.length);
    }

    public void setAllScores(@Nullable int[] incoming) {
        if (incoming == null) {
            Arrays.fill(this.scores, 0);
            return;
        }
        for (int i = 0; i < this.scores.length; i++) {
            this.scores[i] = i < incoming.length ? VillageReputationTier.clampScore(incoming[i]) : 0;
        }
    }

    @Nullable
    public ShinobiVillage getActiveMissionSourceVillage() {
        return ShinobiVillage.byId(this.activeMissionSourceVillageId);
    }

    @Nullable
    public String getActiveMissionSourceVillageId() {
        return this.activeMissionSourceVillageId;
    }

    public void setActiveMissionSourceVillage(@Nullable ShinobiVillage village) {
        this.activeMissionSourceVillageId = village != null ? village.getId() : null;
    }

    public void copyFrom(@Nullable VillageReputationData other) {
        if (other == null) {
            return;
        }
        System.arraycopy(other.scores, 0, this.scores, 0, this.scores.length);
        this.activeMissionSourceVillageId = other.activeMissionSourceVillageId;
    }

    @Override
    public void serialize(ValueOutput output) {
        for (ShinobiVillage village : ShinobiVillage.values()) {
            output.putInt(TAG_SCORES_PREFIX + village.getId(), this.scores[village.ordinal()]);
        }
        if (this.activeMissionSourceVillageId != null && !this.activeMissionSourceVillageId.isBlank()) {
            output.putString(TAG_MISSION_SOURCE_VILLAGE, this.activeMissionSourceVillageId);
        } else {
            output.putString(TAG_MISSION_SOURCE_VILLAGE, "");
        }
    }

    @Override
    public void deserialize(ValueInput input) {
        for (ShinobiVillage village : ShinobiVillage.values()) {
            int score = input.getIntOr(TAG_SCORES_PREFIX + village.getId(), 0);
            this.scores[village.ordinal()] = VillageReputationTier.clampScore(score);
        }
        String rawSource = input.getStringOr(TAG_MISSION_SOURCE_VILLAGE, "");
        ShinobiVillage parsed = ShinobiVillage.byId(rawSource);
        this.activeMissionSourceVillageId = parsed != null ? parsed.getId() : null;
    }
}
