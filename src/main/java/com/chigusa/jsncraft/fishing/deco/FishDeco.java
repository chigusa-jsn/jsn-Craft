package com.chigusa.jsncraft.fishing.deco;

import com.chigusa.jsncraft.cooking.ModCooking;
import com.chigusa.jsncraft.npc.ModEntities;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

import java.util.function.Supplier;

/** 魚を飾る：水槽と魚拓 */
public final class FishDeco {
    public static final DeferredBlock<AquariumBlock> AQUARIUM = ModCooking.BLOCKS.register("aquarium",
            () -> new AquariumBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.GLASS).lightLevel(s -> 4)));
    public static final DeferredItem<BlockItem> AQUARIUM_ITEM = ModEntities.ITEMS.registerSimpleBlockItem(AQUARIUM);
    public static final Supplier<BlockEntityType<AquariumBlockEntity>> AQUARIUM_BE = ModCooking.BLOCK_ENTITIES.register("aquarium",
            () -> BlockEntityType.Builder.of(AquariumBlockEntity::new, AQUARIUM.get()).build(null));

    public static final DeferredBlock<GyotakuBlock> GYOTAKU = ModCooking.BLOCKS.register("gyotaku",
            () -> new GyotakuBlock(BlockBehaviour.Properties.of().strength(0.3F).sound(SoundType.WOOL).noCollission().noOcclusion()));
    public static final DeferredItem<GyotakuItem> GYOTAKU_ITEM = ModEntities.ITEMS.register("gyotaku", () -> new GyotakuItem(new Item.Properties().stacksTo(16)));
    public static final Supplier<BlockEntityType<GyotakuBlockEntity>> GYOTAKU_BE = ModCooking.BLOCK_ENTITIES.register("gyotaku",
            () -> BlockEntityType.Builder.of(GyotakuBlockEntity::new, GYOTAKU.get()).build(null));
    public static final DeferredItem<GyotakuPaperItem> PAPER = ModEntities.ITEMS.register("gyotaku_paper", () -> new GyotakuPaperItem(new Item.Properties()));

    public static void init() {}

    private FishDeco() {}
}
