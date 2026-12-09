package com.chigusa.jsncraft.farming;

import com.chigusa.jsncraft.JsnCraft;
import com.chigusa.jsncraft.npc.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 新しい作物と食材アイテム。
 *  作物 … 種の形で3種類：produce（取れた物がそのまま種：米・玉ねぎ・大豆・大麦）
 *                       seeds（別に種がある：トマト・キャベツ・唐辛子・ホップ）
 *                       sapling（苗を植える果樹：ブドウ・レモン・梅・茶・コーヒー）
 *  加工食材 … 調理台で作る（ごはん・小麦粉・塩・味噌・醤油など）
 */
public final class ModCrops {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(JsnCraft.MODID);

    /** 名前, 種の形, 満腹度, 満腹度の持ち（0 なら食べられない）, 土（null は畑）, 育ちにくさ, 種の名前（null はふつう） */
    private record Crop(String name, String kind, int nutrition, float saturation, SoilCropBlock.Soil soil, int slow, String seedName) {
        Crop(String name, String kind, int nutrition, float saturation) {
            this(name, kind, nutrition, saturation, null, 0, null);
        }
    }

    private static final Crop[] CROPS = {
            new Crop("rice", "produce", 1, 0.1F),
            new Crop("onion", "produce", 2, 0.3F),
            new Crop("soybean", "produce", 1, 0.2F),
            new Crop("barley", "produce", 0, 0),
            new Crop("tomato", "seeds", 3, 0.4F),
            new Crop("cabbage", "seeds", 2, 0.3F),
            new Crop("chili", "seeds", 1, 0.1F),
            new Crop("hops", "seeds", 0, 0),
            new Crop("grape", "sapling", 2, 0.3F),
            new Crop("lemon", "sapling", 1, 0.2F),
            new Crop("ume", "sapling", 1, 0.2F),
            new Crop("tea", "sapling", 0, 0),
            new Crop("coffee", "sapling", 0, 0),
            // 薬草（秘薬の調合師の素材）
            new Crop("herb", "seeds", 0, 0),
            new Crop("vigor_herb", "seeds", 0, 0),
            new Crop("moon_herb", "seeds", 0, 0),
            new Crop("antidote_herb", "seeds", 0, 0),
            new Crop("fire_herb", "seeds", 0, 0),
            new Crop("mandrake", "produce", 0, 0),
            // ---- 2026/12 追加の野菜・果物 ----
            new Crop("ginger", "produce", 1, 0.1F),
            new Crop("garlic", "produce", 1, 0.1F),
            new Crop("green_onion", "seeds", 1, 0.2F),
            new Crop("eggplant", "seeds", 2, 0.3F),
            new Crop("corn", "produce", 3, 0.4F),
            new Crop("sweet_potato", "produce", 2, 0.4F),
            new Crop("daikon", "seeds", 2, 0.3F),
            new Crop("strawberry", "seeds", 2, 0.3F),
            // ---- 畑じゃない土で育つもの ----
            new Crop("inferno_cap", "seeds", 0, 0, SoilCropBlock.Soil.NETHER, 5, "inferno_spores"),
            new Crop("star_fruit", "sapling", 3, 0.6F, SoilCropBlock.Soil.END, 8, null),
            new Crop("matsutake", "produce", 0, 0, SoilCropBlock.Soil.PODZOL, 12, null),
    };

    /** 加工食材：名前, 満腹度, 持ち（0 なら食べられない） */
    private static final Object[][] INGREDIENTS = {
            {"cooked_rice", 4, 0.6F}, {"flour", 0, 0F}, {"dough", 0, 0F}, {"salt", 0, 0F}, {"koji", 0, 0F},
            {"miso", 0, 0F}, {"soy_sauce", 0, 0F}, {"butter", 1, 0.2F}, {"cheese", 3, 0.6F}, {"dashi", 0, 0F},
            {"malt", 0, 0F}, {"tomato_sauce", 0, 0F}, {"matcha_powder", 0, 0F},
            // 採取（外で見つける）
            {"chestnut", 0, 0F}, {"walnut", 1, 0.2F}, {"bamboo_shoot", 0, 0F}, {"clam", 0, 0F}, {"kombu", 0, 0F}, {"shiitake", 1, 0.1F},
            // メロン（切ったもの）
            {"muskmelon_slice", 3, 0.5F},
            // 下ごしらえ（2026/12）
            {"panko", 0, 0F}, {"himono", 4, 0.6F}, {"niboshi", 1, 0.2F}, {"fish_sauce", 0, 0F},
    };

    public static final Map<String, DeferredBlock<JsnCropBlock>> CROP_BLOCKS = new LinkedHashMap<>();
    /** 取れる物（作物の名前で引く） */
    public static final Map<String, DeferredItem<Item>> PRODUCE = new LinkedHashMap<>();
    /** 植える物（種・苗。produce の作物は取れる物と同じ） */
    public static final Map<String, DeferredItem<Item>> SEEDS = new LinkedHashMap<>();
    public static final List<DeferredItem<Item>> INGREDIENT_ITEMS = new ArrayList<>();

    private static Item.Properties food(int n, float s) {
        Item.Properties p = new Item.Properties();
        if (n > 0) p.food(new FoodProperties.Builder().nutrition(n).saturationModifier(s).build());
        return p;
    }

    static {
        for (Crop c : CROPS) {
            boolean perennial = c.kind().equals("sapling");
            DeferredBlock<JsnCropBlock> block = BLOCKS.register(c.name() + "_crop", () -> c.soil() == null
                    ? new JsnCropBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.WHEAT), () -> SEEDS.get(c.name()).get(), () -> PRODUCE.get(c.name()).get(), perennial)
                    : new SoilCropBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.WHEAT).lightLevel(st -> c.soil() == SoilCropBlock.Soil.PODZOL ? 0 : 5),
                            () -> SEEDS.get(c.name()).get(), () -> PRODUCE.get(c.name()).get(), perennial, c.soil(), c.slow()));
            CROP_BLOCKS.put(c.name(), block);
            if (c.kind().equals("produce")) {
                DeferredItem<Item> item = ModEntities.ITEMS.register(c.name(), () -> new ItemNameBlockItem(block.get(), food(c.nutrition(), c.saturation())));
                PRODUCE.put(c.name(), item);
                SEEDS.put(c.name(), item);
            } else {
                PRODUCE.put(c.name(), ModEntities.ITEMS.register(c.name(), () -> new Item(food(c.nutrition(), c.saturation()))));
                String seedName = c.seedName() != null ? c.seedName() : c.name() + (perennial ? "_sapling" : "_seeds");
                SEEDS.put(c.name(), ModEntities.ITEMS.register(seedName, () -> new ItemNameBlockItem(block.get(), new Item.Properties())));
            }
        }
        for (Object[] i : INGREDIENTS) {
            String name = (String) i[0];
            int n = (int) i[1];
            float s = (float) i[2];
            INGREDIENT_ITEMS.add(ModEntities.ITEMS.register(name, () -> new Item(food(n, s))));
        }
    }

    // ---- メロン（スイカ・かぼちゃと同じ育ち方） ----
    private static final net.minecraft.resources.ResourceKey<net.minecraft.world.level.block.Block> MELON_KEY = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.BLOCK, JsnCraft.id("muskmelon"));
    private static final net.minecraft.resources.ResourceKey<net.minecraft.world.level.block.Block> MELON_STEM_KEY = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.BLOCK, JsnCraft.id("muskmelon_stem"));
    private static final net.minecraft.resources.ResourceKey<net.minecraft.world.level.block.Block> MELON_ATTACHED_KEY = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.BLOCK, JsnCraft.id("attached_muskmelon_stem"));
    private static final net.minecraft.resources.ResourceKey<Item> MELON_SEEDS_KEY = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ITEM, JsnCraft.id("muskmelon_seeds"));
    public static final DeferredBlock<net.minecraft.world.level.block.Block> MUSKMELON = BLOCKS.register("muskmelon",
            () -> new net.minecraft.world.level.block.Block(BlockBehaviour.Properties.ofFullCopy(Blocks.MELON)));
    public static final DeferredBlock<net.minecraft.world.level.block.StemBlock> MUSKMELON_STEM = BLOCKS.register("muskmelon_stem",
            () -> new net.minecraft.world.level.block.StemBlock(MELON_KEY, MELON_ATTACHED_KEY, MELON_SEEDS_KEY, BlockBehaviour.Properties.ofFullCopy(Blocks.MELON_STEM)));
    public static final DeferredBlock<net.minecraft.world.level.block.AttachedStemBlock> ATTACHED_MUSKMELON_STEM = BLOCKS.register("attached_muskmelon_stem",
            () -> new net.minecraft.world.level.block.AttachedStemBlock(MELON_STEM_KEY, MELON_KEY, MELON_SEEDS_KEY, BlockBehaviour.Properties.ofFullCopy(Blocks.ATTACHED_MELON_STEM)));
    public static final DeferredItem<Item> MUSKMELON_ITEM = ModEntities.ITEMS.register("muskmelon", () -> new net.minecraft.world.item.BlockItem(MUSKMELON.get(), new Item.Properties()));
    public static final DeferredItem<Item> MUSKMELON_SEEDS = ModEntities.ITEMS.register("muskmelon_seeds", () -> new ItemNameBlockItem(MUSKMELON_STEM.get(), new Item.Properties()));

    // ---- しいたけ（原木の横で育てる） ----
    public static final DeferredBlock<ShiitakeBlock> SHIITAKE_LOG = BLOCKS.register("shiitake_crop",
            () -> new ShiitakeBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.COCOA)));
    public static final DeferredItem<Item> SHIITAKE_SPAWN = ModEntities.ITEMS.register("shiitake_spawn", () -> new ItemNameBlockItem(SHIITAKE_LOG.get(), new Item.Properties()));

    public static Item ingredient(String name) {
        for (DeferredItem<Item> i : INGREDIENT_ITEMS) if (i.getId().getPath().equals(name)) return i.get();
        throw new IllegalArgumentException(name);
    }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
    }

    // ---- 種の手に入れ方：草を壊すとたまに種、葉っぱからたまに苗 ----

    private static final String[] GRASS_SEEDS = {"rice", "onion", "soybean", "barley", "tomato", "cabbage", "chili", "hops",
            "herb", "herb", "vigor_herb", "antidote_herb",
            "ginger", "garlic", "green_onion", "eggplant", "corn", "sweet_potato", "daikon", "strawberry", "muskmelon"};

    @EventBusSubscriber(modid = JsnCraft.MODID)
    public static final class Drops {
        @SubscribeEvent
        public static void onDrops(BlockDropsEvent event) {
            BlockState st = event.getState();
            var level = event.getLevel();
            var r = level.random;
            BlockPos pos = event.getPos();
            ItemStack tool = event.getTool();
            String give = null;
            if ((st.is(Blocks.FERN) || st.is(Blocks.LARGE_FERN)) && !tool.is(Items.SHEARS) && r.nextInt(8) == 0) {
                give = "moon_herb";                                   // 月光草はシダから
            } else if (st.is(Blocks.DEAD_BUSH) && r.nextInt(4) == 0) {
                give = "fire_herb";                                   // 火炎草は枯れ木から
            } else if ((st.is(Blocks.SHORT_GRASS) || st.is(Blocks.TALL_GRASS)) && !tool.is(Items.SHEARS) && r.nextInt(150) == 0) {
                give = "mandrake";                                    // マンドラゴラはとてもまれ
            } else if ((st.is(Blocks.SHORT_GRASS) || st.is(Blocks.TALL_GRASS) || st.is(Blocks.FERN)) && !tool.is(Items.SHEARS)) {
                if (r.nextInt(10) == 0) give = GRASS_SEEDS[r.nextInt(GRASS_SEEDS.length)];
            } else if (st.is(BlockTags.LEAVES) && !tool.is(Items.SHEARS) && r.nextInt(40) == 0) {
                if (st.is(Blocks.CHERRY_LEAVES)) give = "ume";
                else if (st.is(Blocks.JUNGLE_LEAVES)) give = "lemon";
                else if (st.is(Blocks.OAK_LEAVES) || st.is(Blocks.DARK_OAK_LEAVES)) give = "grape";
                else if (st.is(Blocks.BIRCH_LEAVES)) give = "tea";
                else if (st.is(Blocks.ACACIA_LEAVES)) give = "coffee";
            }
            forage(event, st, level, pos, tool, r);
            if (give == null) return;
            ItemStack drop = give.equals("muskmelon") ? new ItemStack(MUSKMELON_SEEDS.get()) : new ItemStack(SEEDS.get(give).get());
            event.getDrops().add(new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, drop));
        }

        /** 採取：場所ごとに見つかる食材 */
        private static void forage(BlockDropsEvent event, BlockState st, net.minecraft.server.level.ServerLevel level, BlockPos pos, ItemStack tool, net.minecraft.util.RandomSource r) {
            Item give = null;
            boolean shears = tool.is(Items.SHEARS);
            if (st.is(BlockTags.LEAVES) && !shears) {
                if ((st.is(Blocks.OAK_LEAVES) || st.is(Blocks.BIRCH_LEAVES)) && r.nextInt(30) == 0) give = ingredient("chestnut");      // 栗
                else if (st.is(Blocks.DARK_OAK_LEAVES) && r.nextInt(20) == 0) give = ingredient("walnut");                          // くるみ
            } else if ((st.is(Blocks.DIRT) || st.is(Blocks.GRASS_BLOCK) || st.is(Blocks.PODZOL) || st.is(Blocks.COARSE_DIRT)) && near(level, pos, 3, Blocks.BAMBOO) && r.nextInt(6) == 0) {
                give = ingredient("bamboo_shoot");                                                                                     // たけのこ
            } else if ((st.is(Blocks.SAND) || st.is(Blocks.GRAVEL) || st.is(Blocks.MUD)) && nearWater(level, pos) && r.nextInt(8) == 0) {
                give = ingredient("clam");                                                                                             // あさり
                if (r.nextInt(25) == 0) event.getDrops().add(new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                        new ItemStack(com.chigusa.jsncraft.jewelry.ModJewelry.rawGem("pearl"))));                                     // たまに真珠
            } else if ((st.is(Blocks.KELP) || st.is(Blocks.KELP_PLANT)) && r.nextInt(4) == 0) {
                give = ingredient("kombu");                                                                                            // 昆布
            } else if ((st.is(Blocks.CRIMSON_FUNGUS) || st.is(Blocks.WARPED_FUNGUS) || st.is(Blocks.NETHER_WART)) && r.nextInt(6) == 0) {
                give = SEEDS.get("inferno_cap").get();                                                                                 // 獄炎茸の胞子
            } else if ((st.is(Blocks.CHORUS_FLOWER) || st.is(Blocks.CHORUS_PLANT)) && r.nextInt(15) == 0) {
                give = SEEDS.get("star_fruit").get();                                                                                  // 星の実の苗
            } else if (st.is(BlockTags.LOGS) && r.nextInt(40) == 0) {
                give = SHIITAKE_SPAWN.get();                                                                                           // しいたけの種駒
            } else if (st.is(Blocks.PODZOL) && r.nextInt(25) == 0) {
                give = PRODUCE.get("matsutake").get();                                                                                 // まつたけ
            }
            if (give == null) return;
            event.getDrops().add(new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, new ItemStack(give)));
        }

        private static boolean near(net.minecraft.server.level.ServerLevel level, BlockPos pos, int r, net.minecraft.world.level.block.Block b) {
            for (BlockPos p : BlockPos.betweenClosed(pos.offset(-r, -1, -r), pos.offset(r, 2, r))) if (level.getBlockState(p).is(b)) return true;
            return false;
        }

        private static boolean nearWater(net.minecraft.server.level.ServerLevel level, BlockPos pos) {
            for (BlockPos p : BlockPos.betweenClosed(pos.offset(-2, -1, -2), pos.offset(2, 1, 2)))
                if (level.getFluidState(p).is(net.minecraft.tags.FluidTags.WATER)) return true;
            return false;
        }
    }

    private ModCrops() {}
}
