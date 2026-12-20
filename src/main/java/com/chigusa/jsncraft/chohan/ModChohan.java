package com.chigusa.jsncraft.chohan;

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

/** 丁半博打の盆茣蓙（みんなで囲む台） */
public final class ModChohan {
    public static final DeferredBlock<ChohanTableBlock> TABLE = ModCooking.BLOCKS.register("chohan_table", () -> new ChohanTableBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2F).sound(SoundType.WOOD).noOcclusion()));
    public static final DeferredItem<BlockItem> TABLE_ITEM = ModEntities.ITEMS.registerSimpleBlockItem(TABLE);
    public static final Supplier<BlockEntityType<ChohanTableBlockEntity>> TABLE_BE = ModCooking.BLOCK_ENTITIES.register(
            "chohan_table", () -> BlockEntityType.Builder.of(ChohanTableBlockEntity::new, TABLE.get()).build(null));

    public static void init() {}

    private ModChohan() {}
}
