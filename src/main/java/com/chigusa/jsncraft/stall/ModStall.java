package com.chigusa.jsncraft.stall;

import com.chigusa.jsncraft.cooking.ModCooking;
import com.chigusa.jsncraft.npc.ModEntities;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

import java.util.function.Supplier;

/** 露店（帳場と看板）の登録 */
public final class ModStall {
    private static BlockBehaviour.Properties wood() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2F).sound(SoundType.WOOD).noOcclusion();
    }

    public static final DeferredBlock<StallBlock> COUNTER_SMALL = ModCooking.BLOCKS.register("stall_counter", () -> new StallBlock(wood(), 9));
    public static final DeferredBlock<StallBlock> COUNTER_LARGE = ModCooking.BLOCKS.register("stall_counter_large", () -> new StallBlock(wood(), 18));
    public static final DeferredBlock<StallSignBlock> SIGN = ModCooking.BLOCKS.register("stall_sign", () -> new StallSignBlock(wood()));
    public static final DeferredBlock<StallSignLargeBlock> SIGN_LARGE = ModCooking.BLOCKS.register("stall_sign_large", () -> new StallSignLargeBlock(wood()));
    public static final DeferredItem<BlockItem> COUNTER_SMALL_ITEM = ModEntities.ITEMS.registerSimpleBlockItem(COUNTER_SMALL);
    public static final DeferredItem<BlockItem> COUNTER_LARGE_ITEM = ModEntities.ITEMS.registerSimpleBlockItem(COUNTER_LARGE);
    public static final DeferredItem<BlockItem> SIGN_ITEM = ModEntities.ITEMS.registerSimpleBlockItem(SIGN);
    public static final DeferredItem<BlockItem> SIGN_LARGE_ITEM = ModEntities.ITEMS.registerSimpleBlockItem(SIGN_LARGE);
    public static final Supplier<BlockEntityType<StallBlockEntity>> COUNTER_BE = ModCooking.BLOCK_ENTITIES.register("stall_counter",
            () -> BlockEntityType.Builder.of(StallBlockEntity::new, COUNTER_SMALL.get(), COUNTER_LARGE.get()).build(null));
    public static final Supplier<BlockEntityType<StallSignBlockEntity>> SIGN_BE = ModCooking.BLOCK_ENTITIES.register("stall_sign",
            () -> BlockEntityType.Builder.of(StallSignBlockEntity::new, SIGN.get(), SIGN_LARGE.get()).build(null));

    public static void init() {}

    private ModStall() {}
}
