package com.hamzazengin.shinobi.capabilities;

import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.abilities.ShinobiAbilities;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public enum NinjaRank {
    ACADEMY_STUDENT(0, "Academy Student", "Akademi \u00d6\u011frencisi", 0.0f, 0.0f),
    GENIN(1, "Genin", "Genin", 25.0f, 20.0f),
    CHUNIN(2, "Chunin", "Ch\u016bnin", 60.0f, 45.0f),
    JONIN(3, "Jonin", "J\u014dnin", 110.0f, 80.0f),
    ANBU(4, "Anbu", "Anbu", 160.0f, 110.0f),
    KAGE(5, "Kage", "Kage", 250.0f, 160.0f);

    private final int level;
    private final String englishName;
    private final String turkishName;
    private final float chakraBonus;
    private final float staminaBonus;

    NinjaRank(int level, String englishName, String turkishName, float chakraBonus, float staminaBonus) {
        this.level = level;
        this.englishName = englishName;
        this.turkishName = turkishName;
        this.chakraBonus = chakraBonus;
        this.staminaBonus = staminaBonus;
    }

    public int getLevel() {
        return level;
    }

    public boolean isAtLeast(NinjaRank requiredRank) {
        return requiredRank == null || this.level >= requiredRank.level;
    }

    public String getEnglishName() {
        return englishName;
    }

    public String getTurkishName() {
        return turkishName;
    }

    public String getDisplayName() {
        return englishName;
    }

    public float getChakraBonus() {
        return chakraBonus;
    }

    public float getStaminaBonus() {
        return staminaBonus;
    }

    /**
     * Proportional walking/running speed bonus (0.00 = +0%, 0.15 = +15%).
     */
    public float getMovementSpeedBonus() {
        return switch (this) {
            case ACADEMY_STUDENT -> 0.00F;
            case GENIN -> 0.03F;
            case CHUNIN -> 0.06F;
            case JONIN -> 0.09F;
            case ANBU -> 0.12F;
            case KAGE -> 0.15F;
        };
    }

    /**
     * Additive jump strength bonus added to vanilla 0.42 base (~1.25 blocks -> ~2.00 blocks at Kage).
     */
    public double getJumpStrengthBonus() {
        return switch (this) {
            case ACADEMY_STUDENT -> 0.00D;
            case GENIN -> 0.02D;
            case CHUNIN -> 0.04D;
            case JONIN -> 0.06D;
            case ANBU -> 0.08D;
            case KAGE -> 0.10D;
        };
    }

    /**
     * Extra safe fall distance in blocks before fall damage begins.
     */
    public double getSafeFallDistanceBonus() {
        return switch (this) {
            case ACADEMY_STUDENT -> 0.0D;
            case GENIN -> 0.8D;
            case CHUNIN -> 1.6D;
            case JONIN -> 2.4D;
            case ANBU -> 3.2D;
            case KAGE -> 4.0D;
        };
    }

    /**
     * Percentage reduction applied to remaining fall distance (0.00 = 0%, 0.55 = 55%).
     */
    public float getFallDamageReduction() {
        return switch (this) {
            case ACADEMY_STUDENT -> 0.00F;
            case GENIN -> 0.12F;
            case CHUNIN -> 0.24F;
            case JONIN -> 0.35F;
            case ANBU -> 0.45F;
            case KAGE -> 0.55F;
        };
    }

    /**
     * Flat melee damage bonus when attacking with an empty main hand.
     */
    public float getUnarmedDamageBonus() {
        return switch (this) {
            case ACADEMY_STUDENT -> 0.0F;
            case GENIN -> 1.0F;
            case CHUNIN -> 2.0F;
            case JONIN -> 3.0F;
            case ANBU -> 4.0F;
            case KAGE -> 5.0F;
        };
    }

    /**
     * Incoming damage reduction when all 4 armor slots are completely empty (0.00 = 0%, 0.35 = 35%).
     */
    public float getUnarmoredDamageReduction() {
        return switch (this) {
            case ACADEMY_STUDENT -> 0.00F;
            case GENIN -> 0.08F;
            case CHUNIN -> 0.15F;
            case JONIN -> 0.22F;
            case ANBU -> 0.28F;
            case KAGE -> 0.35F;
        };
    }

    public NinjaRank next() {
        int nextLevel = this.level + 1;
        for (NinjaRank rank : values()) {
            if (rank.level == nextLevel) {
                return rank;
            }
        }
        return null;
    }

    public String getTranslationKey() {
        return "rank.shinobi." + this.name().toLowerCase(java.util.Locale.ROOT);
    }

    public float getRequiredChakraToAdvance() {
        return switch (this) {
            case ACADEMY_STUDENT -> 120.0f;
            case GENIN -> 160.0f;
            case CHUNIN -> 260.0f;
            case JONIN -> 380.0f;
            case ANBU -> 500.0f;
            case KAGE -> 0.0f;
        };
    }

    public float getRequiredStaminaToAdvance() {
        return switch (this) {
            case ACADEMY_STUDENT -> 100.0f;
            case GENIN -> 130.0f;
            case CHUNIN -> 180.0f;
            case JONIN -> 260.0f;
            case ANBU -> 350.0f;
            case KAGE -> 0.0f;
        };
    }

    public int getRequiredEnemiesToAdvance() {
        return switch (this) {
            case ACADEMY_STUDENT -> 0;
            case GENIN -> 15;
            case CHUNIN -> 60;
            case JONIN -> 80;
            case ANBU -> 100;
            case KAGE -> 0;
        };
    }

    public int getRequiredJutsusToAdvance() {
        return switch (this) {
            case ACADEMY_STUDENT -> 8; // jutsus cast count
            case GENIN -> 0;
            case CHUNIN -> 3; // unlocked jutsus count
            case JONIN -> 4;
            case ANBU -> 5;
            case KAGE -> 0;
        };
    }

    public boolean canRankUp(INinjaData data) {
        if (data == null) return false;
        if (this.next() == null) return false;

        boolean chakraOk = data.getBaseMaxChakra() >= this.getRequiredChakraToAdvance();
        boolean staminaOk = data.getBaseMaxStamina() >= this.getRequiredStaminaToAdvance();

        return switch (this) {
            case ACADEMY_STUDENT -> chakraOk && staminaOk && data.getJutsusCastCount() >= this.getRequiredJutsusToAdvance();
            case GENIN -> chakraOk && staminaOk && data.getRogueNinjasDefeated() >= 10 && countMasteredJutsus(data, 50) >= 3;
            case CHUNIN -> chakraOk && staminaOk && data.getAkatsukiNinjasDefeated() >= 1 && hasMasteredAdvancedJutsu(data, 50);
            case JONIN -> chakraOk && staminaOk
                    && data.getEnemiesDefeated() >= this.getRequiredEnemiesToAdvance()
                    && (data.getAkatsukiNinjasDefeated() + data.getBossesDefeated()) >= 2
                    && data.getCompletedMissionsCount() >= 3
                    && data.getUnlockedAbilities().size() >= this.getRequiredJutsusToAdvance();
            case ANBU -> chakraOk && staminaOk
                    && data.getEnemiesDefeated() >= this.getRequiredEnemiesToAdvance()
                    && data.getBossesDefeated() >= 1
                    && data.getSRankMissionsCompleted() >= 1
                    && data.getUnlockedAbilities().size() >= this.getRequiredJutsusToAdvance();
            case KAGE -> false;
        };
    }

    public static int countMasteredJutsus(INinjaData data, int minMastery) {
        if (data == null || data.getJutsuMasteryMap() == null) return 0;
        int count = 0;
        for (int val : data.getJutsuMasteryMap().values()) {
            if (val >= minMastery) {
                count++;
            }
        }
        return count;
    }

    public static boolean hasMasteredAdvancedJutsu(INinjaData data, int minMastery) {
        if (data == null || data.getJutsuMasteryMap() == null) return false;
        for (Map.Entry<Identifier, Integer> entry : data.getJutsuMasteryMap().entrySet()) {
            if (entry.getValue() != null && entry.getValue() >= minMastery && isAdvancedJutsu(entry.getKey())) {
                return true;
            }
        }
        return false;
    }

    public static boolean isAdvancedJutsu(Identifier id) {
        if (id == null) return false;
        if (NinjaData.isScrollRequiredJutsu(id)) return true;
        String path = id.getPath();
        if (path.equals("rasenshuriken") || path.equals("kirin") || path.equals("amaterasu") || path.equals("susanoo_ribcage")) {
            return true;
        }
        try {
            Ability ability = ShinobiAbilities.getAbility(id);
            if (ability != null && ability.getRequiredRank().getLevel() >= JONIN.getLevel()) {
                return true;
            }
        } catch (Throwable ignored) {
            // Standalone unit tests without registry
        }
        return false;
    }

    public List<Component> getMissingRequirements(INinjaData data) {
        List<Component> missing = new ArrayList<>();
        if (data == null) return missing;
        if (this.next() == null) {
            missing.add(Component.translatable("naruto.gui.ninja_menu.kage_congrats"));
            return missing;
        }

        if (data.getBaseMaxChakra() < this.getRequiredChakraToAdvance()) {
            missing.add(Component.translatable("naruto.rank.req.chakra", (int) data.getBaseMaxChakra(), (int) this.getRequiredChakraToAdvance()));
        }
        if (data.getBaseMaxStamina() < this.getRequiredStaminaToAdvance()) {
            missing.add(Component.translatable("naruto.rank.req.stamina", (int) data.getBaseMaxStamina(), (int) this.getRequiredStaminaToAdvance()));
        }

        switch (this) {
            case ACADEMY_STUDENT -> {
                if (data.getJutsusCastCount() < this.getRequiredJutsusToAdvance()) {
                    missing.add(Component.translatable("naruto.rank.req.jutsu_casts", data.getJutsusCastCount(), this.getRequiredJutsusToAdvance()));
                }
            }
            case GENIN -> {
                int mastered = countMasteredJutsus(data, 50);
                if (mastered < 3) {
                    missing.add(Component.translatable("naruto.rank.req.jutsu_mastery", mastered, 3));
                }
                int rogue = data.getRogueNinjasDefeated();
                if (rogue < 10) {
                    missing.add(Component.translatable("naruto.rank.req.rogue_kills", rogue, 10));
                }
            }
            case CHUNIN -> {
                if (!hasMasteredAdvancedJutsu(data, 50)) {
                    missing.add(Component.translatable("naruto.rank.req.advanced_jutsu"));
                }
                int akatsuki = data.getAkatsukiNinjasDefeated();
                if (akatsuki < 1) {
                    missing.add(Component.translatable("naruto.rank.req.akatsuki_kills", akatsuki, 1));
                }
            }
            case JONIN -> {
                if (data.getEnemiesDefeated() < this.getRequiredEnemiesToAdvance()) {
                    missing.add(Component.translatable("naruto.rank.req.enemies", data.getEnemiesDefeated(), this.getRequiredEnemiesToAdvance()));
                }
                int bossOrAkatsuki = data.getAkatsukiNinjasDefeated() + data.getBossesDefeated();
                if (bossOrAkatsuki < 2) {
                    missing.add(Component.translatable("shinobi.gui.menu.exam.bosses", bossOrAkatsuki, 2));
                }
                if (data.getCompletedMissionsCount() < 3) {
                    missing.add(Component.translatable("shinobi.gui.menu.exam.missions_completed", data.getCompletedMissionsCount(), 3));
                }
                if (data.getUnlockedAbilities().size() < this.getRequiredJutsusToAdvance()) {
                    missing.add(Component.translatable("naruto.rank.req.scrolls", data.getUnlockedAbilities().size(), this.getRequiredJutsusToAdvance()));
                }
            }
            case ANBU -> {
                if (data.getEnemiesDefeated() < this.getRequiredEnemiesToAdvance()) {
                    missing.add(Component.translatable("naruto.rank.req.enemies", data.getEnemiesDefeated(), this.getRequiredEnemiesToAdvance()));
                }
                if (data.getBossesDefeated() < 1) {
                    missing.add(Component.translatable("shinobi.gui.menu.exam.bosses", data.getBossesDefeated(), 1));
                }
                if (data.getSRankMissionsCompleted() < 1) {
                    missing.add(Component.translatable("shinobi.gui.menu.exam.s_rank_missions", data.getSRankMissionsCompleted(), 1));
                }
                if (data.getUnlockedAbilities().size() < this.getRequiredJutsusToAdvance()) {
                    missing.add(Component.translatable("naruto.rank.req.scrolls", data.getUnlockedAbilities().size(), this.getRequiredJutsusToAdvance()));
                }
            }
            case KAGE -> {
            }
        }

        return missing;
    }

    private static final Map<String, NinjaRank> RANK_LOOKUP;

    static {
        Map<String, NinjaRank> lookup = new HashMap<>();
        for (NinjaRank rank : values()) {
            lookup.put(rank.name(), rank);
            lookup.put(rank.englishName, rank);
            lookup.put(rank.turkishName, rank);

            String normName = normalizeRankKey(rank.name());
            String normEn = normalizeRankKey(rank.englishName);
            String normTr = normalizeRankKey(rank.turkishName);

            lookup.put(normName, rank);
            lookup.put(normEn, rank);
            lookup.put(normEn.replace(' ', '_'), rank);
            lookup.put(normTr, rank);
            lookup.put(normTr.replace(' ', '_'), rank);
        }
        RANK_LOOKUP = Map.copyOf(lookup);
    }

    private static String normalizeRankKey(String value) {
        return value.trim().replace('ı', 'i').replace('İ', 'I').toLowerCase(Locale.ROOT);
    }

    public static NinjaRank parseExact(String name) {
        if (name == null) return null;
        NinjaRank direct = RANK_LOOKUP.get(name);
        if (direct != null) {
            return direct;
        }
        return RANK_LOOKUP.get(normalizeRankKey(name));
    }

    public static NinjaRank fromString(String name) {
        NinjaRank exact = parseExact(name);
        return exact != null ? exact : ACADEMY_STUDENT;
    }
}
