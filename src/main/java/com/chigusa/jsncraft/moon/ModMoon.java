package com.chigusa.jsncraft.moon;

import com.chigusa.jsncraft.JsnCraft;
import com.chigusa.jsncraft.npc.ModEntities;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * 月（新ディメンション）：ブロック・地形の機能・ディメンションの名前。
 * 「ずっと残る月」は jsn_craft:moon。資源ワールドとしてコピーされた月にも効くように、
 * 月らしさ（低重力・空）は「月の種類」（dimension_type jsn_craft:moon）で判定する。
 */
public final class ModMoon {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(JsnCraft.MODID);
    public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, JsnCraft.MODID);

    public static final ResourceKey<Level> MOON = ResourceKey.create(Registries.DIMENSION, JsnCraft.id("moon"));
    public static final ResourceKey<DimensionType> MOON_TYPE = ResourceKey.create(Registries.DIMENSION_TYPE, JsnCraft.id("moon"));

    /** クリエイティブタブに並べる順 */
    public static final List<DeferredItem<BlockItem>> ITEMS = new ArrayList<>();

    private static BlockBehaviour.Properties rock(MapColor c) {
        return BlockBehaviour.Properties.of().mapColor(c).strength(1.5F, 6F).requiresCorrectToolForDrops().sound(SoundType.STONE);
    }

    private static BlockBehaviour.Properties dust(MapColor c) {
        return BlockBehaviour.Properties.of().mapColor(c).strength(0.5F).sound(SoundType.SAND);
    }

    public static final DeferredBlock<Block> REGOLITH = block("moon_regolith", () -> new Block(dust(MapColor.COLOR_LIGHT_GRAY)));
    public static final DeferredBlock<Block> DARK_REGOLITH = block("moon_dark_regolith", () -> new Block(dust(MapColor.COLOR_GRAY)));
    public static final DeferredBlock<Block> ROCK = block("moon_rock", () -> new Block(rock(MapColor.QUARTZ)));
    public static final DeferredBlock<Block> POLISHED_ROCK = block("polished_moon_rock", () -> new Block(rock(MapColor.QUARTZ)));
    public static final DeferredBlock<Block> ROCK_BRICKS = block("moon_rock_bricks", () -> new Block(rock(MapColor.QUARTZ)));
    public static final DeferredBlock<StairBlock> ROCK_BRICK_STAIRS = block("moon_rock_brick_stairs",
            () -> new StairBlock(ModMoon.ROCK_BRICKS.get().defaultBlockState(), rock(MapColor.QUARTZ)));
    public static final DeferredBlock<SlabBlock> ROCK_BRICK_SLAB = block("moon_rock_brick_slab", () -> new SlabBlock(rock(MapColor.QUARTZ)));
    public static final DeferredBlock<Block> BASALT = block("moon_basalt", () -> new Block(rock(MapColor.COLOR_BLACK).strength(2F, 6F)));
    public static final DeferredBlock<Block> MOONLIGHT_STONE = block("moonlight_stone",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).strength(0.5F).sound(SoundType.GLASS).lightLevel(s -> 15)));
    public static final DeferredBlock<Block> METEORITE = block("meteorite", () -> new Block(rock(MapColor.TERRACOTTA_BLACK).strength(3F, 9F).sound(SoundType.ANCIENT_DEBRIS)));

    public static final DeferredHolder<Feature<?>, CraterFeature> CRATER = FEATURES.register("crater", () -> new CraterFeature(NoneFeatureConfiguration.CODEC));

    private static <B extends Block> DeferredBlock<B> block(String name, Supplier<B> sup) {
        DeferredBlock<B> b = BLOCKS.register(name, sup);
        ITEMS.add(ModEntities.ITEMS.registerSimpleBlockItem(b));
        return b;
    }

    /** 月の種類のディメンションか（ずっと残る月・資源の月のどちらでも true） */
    public static boolean isMoon(Level level) {
        return level.dimensionTypeRegistration().is(MOON_TYPE);
    }

    /** 空の地球の満ち欠け（0＝満地球 … 4＝新地球）。8日でひと回り */
    public static int earthPhase(Level level) {
        return (int) ((level.getGameTime() / 24000L) % 8L);
    }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        FEATURES.register(bus);
    }

    private ModMoon() {}
}
