package com.hamzazengin.shinobi.network.c2s;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.abilities.Ability;
import com.hamzazengin.shinobi.abilities.ChakraElement;
import com.hamzazengin.shinobi.abilities.ShinobiAbilities;
import com.hamzazengin.shinobi.advancements.NinjaProgressTrigger;
import com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler;
import com.hamzazengin.shinobi.capabilities.NinjaData;
import com.hamzazengin.shinobi.capabilities.toggleabilitydata.ToggleAbilityData;
import com.hamzazengin.shinobi.network.PacketHandler;
import com.hamzazengin.shinobi.network.ServerSecurityValidator;
import com.hamzazengin.shinobi.network.s2c.ClientJutsuEffectPacket;
import com.hamzazengin.shinobi.registries.ShinobiRegistries;
import com.hamzazengin.shinobi.sounds.ShinobiSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * C2S payload requesting activation of an {@code INSTANT} ability or toggling of a {@code TOGGLE} ability.
 */
public class ServerAbilityActivatePacket implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<ServerAbilityActivatePacket> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "server_ability_activate"));

    public static final StreamCodec<FriendlyByteBuf, ServerAbilityActivatePacket> STREAM_CODEC =
            StreamCodec.ofMember(ServerAbilityActivatePacket::encode, ServerAbilityActivatePacket::decode);

    public static final int[] HAND_SEAL_DELAY_TICKS = {0, 2, 4};
    public static final float[] HAND_SEAL_PITCHES = {0.95F, 1.05F, 1.15F};
    public static final float HAND_SEAL_VOLUME = 0.85F;

    private static final Identifier EIGHT_GATES_DEATH_ID =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "eight_gates_death");
    private static final Identifier HAND_SEAL_SPARK_EFFECT =
            Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "hand_seal_spark");

    private final Identifier abilityId;

    public ServerAbilityActivatePacket(Identifier ability) {
        this.abilityId = ability;
    }

    public Identifier getAbilityId() {
        return this.abilityId;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void encode(ServerAbilityActivatePacket msg, FriendlyByteBuf outBuffer) {
        outBuffer.writeUtf(msg.abilityId != null ? msg.abilityId.toString() : "", 256);
    }

    public static ServerAbilityActivatePacket decode(FriendlyByteBuf inBuffer) {
        return new ServerAbilityActivatePacket(Identifier.tryParse(inBuffer.readUtf(256)));
    }

    public static void playQuickHandSealSequence(ServerPlayer player, NinjaData ninjaData) {
        playQuickHandSealSequence(player, ninjaData, null);
    }

    public static void playQuickHandSealSequence(ServerPlayer player, NinjaData ninjaData,
                                                 @javax.annotation.Nullable Ability ability) {
        if (player == null || ninjaData == null || player.level().isClientSide()) {
            return;
        }
        SoundEvent[] seals = {
                ShinobiSounds.SEAL_A.get(),
                ShinobiSounds.SEAL_B.get(),
                ShinobiSounds.SEAL_C.get()
        };
        if (ability != null) {
            com.hamzazengin.shinobi.abilities.HandSealRhythmProfile.RhythmSpec spec =
                    com.hamzazengin.shinobi.abilities.HandSealRhythmProfile.resolve(ability.getRegistryName(), ability);
            if (spec.beatCount() <= 0) {
                return;
            }
            for (com.hamzazengin.shinobi.abilities.HandSealRhythmProfile.BeatSpec beat : spec.beats()) {
                int idx = Math.max(0, Math.min(seals.length - 1, beat.sealIndex()));
                final SoundEvent sound = seals[idx];
                final float pitch = beat.pitch();
                final int delay = beat.delayTicks();
                if (delay <= 0) {
                    player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                            sound, SoundSource.PLAYERS, HAND_SEAL_VOLUME, pitch);
                } else {
                    ninjaData.scheduleDelayedTickEvent(p -> {
                        if (p != null && p.isAlive() && !p.isRemoved()) {
                            p.level().playSound(null, p.getX(), p.getY(), p.getZ(),
                                    sound, SoundSource.PLAYERS, HAND_SEAL_VOLUME, pitch);
                        }
                    }, delay);
                }
            }
            return;
        }
        for (int i = 0; i < HAND_SEAL_DELAY_TICKS.length; i++) {
            final SoundEvent sound = seals[i];
            final float pitch = HAND_SEAL_PITCHES[i];
            final int delay = HAND_SEAL_DELAY_TICKS[i];
            if (delay <= 0) {
                player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                        sound, SoundSource.PLAYERS, HAND_SEAL_VOLUME, pitch);
            } else {
                ninjaData.scheduleDelayedTickEvent(p -> {
                    if (p != null && p.isAlive() && !p.isRemoved()) {
                        p.level().playSound(null, p.getX(), p.getY(), p.getZ(),
                                sound, SoundSource.PLAYERS, HAND_SEAL_VOLUME, pitch);
                    }
                }, delay);
            }
        }
    }

    public static void handle(ServerAbilityActivatePacket msg, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            if (msg == null || msg.abilityId == null) {
                return;
            }
            if (!ServerSecurityValidator.validateBasePacket(player, "ServerAbilityActivatePacket")) {
                return;
            }
            Ability ability = ShinobiAbilities.getAbility(msg.abilityId);
            if (ability == null) {
                return;
            }
            NinjaData ninjaData = player.getData(NinjaCapabilityHandler.NINJA_DATA);
            Ability.ActivationType type = ability.activationType();
            if (type == Ability.ActivationType.INSTANT) {
                handleInstant(player, ninjaData, msg.abilityId, ability);
            } else if (type == Ability.ActivationType.TOGGLE) {
                handleToggle(player, ninjaData, msg.abilityId, ability);
            }
        });
    }

    private static void handleInstant(ServerPlayer player, NinjaData ninjaData,
                                      Identifier abilityId, Ability ability) {
        if (!ServerSecurityValidator.validateAbilityActivation(player, ninjaData, ability, true)) {
            return;
        }
        if (!ability.canActivate(player, ninjaData)) {
            return;
        }
        if (!ability.handleCost(player, ninjaData, 0)) {
            return;
        }

        if (ability.logInChat()) {
            player.sendSystemMessage(Component.translatable("jutsu.cast",
                    Component.translatable(ability.getTranslationKey())));
        }
        if (ability.playsHandSealSounds()) {
            playQuickHandSealSequence(player, ninjaData, ability);
        }

        int baseDelay = ability.getActivationDelayTicks(ninjaData);
        int delayTicks = Ability.applyArmorDelayReduction(player, baseDelay);

        if (delayTicks > 0) {
            ninjaData.scheduleDelayedTickEvent(delayedPlayer -> {
                if (delayedPlayer instanceof ServerPlayer sp && ServerSecurityValidator.validatePlayerState(sp)) {
                    executeInstantEffect(sp, sp.getData(NinjaCapabilityHandler.NINJA_DATA), ability);
                }
            }, delayTicks);
        } else {
            executeInstantEffect(player, ninjaData, ability);
        }

        ninjaData.addJutsuCast();
        com.hamzazengin.shinobi.squad.SharedMissionHelper.propagateActiveMissionIfType(
                player, ninjaData, com.hamzazengin.shinobi.capabilities.NinjaMission.TargetType.CAST_JUTSU);
        ShinobiRegistries.NINJA_PROGRESS_TRIGGER.get()
                .trigger(player, NinjaProgressTrigger.Action.USE_JUTSU, abilityId.getPath());
        if (ability instanceof Ability.Cooldown cooldownAbility) {
            cooldownAbility.registerCooldown(ninjaData, ability.getTranslationKey());
        }
    }

    private static void executeInstantEffect(ServerPlayer player, NinjaData ninjaData, Ability ability) {
        SoundEvent castSound = ability.castingSound();
        if (castSound != null) {
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                    castSound, SoundSource.PLAYERS, 1.0F, 1.0F);
        }
        ability.perform(player, ninjaData);
        if (com.hamzazengin.shinobi.abilities.HandSealRhythmProfile.shouldSpawnHandSealSpark(
                ability.getRegistryName(), ability)) {
            Vec3 pos = player.getEyePosition().add(player.getLookAngle().scale(0.6D));
            PacketHandler.sendToTrackingAndSelf(
                    new ClientJutsuEffectPacket(HAND_SEAL_SPARK_EFFECT, pos, player.getLookAngle(),
                            0.85F, resolveElementColor(ability.getChakraElement())),
                    player);
        }
    }

    private static void handleToggle(ServerPlayer player, NinjaData ninjaData,
                                     Identifier abilityId, Ability ability) {
        ToggleAbilityData toggleData = ninjaData.getToggleAbilityData();
        if (toggleData.hasToggleAbility(abilityId)) {
            if (EIGHT_GATES_DEATH_ID.equals(abilityId)) {
                player.sendOverlayMessage(Component.translatable("jutsu.eight_gates_death.cannot_close")
                        .withStyle(ChatFormatting.RED));
                return;
            }
            if (!ServerSecurityValidator.validatePlayerState(player)) {
                return;
            }
            toggleData.removeAbilityEnded(player, ninjaData, ability);
            return;
        }

        if (!ServerSecurityValidator.validateAbilityActivation(player, ninjaData, ability, true)) {
            return;
        }
        if (!ability.canActivate(player, ninjaData)) {
            return;
        }

        if (ability.isDojutsu()) {
            for (Identifier activeId : toggleData.getAbilitiesSnapshot()) {
                if (activeId.equals(abilityId)) {
                    continue;
                }
                Ability activeAbility = ShinobiAbilities.getAbility(activeId);
                if (activeAbility != null && activeAbility.isDojutsu()) {
                    toggleData.removeAbilityEnded(player, ninjaData, activeAbility);
                }
            }
        }

        if (toggleData.addAbilityStarted(player, ninjaData, ability)) {
            if (ability.playsHandSealSounds()) {
                playQuickHandSealSequence(player, ninjaData);
            }
            if (ServerSecurityValidator.shouldCountToggleCast(player, abilityId)) {
                ninjaData.addJutsuCast();
                com.hamzazengin.shinobi.squad.SharedMissionHelper.propagateActiveMissionIfType(
                        player, ninjaData, com.hamzazengin.shinobi.capabilities.NinjaMission.TargetType.CAST_JUTSU);
                ShinobiRegistries.NINJA_PROGRESS_TRIGGER.get()
                        .trigger(player, NinjaProgressTrigger.Action.USE_JUTSU, abilityId.getPath());
            }
        }
    }

    private static int resolveElementColor(ChakraElement element) {
        if (element == null) {
            return 0x66CCFF;
        }
        return switch (element) {
            case FIRE -> 0xFF5522;
            case WATER -> 0x3399FF;
            case WIND -> 0xA8F0D8;
            case EARTH -> 0xB8864B;
            case LIGHTNING -> 0x66E0FF;
            case NONE -> 0x88CCFF;
        };
    }
}
