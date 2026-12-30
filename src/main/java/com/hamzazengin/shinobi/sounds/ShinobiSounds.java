package com.hamzazengin.shinobi.sounds;

import com.hamzazengin.shinobi.ShinobiMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Central NeoForge sound event registry for all retained Shinobi gameplay, jutsu, and boss audio.
 */
public class ShinobiSounds {

    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(Registries.SOUND_EVENT, ShinobiMod.MOD_ID);

    // --- Core Weapon, Movement & Hand-Seal Audio (8) ---
    public static final DeferredHolder<SoundEvent, SoundEvent> KUNAI_THUD = register("kunai_thud");
    public static final DeferredHolder<SoundEvent, SoundEvent> NEEDLE_HIT = register("needle_hit");
    public static final DeferredHolder<SoundEvent, SoundEvent> SIZZLE = register("sizzle");
    public static final DeferredHolder<SoundEvent, SoundEvent> SEAL_A = register("seal_a");
    public static final DeferredHolder<SoundEvent, SoundEvent> SEAL_B = register("seal_b");
    public static final DeferredHolder<SoundEvent, SoundEvent> SEAL_C = register("seal_c");
    public static final DeferredHolder<SoundEvent, SoundEvent> JUTSU_CAST = register("jutsu_cast");
    public static final DeferredHolder<SoundEvent, SoundEvent> LEAP = register("leap");

    // --- Jutsu Effect & Loop Audio (21) ---
    public static final DeferredHolder<SoundEvent, SoundEvent> CHIDORI = register("chidori");
    public static final DeferredHolder<SoundEvent, SoundEvent> RASENGAN = register("rasengan");
    public static final DeferredHolder<SoundEvent, SoundEvent> CLONE_POOF = register("clone_poof");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHIDORI_LOOP = register("jutsu.chidori.loop");
    public static final DeferredHolder<SoundEvent, SoundEvent> RASENGAN_LOOP = register("jutsu.rasengan.loop");
    public static final DeferredHolder<SoundEvent, SoundEvent> FIREBALL_CAST = register("jutsu.fireball.cast");
    public static final DeferredHolder<SoundEvent, SoundEvent> KIRIN_STRIKE = register("jutsu.kirin.strike");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHARINGAN_ACTIVATE = register("jutsu.sharingan.activate");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMATERASU_IGNITE = register("jutsu.amaterasu.ignite");
    public static final DeferredHolder<SoundEvent, SoundEvent> SUSANOO_ACTIVATE = register("jutsu.susanoo.activate");
    public static final DeferredHolder<SoundEvent, SoundEvent> WOOD_PRISON_ERUPT = register("jutsu.wood_prison.erupt");
    public static final DeferredHolder<SoundEvent, SoundEvent> BONE_DANCE_ERUPT = register("jutsu.bone_dance.erupt");
    public static final DeferredHolder<SoundEvent, SoundEvent> MUD_WALL_RISE = register("jutsu.mud_wall.rise");
    public static final DeferredHolder<SoundEvent, SoundEvent> KAITEN_SPIN = register("jutsu.kaiten.spin");
    public static final DeferredHolder<SoundEvent, SoundEvent> WOOD_EMERGE = register("jutsu.wood_emerge");
    public static final DeferredHolder<SoundEvent, SoundEvent> BONE_SHRAPNEL = register("jutsu.bone_shrapnel");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHINRA_TENSEI = register("jutsu.shinra_tensei");
    public static final DeferredHolder<SoundEvent, SoundEvent> BYAKUGO_ACTIVATE = register("jutsu.byakugo.activate");
    public static final DeferredHolder<SoundEvent, SoundEvent> SUSANOO_ARMOR = register("jutsu.susanoo.armor");
    public static final DeferredHolder<SoundEvent, SoundEvent> SUMMON_CONTRACT = register("jutsu.summon.contract");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHADOW_STRANGLE = register("jutsu.shadow_strangle");
    public static final DeferredHolder<SoundEvent, SoundEvent> EIGHT_TRIGRAMS_64_PALMS = register("jutsu.eight_trigrams_64_palms");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHADOW_SEWING = register("jutsu.shadow_sewing");
    public static final DeferredHolder<SoundEvent, SoundEvent> WOOD_GOLEM = register("jutsu.wood_golem");
    public static final DeferredHolder<SoundEvent, SoundEvent> FOUR_VIOLET_FLAMES = register("jutsu.four_violet_flames");
    public static final DeferredHolder<SoundEvent, SoundEvent> BRACKEN_DANCE = register("jutsu.bracken_dance");

    // --- Boss Audio (15) ---
    public static final DeferredHolder<SoundEvent, SoundEvent> UCHIHA_BOSS_AMBIENT = register("boss.uchiha.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> UCHIHA_BOSS_HURT = register("boss.uchiha.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> UCHIHA_BOSS_DEATH = register("boss.uchiha.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> UCHIHA_BOSS_CHALLENGE = register("boss.uchiha.challenge");
    public static final DeferredHolder<SoundEvent, SoundEvent> UCHIHA_BOSS_SUSANOO = register("boss.uchiha.susanoo");

    public static final DeferredHolder<SoundEvent, SoundEvent> SAGE_BOSS_AMBIENT = register("boss.sage.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> SAGE_BOSS_HURT = register("boss.sage.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> SAGE_BOSS_DEATH = register("boss.sage.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> SAGE_BOSS_ROAR = register("boss.sage.roar");

    public static final DeferredHolder<SoundEvent, SoundEvent> AKATSUKI_BOSS_AMBIENT = register("boss.akatsuki.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> AKATSUKI_BOSS_HURT = register("boss.akatsuki.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> AKATSUKI_BOSS_DEATH = register("boss.akatsuki.death");

    public static final DeferredHolder<SoundEvent, SoundEvent> CHUNIN_BOSS_AMBIENT = register("boss.chunin.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHUNIN_BOSS_HURT = register("boss.chunin.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHUNIN_BOSS_DEATH = register("boss.chunin.death");

    public static final DeferredHolder<SoundEvent, SoundEvent> AKATSUKI_LEADER_SUMMON = register("boss.akatsuki_leader.summon");
    public static final DeferredHolder<SoundEvent, SoundEvent> AKATSUKI_LEADER_GRAVITY_PULL = register("boss.akatsuki_leader.gravity_pull");
    public static final DeferredHolder<SoundEvent, SoundEvent> AKATSUKI_LEADER_CHIBAKU = register("boss.akatsuki_leader.chibaku");

    // --- Phase 4A Suiton & Weapon/Equipment Audio (5) ---
    public static final DeferredHolder<SoundEvent, SoundEvent> WATER_BULLET_CAST = register("jutsu.water_bullet.cast");
    public static final DeferredHolder<SoundEvent, SoundEvent> WATER_BULLET_IMPACT = register("jutsu.water_bullet.impact");
    public static final DeferredHolder<SoundEvent, SoundEvent> TWIN_TANTO_DRAW = register("twin_tanto_draw");
    public static final DeferredHolder<SoundEvent, SoundEvent> TWIN_TANTO_SHEATHE = register("twin_tanto_sheathe");
    public static final DeferredHolder<SoundEvent, SoundEvent> FLASH_BOMB_DETONATE = register("flash_bomb_detonate");

    private static DeferredHolder<SoundEvent, SoundEvent> register(String key) {
        return SOUNDS.register(key, () -> SoundEvent.createVariableRangeEvent(
                Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, key)));
    }

    public static void register(IEventBus eventBus) {
        SOUNDS.register(eventBus);
    }
}
