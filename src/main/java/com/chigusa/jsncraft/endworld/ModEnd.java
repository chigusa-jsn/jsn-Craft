package com.chigusa.jsncraft.endworld;

import com.chigusa.jsncraft.cooking.ModCooking;
import com.chigusa.jsncraft.npc.ModEntities;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

import java.util.ArrayList;
import java.util.List;

/**
 * エンドの外側の島の新しい素材：虚銀（うつろぎん）の鉱石と、虚晶（うつろしょう）の結晶、光る虚ろ石（虚ろの泉の底）。
 * 5段目の進化素材は虚銀インゴット。島への生え方は data/jsn_craft/worldgen と neoforge/biome_modifier。
 */
public final class ModEnd {

    public static final List<DeferredItem<? extends Item>> TAB = new ArrayList<>();

    public static final DeferredBlock<DropExperienceBlock> UTSURO_ORE = block("utsuro_ore", () -> new DropExperienceBlock(UniformInt.of(2, 5),
            BlockBehaviour.Properties.of().mapColor(MapColor.SAND).strength(4.5F, 9F).requiresCorrectToolForDrops().sound(SoundType.STONE)));
    public static final DeferredBlock<Block> UTSURO_STONE = block("utsuro_stone", () -> new Block(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(3F, 9F).requiresCorrectToolForDrops().sound(SoundType.STONE).lightLevel(s -> 10)));
    public static final DeferredBlock<AmethystClusterBlock> UTSURO_CLUSTER = block("utsuro_cluster", () -> new AmethystClusterBlock(7.0F, 3.0F,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).forceSolidOn().noOcclusion().sound(SoundType.AMETHYST_CLUSTER)
                    .strength(1.5F).lightLevel(s -> 6).pushReaction(PushReaction.DESTROY)));

    public static final DeferredItem<Item> RAW_UTSURO = item("raw_utsuro", Rarity.UNCOMMON);
    public static final DeferredItem<Item> UTSURO_INGOT = item("utsuro_silver_ingot", Rarity.RARE);
    public static final DeferredItem<Item> UTSURO_SHARD = item("utsuro_shard", Rarity.UNCOMMON);
    /** 虚ろの涙（新しい敵が落とす）・常世の羽根（中ボスとボスが落とす） */
    public static final DeferredItem<Item> UTSURO_TEAR = item("utsuro_tear", Rarity.RARE);
    public static final DeferredItem<Item> TOKOYO_FEATHER = item("tokoyo_feather", Rarity.EPIC);

    /** 封印：近くにプレイヤーが来ると、一度だけ中ボス・ボスが現れる（建物の中に置く。こわせない） */
    public static final DeferredBlock<EndSealBlock> SEAL = ModCooking.BLOCKS.register("end_seal", () -> new EndSealBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(-1F, 3600000F).noLootTable().lightLevel(s -> 12)));
    public static final java.util.function.Supplier<net.minecraft.world.level.block.entity.BlockEntityType<EndSealBlockEntity>> SEAL_BE =
            ModCooking.BLOCK_ENTITIES.register("end_seal", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(EndSealBlockEntity::new, SEAL.get()).build(null));

    private static <B extends Block> DeferredBlock<B> block(String name, java.util.function.Supplier<B> sup) {
        DeferredBlock<B> b = ModCooking.BLOCKS.register(name, sup);
        DeferredItem<BlockItem> i = ModEntities.ITEMS.registerSimpleBlockItem(b);
        TAB.add(i);
        return b;
    }

    private static DeferredItem<Item> item(String name, Rarity r) {
        DeferredItem<Item> i = ModEntities.ITEMS.registerSimpleItem(name, new Item.Properties().rarity(r));
        TAB.add(i);
        return i;
    }

    public static void init() {}

    private ModEnd() {}
}
