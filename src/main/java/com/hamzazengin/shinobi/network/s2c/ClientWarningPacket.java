package com.hamzazengin.shinobi.network.s2c;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.network.NotificationCategory;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;

/**
 * Lightweight S2C payload carrying a compact translatable warning message and its
 * {@link NotificationCategory} for {@code ShinobiWarningHud}.
 * Uses pure {@link FriendlyByteBuf} UTF strings so every client resolves its own locale cleanly.
 */
public record ClientWarningPacket(
        String translationKey,
        List<String> args,
        List<Boolean> argIsTranslatable,
        int colorArgb,
        NotificationCategory category
) implements CustomPacketPayload {

    public static final int DEFAULT_WARNING_COLOR = 0xFFF59E0B; // cohesive warm amber
    public static final int RESOURCE_WARNING_COLOR = 0xFFF87171; // cohesive soft coral-red

    public static final CustomPacketPayload.Type<ClientWarningPacket> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(ShinobiMod.MOD_ID, "client_warning"));

    public static final StreamCodec<FriendlyByteBuf, ClientWarningPacket> STREAM_CODEC =
            StreamCodec.of(ClientWarningPacket::encode, ClientWarningPacket::decode);

    public ClientWarningPacket(String translationKey, List<String> args, List<Boolean> argIsTranslatable, int colorArgb) {
        this(translationKey, args, argIsTranslatable, colorArgb, NotificationCategory.ROUTINE_ACTION_BAR);
    }

    public ClientWarningPacket {
        translationKey = translationKey != null ? translationKey : "";
        args = args != null ? List.copyOf(args) : List.of();
        argIsTranslatable = argIsTranslatable != null ? List.copyOf(argIsTranslatable) : List.of();
        category = category != null ? category : NotificationCategory.ROUTINE_ACTION_BAR;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public Component resolveComponent() {
        if (this.translationKey.isEmpty()) {
            return Component.empty();
        }
        if (this.args.isEmpty()) {
            return Component.translatable(this.translationKey);
        }
        Object[] resolved = new Object[this.args.size()];
        for (int i = 0; i < this.args.size(); i++) {
            String raw = this.args.get(i);
            boolean translatable = i < this.argIsTranslatable.size() && Boolean.TRUE.equals(this.argIsTranslatable.get(i));
            resolved[i] = translatable ? Component.translatable(raw) : raw;
        }
        return Component.translatable(this.translationKey, resolved);
    }

    public static void encode(FriendlyByteBuf buf, ClientWarningPacket pkt) {
        buf.writeUtf(pkt.translationKey, 128);
        int count = Math.min(8, pkt.args.size());
        buf.writeVarInt(count);
        for (int i = 0; i < count; i++) {
            buf.writeUtf(pkt.args.get(i), 128);
            boolean isTrans = i < pkt.argIsTranslatable.size() && Boolean.TRUE.equals(pkt.argIsTranslatable.get(i));
            buf.writeBoolean(isTrans);
        }
        buf.writeInt(pkt.colorArgb);
        buf.writeByte(pkt.category.ordinal());
    }

    public static ClientWarningPacket decode(FriendlyByteBuf buf) {
        String key = buf.readUtf(128);
        int count = Math.max(0, Math.min(8, buf.readVarInt()));
        List<String> args = new ArrayList<>(count);
        List<Boolean> flags = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            args.add(buf.readUtf(128));
            flags.add(buf.readBoolean());
        }
        int color = buf.readInt();
        NotificationCategory category = NotificationCategory.fromOrdinal(buf.readUnsignedByte());
        return new ClientWarningPacket(key, args, flags, color, category);
    }
}
