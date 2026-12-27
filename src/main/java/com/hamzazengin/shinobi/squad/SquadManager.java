package com.hamzazengin.shinobi.squad;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.capabilities.NinjaCapabilityHandler;
import com.hamzazengin.shinobi.capabilities.NinjaData;
import com.hamzazengin.shinobi.config.ShinobiConfig;
import com.hamzazengin.shinobi.network.PacketHandler;
import com.hamzazengin.shinobi.network.s2c.ClientSquadSyncPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import javax.annotation.Nullable;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Authoritative server-side manager for ninja squads, invites, friendly-fire policy, and client sync.
 */
@EventBusSubscriber(modid = ShinobiMod.MOD_ID)
public final class SquadManager {

    private static final int HUD_SYNC_INTERVAL_TICKS = 40;

    public record PendingInvite(UUID squadId, UUID inviterId, String squadName, long expiresAtMillis) {
        public boolean isExpired(long nowMillis) {
            return nowMillis >= expiresAtMillis;
        }
    }

    private static SquadSavedData data = new SquadSavedData();
    private static Path storagePath = null;
    private static final Map<UUID, PendingInvite> PENDING_INVITES = new ConcurrentHashMap<>();
    private static int tickCounter = 0;

    private SquadManager() {
    }

    public static SquadSavedData getData() {
        return data;
    }

    @SubscribeEvent
    public static void onServerStarting(ServerStartingEvent event) {
        storagePath = SquadSavedData.resolveStoragePath(event.getServer());
        data = SquadSavedData.loadFromFile(storagePath);
        PENDING_INVITES.clear();
        tickCounter = 0;
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        saveIfDirty();
        PENDING_INVITES.clear();
        storagePath = null;
    }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            syncSquadToPlayer(player);
            syncSquadMembers(player.level().getServer(), data.getSquadForPlayer(player.getUUID()));
        }
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PENDING_INVITES.remove(player.getUUID());
            Squad squad = data.getSquadForPlayer(player.getUUID());
            if (squad != null) {
                syncSquadMembers(player.level().getServer(), squad);
            }
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        tickCounter++;
        if (tickCounter % HUD_SYNC_INTERVAL_TICKS == 0) {
            long now = System.currentTimeMillis();
            PENDING_INVITES.entrySet().removeIf(e -> e.getValue().isExpired(now));
            MinecraftServer server = event.getServer();
            for (Squad squad : data.getAllSquads()) {
                syncSquadMembers(server, squad);
            }
        }
        if (tickCounter % 600 == 0) {
            saveIfDirty();
        }
    }

    public static void saveIfDirty() {
        if (storagePath != null && data.isDirty()) {
            data.saveToFile(storagePath);
        }
    }

    public static boolean areInSameSquad(@Nullable UUID a, @Nullable UUID b) {
        if (a == null || b == null || a.equals(b)) {
            return false;
        }
        Squad sa = data.getSquadForPlayer(a);
        return sa != null && sa.hasMember(b);
    }

    public static boolean isFriendlyFireBlocked(@Nullable UUID attackerId, @Nullable UUID victimId) {
        if (attackerId == null || victimId == null || attackerId.equals(victimId)) {
            return false;
        }
        Squad sa = data.getSquadForPlayer(attackerId);
        return sa != null && sa.hasMember(victimId) && !sa.isFriendlyFire();
    }

    @Nullable
    public static Squad getSquadForPlayer(@Nullable UUID playerId) {
        return data.getSquadForPlayer(playerId);
    }

    public static boolean createSquad(ServerPlayer leader, String rawName) {
        if (leader == null) {
            return false;
        }
        if (data.getSquadForPlayer(leader.getUUID()) != null) {
            leader.sendSystemMessage(Component.translatable("shinobi.squad.already_in_squad")
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        String name = Squad.sanitizeName(rawName);
        Squad squad = new Squad(UUID.randomUUID(), name, leader.getUUID(), ShinobiConfig.squadDefaultFriendlyFire);
        data.putSquad(squad);
        saveIfDirty();
        leader.sendSystemMessage(Component.translatable("shinobi.squad.created", squad.getName())
                .withStyle(ChatFormatting.GREEN));
        syncSquadMembers(leader.level().getServer(), squad);
        return true;
    }

    public static boolean invitePlayer(ServerPlayer leader, ServerPlayer target) {
        if (leader == null || target == null) {
            return false;
        }
        if (leader.getUUID().equals(target.getUUID())) {
            leader.sendSystemMessage(Component.translatable("shinobi.squad.cannot_invite_self")
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        Squad squad = data.getSquadForPlayer(leader.getUUID());
        if (squad == null) {
            leader.sendSystemMessage(Component.translatable("shinobi.squad.not_in_squad")
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        if (!squad.isLeader(leader.getUUID())) {
            leader.sendSystemMessage(Component.translatable("shinobi.squad.not_leader")
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        if (squad.size() >= ShinobiConfig.squadMaxSize) {
            leader.sendSystemMessage(Component.translatable("shinobi.squad.full", ShinobiConfig.squadMaxSize)
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        if (data.getSquadForPlayer(target.getUUID()) != null) {
            leader.sendSystemMessage(Component.translatable("shinobi.squad.target_in_squad", target.getName())
                    .withStyle(ChatFormatting.RED));
            return false;
        }

        long expiresAt = System.currentTimeMillis() + (ShinobiConfig.squadInviteTimeoutSeconds * 1000L);
        PENDING_INVITES.put(target.getUUID(), new PendingInvite(squad.getSquadId(), leader.getUUID(), squad.getName(), expiresAt));
        leader.sendSystemMessage(Component.translatable("shinobi.squad.invite_sent", target.getName())
                .withStyle(ChatFormatting.GREEN));
        target.sendSystemMessage(Component.translatable("shinobi.squad.invite_received", squad.getName(), leader.getName())
                .withStyle(ChatFormatting.GOLD));
        return true;
    }

    public static boolean acceptInvite(ServerPlayer player) {
        if (player == null) {
            return false;
        }
        PendingInvite invite = PENDING_INVITES.remove(player.getUUID());
        if (invite == null || invite.isExpired(System.currentTimeMillis())) {
            player.sendSystemMessage(Component.translatable("shinobi.squad.no_invite")
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        if (data.getSquadForPlayer(player.getUUID()) != null) {
            player.sendSystemMessage(Component.translatable("shinobi.squad.already_in_squad")
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        Squad squad = data.getSquadById(invite.squadId());
        if (squad == null) {
            player.sendSystemMessage(Component.translatable("shinobi.squad.no_invite")
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        if (!squad.addMember(player.getUUID(), ShinobiConfig.squadMaxSize)) {
            player.sendSystemMessage(Component.translatable("shinobi.squad.full", ShinobiConfig.squadMaxSize)
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        data.indexMember(player.getUUID(), squad.getSquadId());
        saveIfDirty();
        broadcastToSquad(player.level().getServer(), squad,
                Component.translatable("shinobi.squad.member_joined", player.getName())
                        .withStyle(ChatFormatting.GREEN));
        syncSquadMembers(player.level().getServer(), squad);
        return true;
    }

    public static boolean declineInvite(ServerPlayer player) {
        if (player == null) {
            return false;
        }
        PendingInvite invite = PENDING_INVITES.remove(player.getUUID());
        if (invite == null) {
            player.sendSystemMessage(Component.translatable("shinobi.squad.no_invite")
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        player.sendSystemMessage(Component.translatable("shinobi.squad.invite_declined", invite.squadName())
                .withStyle(ChatFormatting.YELLOW));
        return true;
    }

    public static boolean leaveSquad(ServerPlayer player) {
        if (player == null) {
            return false;
        }
        Squad squad = data.getSquadForPlayer(player.getUUID());
        if (squad == null) {
            player.sendSystemMessage(Component.translatable("shinobi.squad.not_in_squad")
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        UUID squadId = squad.getSquadId();
        UUID oldLeader = squad.getLeaderId();
        squad.removeMember(player.getUUID());
        data.unindexMember(player.getUUID(), squadId);

        if (squad.isEmpty()) {
            data.removeSquad(squadId);
            saveIfDirty();
            player.sendSystemMessage(Component.translatable("shinobi.squad.disbanded")
                    .withStyle(ChatFormatting.YELLOW));
            syncSquadToPlayer(player);
            return true;
        }

        data.setDirty();
        saveIfDirty();
        player.sendSystemMessage(Component.translatable("shinobi.squad.left")
                .withStyle(ChatFormatting.YELLOW));
        syncSquadToPlayer(player);
        broadcastToSquad(player.level().getServer(), squad,
                Component.translatable("shinobi.squad.member_left", player.getName())
                        .withStyle(ChatFormatting.YELLOW));
        if (!squad.getLeaderId().equals(oldLeader)) {
            ServerPlayer newLeader = player.level().getServer().getPlayerList().getPlayer(squad.getLeaderId());
            if (newLeader != null) {
                broadcastToSquad(player.level().getServer(), squad,
                        Component.translatable("shinobi.squad.leader_transferred", newLeader.getName())
                                .withStyle(ChatFormatting.GOLD));
            }
        }
        syncSquadMembers(player.level().getServer(), squad);
        return true;
    }

    public static boolean kickMember(ServerPlayer leader, ServerPlayer target) {
        if (leader == null || target == null) {
            return false;
        }
        Squad squad = data.getSquadForPlayer(leader.getUUID());
        if (squad == null) {
            leader.sendSystemMessage(Component.translatable("shinobi.squad.not_in_squad")
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        if (!squad.isLeader(leader.getUUID())) {
            leader.sendSystemMessage(Component.translatable("shinobi.squad.not_leader")
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        if (leader.getUUID().equals(target.getUUID())) {
            return leaveSquad(leader);
        }
        if (!squad.removeMember(target.getUUID())) {
            leader.sendSystemMessage(Component.translatable("shinobi.squad.target_not_in_squad", target.getName())
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        data.unindexMember(target.getUUID(), squad.getSquadId());
        data.setDirty();
        saveIfDirty();
        target.sendSystemMessage(Component.translatable("shinobi.squad.kicked", squad.getName())
                .withStyle(ChatFormatting.RED));
        syncSquadToPlayer(target);
        broadcastToSquad(leader.level().getServer(), squad,
                Component.translatable("shinobi.squad.member_left", target.getName())
                        .withStyle(ChatFormatting.YELLOW));
        syncSquadMembers(leader.level().getServer(), squad);
        return true;
    }

    public static boolean disbandSquad(ServerPlayer leader) {
        if (leader == null) {
            return false;
        }
        Squad squad = data.getSquadForPlayer(leader.getUUID());
        if (squad == null) {
            leader.sendSystemMessage(Component.translatable("shinobi.squad.not_in_squad")
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        if (!squad.isLeader(leader.getUUID())) {
            leader.sendSystemMessage(Component.translatable("shinobi.squad.not_leader")
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        List<UUID> members = new ArrayList<>(squad.getMemberIds());
        data.removeSquad(squad.getSquadId());
        saveIfDirty();
        MinecraftServer server = leader.level().getServer();
        for (UUID memberId : members) {
            ServerPlayer p = server.getPlayerList().getPlayer(memberId);
            if (p != null) {
                p.sendSystemMessage(Component.translatable("shinobi.squad.disbanded")
                        .withStyle(ChatFormatting.YELLOW));
                syncSquadToPlayer(p);
            }
        }
        return true;
    }

    public static boolean setFriendlyFire(ServerPlayer leader, boolean enabled) {
        if (leader == null) {
            return false;
        }
        Squad squad = data.getSquadForPlayer(leader.getUUID());
        if (squad == null) {
            leader.sendSystemMessage(Component.translatable("shinobi.squad.not_in_squad")
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        if (!squad.isLeader(leader.getUUID())) {
            leader.sendSystemMessage(Component.translatable("shinobi.squad.not_leader")
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        squad.setFriendlyFire(enabled);
        data.setDirty();
        saveIfDirty();
        broadcastToSquad(leader.level().getServer(), squad,
                Component.translatable(enabled ? "shinobi.squad.ff_enabled" : "shinobi.squad.ff_disabled")
                        .withStyle(enabled ? ChatFormatting.RED : ChatFormatting.GREEN));
        syncSquadMembers(leader.level().getServer(), squad);
        return true;
    }

    public static boolean showInfo(ServerPlayer player) {
        if (player == null) {
            return false;
        }
        Squad squad = data.getSquadForPlayer(player.getUUID());
        if (squad == null) {
            player.sendSystemMessage(Component.translatable("shinobi.squad.not_in_squad")
                    .withStyle(ChatFormatting.YELLOW));
            return false;
        }
        String ffState = squad.isFriendlyFire() ? "ON" : "OFF";
        player.sendSystemMessage(Component.translatable("shinobi.squad.info",
                squad.getName(), squad.size(), ShinobiConfig.squadMaxSize, ffState)
                .withStyle(ChatFormatting.AQUA));
        return true;
    }

    public static void broadcastToSquad(@Nullable MinecraftServer server, @Nullable Squad squad, Component message) {
        if (server == null || squad == null || message == null) {
            return;
        }
        for (UUID memberId : squad.getMemberIds()) {
            ServerPlayer p = server.getPlayerList().getPlayer(memberId);
            if (p != null) {
                p.sendSystemMessage(message);
            }
        }
    }

    public static void syncSquadMembers(@Nullable MinecraftServer server, @Nullable Squad squad) {
        if (server == null || squad == null) {
            return;
        }
        List<SquadMemberView> views = new ArrayList<>(squad.size());
        for (UUID memberId : squad.getMemberIds()) {
            ServerPlayer member = server.getPlayerList().getPlayer(memberId);
            if (member != null) {
                int hpPct = Math.round(Math.max(0.0F, Math.min(1.0F, member.getHealth() / Math.max(1.0F, member.getMaxHealth()))) * 100.0F);
                NinjaData nd = member.getData(NinjaCapabilityHandler.NINJA_DATA);
                float maxCp = Math.max(1.0F, nd.getMaxChakra());
                int cpPct = Math.round(Math.max(0.0F, Math.min(1.0F, nd.getChakra() / maxCp)) * 100.0F);
                views.add(new SquadMemberView(memberId, member.getScoreboardName(), true, squad.isLeader(memberId), hpPct, cpPct));
            } else {
                views.add(new SquadMemberView(memberId, "Offline", false, squad.isLeader(memberId), 0, 0));
            }
        }
        ClientSquadSyncPacket pkt = new ClientSquadSyncPacket(
                true,
                squad.getSquadId(),
                squad.getName(),
                squad.getLeaderId(),
                squad.isFriendlyFire(),
                squad.getSharedMissionId(),
                views
        );
        for (UUID memberId : squad.getMemberIds()) {
            ServerPlayer member = server.getPlayerList().getPlayer(memberId);
            if (member != null) {
                PacketHandler.sendToPlayer(pkt, member);
            }
        }
    }

    public static void syncSquadToPlayer(@Nullable ServerPlayer player) {
        if (player == null) {
            return;
        }
        Squad squad = data.getSquadForPlayer(player.getUUID());
        if (squad == null) {
            PacketHandler.sendToPlayer(ClientSquadSyncPacket.empty(), player);
            return;
        }
        syncSquadMembers(player.level().getServer(), squad);
    }

    public static List<ServerPlayer> getOnlineMembers(@Nullable MinecraftServer server, @Nullable Squad squad) {
        if (server == null || squad == null) {
            return Collections.emptyList();
        }
        List<ServerPlayer> online = new ArrayList<>();
        for (UUID memberId : squad.getMemberIds()) {
            ServerPlayer p = server.getPlayerList().getPlayer(memberId);
            if (p != null) {
                online.add(p);
            }
        }
        return online;
    }

    // Visible for unit testing
    public static void resetForTesting(SquadSavedData testData) {
        data = testData != null ? testData : new SquadSavedData();
        storagePath = null;
        PENDING_INVITES.clear();
        tickCounter = 0;
    }
}
