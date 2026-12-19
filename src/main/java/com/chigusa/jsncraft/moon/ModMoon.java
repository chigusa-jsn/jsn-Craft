package com.chigusa.jsncraft.moon;

import com.chigusa.jsncraft.JsnCraft;
import com.chigusa.jsncraft.npc.ModEntities;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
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

    // ---- 鉱石（第3段階） ----
    public static final DeferredBlock<Block> GEPPAKU_ORE = block("geppaku_ore", () -> new Block(rock(MapColor.QUARTZ).strength(3F, 6F)));
    public static final DeferredBlock<Block> FULL_MOON_VEIN = block("full_moon_vein", () -> new Block(rock(MapColor.QUARTZ).strength(3F, 6F).lightLevel(s -> 3)));
    public static final DeferredBlock<Block> SILENCE_ORE = block("silence_crystal_ore", () -> new Block(rock(MapColor.COLOR_BLACK).strength(3.5F, 6F)));
    public static final DeferredBlock<Block> CRESCENT_ROCK = block("crescent_rock", () -> new Block(rock(MapColor.QUARTZ).strength(2F, 6F)));

    // ---- 素材 ----
    /** クリエイティブタブ用：素材の並び */
    public static final List<DeferredItem<Item>> MATERIALS = new ArrayList<>();
    public static final DeferredItem<Item> SILVER_SAND = item("silver_sand", Rarity.COMMON);
    public static final DeferredItem<Item> MOON_SILVER_GRAIN = item("moon_silver_grain", Rarity.COMMON);
    public static final DeferredItem<Item> GEPPAKU_STONE = item("geppaku_stone", Rarity.COMMON);
    public static final DeferredItem<Item> FULL_MOON_ORE = item("full_moon_ore", Rarity.COMMON);
    public static final DeferredItem<Item> CRESCENT_SHARD = item("crescent_shard", Rarity.UNCOMMON);
    public static final DeferredItem<Item> SILENCE_CRYSTAL = item("silence_crystal", Rarity.UNCOMMON);
    /** お金：ネザライトコインの上（ライトマンのコイン表 MasterCoinList.json に入れて使う）。月銀＝100万円、星銀＝1,000万円 */
    public static final DeferredItem<Item> COIN_MOON_SILVER = item("coin_moon_silver", Rarity.RARE);
    public static final DeferredItem<Item> COIN_STAR_SILVER = item("coin_star_silver", Rarity.EPIC);
    public static final DeferredItem<Item> STAR_FRAGMENT = item("star_fragment", Rarity.UNCOMMON);
    public static final DeferredItem<Item> METEORIC_IRON = item("meteoric_iron", Rarity.UNCOMMON);
    public static final DeferredItem<Item> MOONLIGHT_DROP = item("moonlight_drop", Rarity.UNCOMMON);
    public static final DeferredItem<Item> ETERNAL_DEW = item("eternal_dew", Rarity.RARE);
    public static final DeferredItem<Item> MOON_CRYSTAL = item("moon_crystal", Rarity.RARE);
    public static final DeferredItem<Item> STAR_CRYSTAL = item("star_crystal", Rarity.RARE);
    public static final DeferredItem<Item> STARDUST_CRYSTAL = item("stardust_crystal", Rarity.RARE);
    public static final DeferredItem<Item> MOON_CORE = item("moon_core", Rarity.RARE);
    public static final DeferredItem<Item> STAR_CORE = item("star_core", Rarity.EPIC);

    private static DeferredItem<Item> item(String name, Rarity r) {
        DeferredItem<Item> i = ModEntities.ITEMS.registerSimpleItem(name, new Item.Properties().rarity(r));
        MATERIALS.add(i);
        return i;
    }

    // ---- 洞窟と植物（第4段階） ----
    private static BlockBehaviour.Properties plant() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).noCollission().instabreak().sound(SoundType.GRASS).offsetType(BlockBehaviour.OffsetType.XZ).pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY);
    }

    private static BlockBehaviour.Properties budProps(MapColor c, int light, SoundType snd) {
        return BlockBehaviour.Properties.of().mapColor(c).noOcclusion().strength(1.5F).sound(snd).lightLevel(s -> light).pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY);
    }

    public static final DeferredBlock<MoonPlants.WildGrass> WILD_GRASS = block("wild_moonlight_grass",
            () -> new MoonPlants.WildGrass(plant().lightLevel(s -> s.getValue(MoonPlants.WildGrass.DEW) ? 7 : 2)));

    // 永夜の霜（月の氷に育つ。月の暗い所だけ）
    public static final DeferredBlock<net.minecraft.world.level.block.AmethystClusterBlock> FROST_S = block("small_eternal_frost_bud", () -> MoonPlants.bud(0, budProps(MapColor.ICE, 1, SoundType.SMALL_AMETHYST_BUD)));
    public static final DeferredBlock<net.minecraft.world.level.block.AmethystClusterBlock> FROST_M = block("medium_eternal_frost_bud", () -> MoonPlants.bud(1, budProps(MapColor.ICE, 2, SoundType.MEDIUM_AMETHYST_BUD)));
    public static final DeferredBlock<net.minecraft.world.level.block.AmethystClusterBlock> FROST_L = block("large_eternal_frost_bud", () -> MoonPlants.bud(2, budProps(MapColor.ICE, 4, SoundType.LARGE_AMETHYST_BUD)));
    public static final DeferredBlock<net.minecraft.world.level.block.AmethystClusterBlock> FROST_C = block("eternal_frost_cluster", () -> MoonPlants.bud(3, budProps(MapColor.ICE, 5, SoundType.AMETHYST_CLUSTER)));
    public static final DeferredBlock<MoonPlants.Budding> MOON_ICE = block("moon_ice", () -> new MoonPlants.Budding(
            BlockBehaviour.Properties.of().mapColor(MapColor.ICE).strength(0.8F).friction(0.98F).sound(SoundType.GLASS).randomTicks(), true,
            FROST_S, FROST_M, FROST_L, FROST_C));

    // 月のクリスタル（月の晶洞）
    public static final DeferredBlock<net.minecraft.world.level.block.AmethystClusterBlock> CRYSTAL_S = block("small_moon_crystal_bud", () -> MoonPlants.bud(0, budProps(MapColor.QUARTZ, 1, SoundType.SMALL_AMETHYST_BUD)));
    public static final DeferredBlock<net.minecraft.world.level.block.AmethystClusterBlock> CRYSTAL_M = block("medium_moon_crystal_bud", () -> MoonPlants.bud(1, budProps(MapColor.QUARTZ, 2, SoundType.MEDIUM_AMETHYST_BUD)));
    public static final DeferredBlock<net.minecraft.world.level.block.AmethystClusterBlock> CRYSTAL_L = block("large_moon_crystal_bud", () -> MoonPlants.bud(2, budProps(MapColor.QUARTZ, 4, SoundType.LARGE_AMETHYST_BUD)));
    public static final DeferredBlock<net.minecraft.world.level.block.AmethystClusterBlock> CRYSTAL_C = block("moon_crystal_cluster", () -> MoonPlants.bud(3, budProps(MapColor.QUARTZ, 5, SoundType.AMETHYST_CLUSTER)));
    public static final DeferredBlock<Block> CRYSTAL_BLOCK = block("moon_crystal_block", () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).strength(1.5F).sound(SoundType.AMETHYST).requiresCorrectToolForDrops()));
    public static final DeferredBlock<MoonPlants.Budding> BUDDING_CRYSTAL = block("budding_moon_crystal", () -> new MoonPlants.Budding(
            BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).strength(1.5F).sound(SoundType.AMETHYST).randomTicks().requiresCorrectToolForDrops()
                    .pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY), false,
            CRYSTAL_S, CRYSTAL_M, CRYSTAL_L, CRYSTAL_C));

    // 月の桂（木材一式）
    public static final net.minecraft.world.level.block.grower.TreeGrower KATSURA_GROWER = new net.minecraft.world.level.block.grower.TreeGrower("jsn_craft_moon_katsura",
            java.util.Optional.empty(), java.util.Optional.of(ResourceKey.create(Registries.CONFIGURED_FEATURE, JsnCraft.id("moon_katsura"))), java.util.Optional.empty());
    private static BlockBehaviour.Properties wood() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(2F, 3F).sound(SoundType.WOOD).ignitedByLava();
    }
    public static final DeferredBlock<net.minecraft.world.level.block.RotatedPillarBlock> KATSURA_LOG = block("moon_katsura_log", () -> new net.minecraft.world.level.block.RotatedPillarBlock(wood()));
    public static final DeferredBlock<Block> KATSURA_PLANKS = block("moon_katsura_planks", () -> new Block(wood()));
    public static final DeferredBlock<StairBlock> KATSURA_STAIRS = block("moon_katsura_stairs", () -> new StairBlock(ModMoon.KATSURA_PLANKS.get().defaultBlockState(), wood()));
    public static final DeferredBlock<SlabBlock> KATSURA_SLAB = block("moon_katsura_slab", () -> new SlabBlock(wood()));
    public static final DeferredBlock<net.minecraft.world.level.block.FenceBlock> KATSURA_FENCE = block("moon_katsura_fence", () -> new net.minecraft.world.level.block.FenceBlock(wood()));
    public static final DeferredBlock<net.minecraft.world.level.block.FenceGateBlock> KATSURA_GATE = block("moon_katsura_fence_gate",
            () -> new net.minecraft.world.level.block.FenceGateBlock(net.minecraft.world.level.block.state.properties.WoodType.OAK, wood()));
    public static final DeferredBlock<net.minecraft.world.level.block.LeavesBlock> KATSURA_LEAVES = block("moon_katsura_leaves", () -> new net.minecraft.world.level.block.LeavesBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(0.2F).randomTicks().sound(SoundType.GRASS).noOcclusion().lightLevel(s -> 4)
                    .isValidSpawn((s, l, p, e) -> false).isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false).ignitedByLava()
                    .pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY).isRedstoneConductor((s, l, p) -> false)));
    public static final DeferredBlock<MoonPlants.Sapling> KATSURA_SAPLING = block("moon_katsura_sapling",
            () -> new MoonPlants.Sapling(KATSURA_GROWER, plant().randomTicks().offsetType(BlockBehaviour.OffsetType.NONE)));

    // 月光の竹・光る竹・筍
    private static BlockBehaviour.Properties bambooProps(int light) {
        return BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(1F).sound(SoundType.BAMBOO).noOcclusion().randomTicks().lightLevel(s -> light)
                .pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY);
    }
    public static final DeferredBlock<MoonPlants.Bamboo> MOON_BAMBOO = block("moon_bamboo", () -> new MoonPlants.Bamboo(bambooProps(0)));
    public static final DeferredBlock<MoonPlants.Bamboo> SHINING_BAMBOO = block("shining_moon_bamboo", () -> new MoonPlants.Bamboo(bambooProps(12)));
    public static final DeferredBlock<MoonPlants.Shoot> BAMBOO_SHOOT = BLOCKS.register("moon_bamboo_shoot", () -> new MoonPlants.Shoot(plant().randomTicks().offsetType(BlockBehaviour.OffsetType.NONE)));
    public static final DeferredItem<Item> BAMBOO_SHOOT_ITEM = food("moon_bamboo_shoot", BAMBOO_SHOOT, 3, 0.3F);

    // きのこ
    public static final DeferredBlock<MoonPlants.Mushroom> MOON_MUSHROOM = block("moon_mushroom", () -> new MoonPlants.Mushroom(plant().lightLevel(s -> 3).offsetType(BlockBehaviour.OffsetType.NONE)));
    public static final DeferredBlock<MoonPlants.Mushroom> STAR_MUSHROOM = block("star_mushroom", () -> new MoonPlants.Mushroom(plant().lightLevel(s -> 6).offsetType(BlockBehaviour.OffsetType.NONE)));

    // 作物（種はブロック、実はアイテム）
    private static BlockBehaviour.Properties crop() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).noCollission().randomTicks().instabreak().sound(SoundType.CROP).pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY);
    }
    public static final DeferredBlock<MoonPlants.Crop> RICE_CROP = BLOCKS.register("shiratama_rice_crop", () -> new MoonPlants.Crop(crop(), ModMoon.RICE_SEEDS));
    public static final DeferredBlock<MoonPlants.Crop> POTATO_CROP = BLOCKS.register("star_potato_crop", () -> new MoonPlants.Crop(crop(), ModMoon.STAR_POTATO));
    public static final DeferredBlock<MoonPlants.Crop> MELON_CROP = BLOCKS.register("moon_melon_crop", () -> new MoonPlants.Crop(crop(), ModMoon.MELON_SEEDS));
    public static final DeferredBlock<MoonPlants.Crop> FULLMOON_CROP = BLOCKS.register("full_moon_grass_crop", () -> new MoonPlants.Crop(crop(), ModMoon.FULLMOON_SEEDS));
    public static final DeferredItem<Item> RICE_SEEDS = seeds("shiratama_rice_seeds", RICE_CROP, null);
    public static final DeferredItem<Item> STAR_POTATO = seeds("star_potato", POTATO_CROP, new net.minecraft.world.food.FoodProperties.Builder().nutrition(2).saturationModifier(0.3F).build());
    public static final DeferredItem<Item> MELON_SEEDS = seeds("moon_melon_seeds", MELON_CROP, null);
    public static final DeferredItem<Item> FULLMOON_SEEDS = seeds("full_moon_grass_seeds", FULLMOON_CROP, null);

    private static DeferredItem<Item> seeds(String name, DeferredBlock<? extends Block> crop, net.minecraft.world.food.FoodProperties food) {
        Item.Properties p = new Item.Properties();
        if (food != null) p.food(food);
        DeferredItem<Item> i = ModEntities.ITEMS.register(name, () -> new net.minecraft.world.item.ItemNameBlockItem(crop.get(), p));
        MATERIALS.add(i);
        return i;
    }

    private static DeferredItem<Item> food(String name, DeferredBlock<? extends Block> block, int n, float sat) {
        DeferredItem<Item> i = ModEntities.ITEMS.register(name, () -> new net.minecraft.world.item.ItemNameBlockItem(block.get(),
                new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(n).saturationModifier(sat).build())));
        MATERIALS.add(i);
        return i;
    }

    private static DeferredItem<Item> foodItem(String name, int n, float sat, Rarity r) {
        DeferredItem<Item> i = ModEntities.ITEMS.registerSimpleItem(name, new Item.Properties().rarity(r)
                .food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(n).saturationModifier(sat).build()));
        MATERIALS.add(i);
        return i;
    }

    public static final DeferredItem<Item> SHIRATAMA_RICE = item("shiratama_rice", Rarity.COMMON);
    public static final DeferredItem<Item> SHIRATAMA_FLOUR = item("shiratama_flour", Rarity.COMMON);
    public static final DeferredItem<Item> MOON_MELON = foodItem("moon_melon", 4, 0.5F, Rarity.COMMON);
    public static final DeferredItem<Item> FULL_MOON_GRASS = item("full_moon_grass", Rarity.UNCOMMON);
    public static final DeferredItem<Item> MOON_APPLE = foodItem("moon_apple", 5, 0.6F, Rarity.UNCOMMON);
    public static final DeferredItem<Item> MOON_LIGHT_ORB = item("moon_light_orb", Rarity.EPIC);
    public static final DeferredItem<Item> MOON_BONE_MEAL = special("moon_bone_meal", () -> new MoonItems.MoonMeal(new Item.Properties()));
    public static final DeferredItem<Item> MOON_FISH_MEAL = special("moon_fish_meal", () -> new MoonItems.MoonMeal(new Item.Properties()));
    public static final DeferredItem<Item> HELIUM_CRYSTAL = special("helium_crystal", () -> new MoonItems.Helium(new Item.Properties().rarity(Rarity.UNCOMMON)));

    private static DeferredItem<Item> special(String name, Supplier<Item> sup) {
        DeferredItem<Item> i = ModEntities.ITEMS.register(name, sup);
        MATERIALS.add(i);
        return i;
    }

    public static final DeferredHolder<Feature<?>, MoonDecorFeature> MOONLIGHT_CEILING = FEATURES.register("moonlight_ceiling", () -> new MoonDecorFeature(NoneFeatureConfiguration.CODEC, 0));
    public static final DeferredHolder<Feature<?>, MoonDecorFeature> MUSHROOM_FLOOR = FEATURES.register("moon_mushroom_floor", () -> new MoonDecorFeature(NoneFeatureConfiguration.CODEC, 1));
    public static final DeferredHolder<Feature<?>, MoonDecorFeature> BAMBOO_GROVE = FEATURES.register("moon_bamboo_grove", () -> new MoonDecorFeature(NoneFeatureConfiguration.CODEC, 2));

    public static final DeferredHolder<Feature<?>, CavernFeature> CRYSTAL_CAVERN = FEATURES.register("moon_crystal_cavern", () -> new CavernFeature(NoneFeatureConfiguration.CODEC, 0));
    public static final DeferredHolder<Feature<?>, CavernFeature> FROST_CAVERN = FEATURES.register("moon_frost_cavern", () -> new CavernFeature(NoneFeatureConfiguration.CODEC, 1));
    public static final DeferredHolder<Feature<?>, CraterFeature> CRATER = FEATURES.register("crater", () -> new CraterFeature(NoneFeatureConfiguration.CODEC));

    // ---- 氷の湖（クレーターの底。霜の芽は生えない） ----
    public static final DeferredBlock<Block> LAKE_ICE = block("moon_lake_ice", () -> new Block(BlockBehaviour.Properties.of()
            .mapColor(MapColor.ICE).strength(0.6F).friction(0.98F).sound(SoundType.GLASS)));

    // ---- ボスのごほうびの飾り（5-C） ----
    private static BlockBehaviour.Properties decor(SoundType snd, int light) {
        return BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).strength(1.0F).sound(snd).noOcclusion().lightLevel(st -> light);
    }

    public static final DeferredBlock<MoonDecorBlock> MORTAR_DECOR = block("moon_mortar_decor",
            () -> new MoonDecorBlock(decor(SoundType.WOOD, 0), Block.box(2, 0, 2, 14, 14, 14), false));
    public static final DeferredBlock<MoonDecorBlock> RABBIT_STATUE = block("moon_rabbit_statue",
            () -> new MoonDecorBlock(decor(SoundType.CALCITE, 0), Block.box(4, 0, 3, 12, 14, 13), false));
    public static final DeferredBlock<MoonDecorBlock> FOLDING_SCREEN = block("moon_folding_screen",
            () -> new MoonDecorBlock(decor(SoundType.WOOD, 0), Block.box(0, 0, 0, 16, 16, 16), true));
    public static final DeferredBlock<MoonDecorBlock> BAMBOO_LANTERN = block("moon_bamboo_lantern",
            () -> new MoonDecorBlock(decor(SoundType.BAMBOO, 14), Block.box(3.5, 0, 3.5, 12.5, 15, 12.5), false));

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
        com.chigusa.jsncraft.moon.city.ModMoonCity.register(bus);
        MoonWard.init();                                              // 月の結界灯
        MoonJobItems.init();                                          // 職業の月の道具（ブロックもここで BLOCKS に足す）   // 月の都（ブロックもここで BLOCKS に足す）
        BLOCKS.register(bus);
        FEATURES.register(bus);
    }

    private ModMoon() {}
}
