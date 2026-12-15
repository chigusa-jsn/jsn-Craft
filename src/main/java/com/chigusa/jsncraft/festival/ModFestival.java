package com.chigusa.jsncraft.festival;

import com.chigusa.jsncraft.casino.CasinoGame;
import com.chigusa.jsncraft.cooking.ModCooking;
import com.chigusa.jsncraft.npc.ModEntities;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

import java.util.List;
import java.util.function.Supplier;

/** 縁日：遊び屋台4つと、景品の金魚の袋・水ヨーヨー */
public final class ModFestival {
    private static BlockBehaviour.Properties wood() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2F).sound(SoundType.WOOD).noOcclusion();
    }

    private static DeferredBlock<FestivalBlock> game(String id, CasinoGame g) {
        DeferredBlock<FestivalBlock> b = ModCooking.BLOCKS.register(id, () -> new FestivalBlock(wood(), g));
        ModEntities.ITEMS.registerSimpleBlockItem(b);
        return b;
    }

    public static final DeferredBlock<FestivalBlock> GOLDFISH = game("goldfish_scooping", CasinoGame.GOLDFISH);
    public static final DeferredBlock<FestivalBlock> SHOOTING = game("shooting_gallery", CasinoGame.SHOOTING);
    public static final DeferredBlock<FestivalBlock> RINGTOSS = game("ring_toss", CasinoGame.RINGTOSS);
    public static final DeferredBlock<FestivalBlock> YOYO = game("yoyo_fishing", CasinoGame.YOYO);
    public static final Supplier<BlockEntityType<FestivalBlockEntity>> BE = ModCooking.BLOCK_ENTITIES.register("festival_game",
            () -> BlockEntityType.Builder.of(FestivalBlockEntity::new, GOLDFISH.get(), SHOOTING.get(), RINGTOSS.get(), YOYO.get()).build(null));

    /** 金魚の袋（飾れる）：赤・黒（出目金）・金（めずらしい） */
    private static DeferredBlock<GoldfishBagBlock> bag(String id) {
        DeferredBlock<GoldfishBagBlock> b = ModCooking.BLOCKS.register(id, () -> new GoldfishBagBlock(
                BlockBehaviour.Properties.of().mapColor(MapColor.WATER).strength(0.2F).sound(SoundType.WOOL).noOcclusion().instabreak()));
        return b;
    }

    public static final DeferredBlock<GoldfishBagBlock> BAG_RED = bag("goldfish_bag_red"), BAG_BLACK = bag("goldfish_bag_black"), BAG_GOLD = bag("goldfish_bag_gold");
    public static final DeferredItem<BlockItem> BAG_RED_ITEM = ModEntities.ITEMS.registerSimpleBlockItem(BAG_RED),
            BAG_BLACK_ITEM = ModEntities.ITEMS.registerSimpleBlockItem(BAG_BLACK), BAG_GOLD_ITEM = ModEntities.ITEMS.registerSimpleBlockItem(BAG_GOLD);
    public static final List<DeferredItem<Item>> YOYOS = List.of(ModEntities.ITEMS.registerSimpleItem("water_yoyo_red"), ModEntities.ITEMS.registerSimpleItem("water_yoyo_blue"),
            ModEntities.ITEMS.registerSimpleItem("water_yoyo_yellow"), ModEntities.ITEMS.registerSimpleItem("water_yoyo_green"));

    static Item goldfish(int kind) {
        return (kind == 2 ? BAG_GOLD_ITEM : kind == 1 ? BAG_BLACK_ITEM : BAG_RED_ITEM).get();
    }

    static Item yoyo(int i) {
        return YOYOS.get(i % YOYOS.size()).get();
    }

    public static List<Block> games() {
        return List.of(GOLDFISH.get(), SHOOTING.get(), RINGTOSS.get(), YOYO.get());
    }

    public static void init() {}

    private ModFestival() {}
}
