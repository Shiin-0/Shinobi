package com.hamzazengin.shinobi.loot;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Data-driven Global Loot Modifier for injecting Naruto Mod items and jutsu scrolls
 * into target loot tables with configurable drop chance and stack count range.
 */
public class AddShinobiLootModifier extends LootModifier {

    public static final MapCodec<AddShinobiLootModifier> CODEC = RecordCodecBuilder.mapCodec(inst ->
            LootModifier.codecStart(inst).and(inst.group(
                    Identifier.CODEC.listOf().optionalFieldOf("target_loot_tables", List.of()).forGetter(e -> e.targetLootTables),
                    BuiltInRegistries.ITEM.byNameCodec().fieldOf("item").forGetter(e -> e.item),
                    Codec.floatRange(0.0F, 1.0F).fieldOf("chance").forGetter(e -> e.chance),
                    Codec.intRange(1, 64).optionalFieldOf("min_count", 1).forGetter(e -> e.minCount),
                    Codec.intRange(1, 64).optionalFieldOf("max_count", 1).forGetter(e -> e.maxCount)
            )).apply(inst, AddShinobiLootModifier::new)
    );

    private final List<Identifier> targetLootTables;
    private final Set<Identifier> targetLootTableSet;
    private final Item item;
    private final float chance;
    private final int minCount;
    private final int maxCount;

    public AddShinobiLootModifier(Optional<Holder<LootItemCondition>> conditions, int priority,
                                 List<Identifier> targetLootTables, Item item, float chance,
                                 int minCount, int maxCount) {
        super(conditions, priority);
        this.targetLootTables = targetLootTables;
        this.targetLootTableSet = Set.copyOf(targetLootTables);
        this.item = item;
        this.chance = chance;
        this.minCount = minCount;
        this.maxCount = Math.max(minCount, maxCount);
    }

    @Override
    public MapCodec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> generatedLoot, LootContext context) {
        if (!targetLootTableSet.isEmpty() && !targetLootTableSet.contains(context.getQueriedLootTableId())) {
            return generatedLoot;
        }

        if (chance >= 1.0F || context.getRandom().nextFloat() < chance) {
            int rawCount = minCount >= maxCount
                    ? minCount
                    : Mth.nextInt(context.getRandom(), minCount, maxCount);
            int maxStack = Math.max(1, item.getDefaultMaxStackSize());
            int count = Math.min(rawCount, maxStack);
            generatedLoot.add(new ItemStack(item, count));
        }

        return generatedLoot;
    }
}
