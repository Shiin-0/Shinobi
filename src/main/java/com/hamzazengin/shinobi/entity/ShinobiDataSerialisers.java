package com.hamzazengin.shinobi.entity;

import com.hamzazengin.shinobi.ShinobiMod;
import com.hamzazengin.shinobi.util.StateUtils;
import net.minecraft.core.Direction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.syncher.EntityDataSerializer;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Registers custom {@link EntityDataSerializer} entries for syncing block attachment faces
 * and horizontal directions on entities such as paper bombs.
 */
public class ShinobiDataSerialisers {

    private static final DeferredRegister<EntityDataSerializer<?>> ENTITY_DATA_SERIALIZERS =
            DeferredRegister.create(NeoForgeRegistries.Keys.ENTITY_DATA_SERIALIZERS, ShinobiMod.MOD_ID);

    public static final EntityDataSerializer<AttachFace> ATTACH_FACE =
            EntityDataSerializer.forValueType(StreamCodec.<RegistryFriendlyByteBuf, AttachFace>of(
                    (buf, face) -> buf.writeByte(StateUtils.faceToByte(face)),
                    buf -> StateUtils.byteToFace(buf.readByte())
            ));

    public static final EntityDataSerializer<Direction> BLOCK_DIRECTION =
            EntityDataSerializer.forValueType(StreamCodec.<RegistryFriendlyByteBuf, Direction>of(
                    (buf, dir) -> buf.writeByte(dir != null ? dir.get2DDataValue() : Direction.NORTH.get2DDataValue()),
                    buf -> Direction.from2DDataValue(buf.readByte())
            ));

    public static final DeferredHolder<EntityDataSerializer<?>, EntityDataSerializer<AttachFace>> ATTACH_FACE_ENTRY =
            ENTITY_DATA_SERIALIZERS.register("attach_face", () -> ATTACH_FACE);

    public static final DeferredHolder<EntityDataSerializer<?>, EntityDataSerializer<Direction>> BLOCK_DIRECTION_ENTRY =
            ENTITY_DATA_SERIALIZERS.register("block_direction", () -> BLOCK_DIRECTION);

    public static void register(IEventBus eventBus) {
        ENTITY_DATA_SERIALIZERS.register(eventBus);
    }
}
