package com.chigusa.jsncraft.down;

import com.chigusa.jsncraft.cooking.ModCooking;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;

import java.util.function.Supplier;

/** 墓（死んだ場所にできる。持ち物が入っている） */
public final class ModGraves {
    public static final DeferredBlock<GraveBlock> GRAVE = ModCooking.BLOCKS.register("grave", () -> new GraveBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(1.5F, 3600000F).sound(SoundType.STONE)
                    .noOcclusion().pushReaction(PushReaction.BLOCK).noLootTable()));
    public static final Supplier<BlockEntityType<GraveBlockEntity>> GRAVE_BE = ModCooking.BLOCK_ENTITIES.register("grave",
            () -> BlockEntityType.Builder.of(GraveBlockEntity::new, GRAVE.get()).build(null));

    public static void init() {}

    private ModGraves() {}
}
