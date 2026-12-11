package com.chigusa.jsncraft.cooking;

import com.chigusa.jsncraft.JsnCraft;
import com.chigusa.jsncraft.npc.ModEntities;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** 調理台ブロック・料理アイテムの登録。 */
public final class ModCooking {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(JsnCraft.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, JsnCraft.MODID);
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, JsnCraft.MODID);

    public static final DeferredBlock<CookingStationBlock> COOKING_STATION = BLOCKS.register("cooking_station",
            () -> new CookingStationBlock(BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(2.5F)
                    .sound(SoundType.STONE).lightLevel(s -> s.getValue(CookingStationBlock.LIT) ? 13 : 0).noOcclusion()));
    public static final DeferredItem<BlockItem> COOKING_STATION_ITEM = ModEntities.ITEMS.registerSimpleBlockItem(COOKING_STATION);

    public static final Supplier<BlockEntityType<CookingStationBlockEntity>> COOKING_STATION_BE = BLOCK_ENTITIES.register(
            "cooking_station", () -> BlockEntityType.Builder.of(CookingStationBlockEntity::new, COOKING_STATION.get()).build(null));

    /** 置いた料理（アイテムはなし。料理を持ってしゃがみ右クリックで置く） */
    public static final DeferredBlock<PlacedDishBlock> PLACED_DISH = BLOCKS.register("placed_dish",
            () -> new PlacedDishBlock(BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(0.2F)
                    .sound(SoundType.WOOD).noOcclusion().pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)));
    public static final Supplier<BlockEntityType<PlacedDishBlockEntity>> PLACED_DISH_BE = BLOCK_ENTITIES.register(
            "placed_dish", () -> BlockEntityType.Builder.of(PlacedDishBlockEntity::new, PLACED_DISH.get()).build(null));

    public static final DeferredHolder<MenuType<?>, MenuType<CookingMenu>> COOKING_MENU = MENUS.register("cooking_station",
            () -> IMenuTypeExtension.create(CookingMenu::new));

    /** 料理の一覧（ここに足すと登録される。絵は tools/gen_dish_art.py） */
    public static final String[] DISHES = {
            "onigiri", "edamame", "vegetable_soup", "grilled_fish_set", "miso_soup",
            "salad", "honey_toast", "meat_stew", "pancake", "lemonade",
            "mushroom_omelette", "yaki_onigiri", "fish_and_chips", "berry_tart", "cabbage_roll",
            "sashimi_platter", "curry_rice", "sushi", "omurice", "ramen",
            "miner_lunch", "warrior_steak", "pizza", "tempura", "grape_jelly",
            "gyudon", "hamburger", "ume_ochazuke", "gratin", "mapo_tofu",
            "lemon_chicken", "paella", "cheese_fondue", "golden_feast", "toro_don",
            "swordfish_steak", "anglerfish_hotpot", "eel_kabayaki", "golden_carp_nitsuke", "glacier_sashimi",
            "coelacanth_stew", "crimson_curry", "soul_eater_skewer", "void_jelly_dessert", "moon_lord_sashimi",
            "storm_king_steak", "ice_queen_carpaccio", "inferno_dragon_roast", "soulflame_nabe", "ender_dragon_feast",
            // 牧場の料理
            "marbled_steak", "herb_roast_lamb", "jidori_karaage", "golden_omelette", "milk_pudding", "cheesecake",
            // 農家の黄金の食材・巨大作物の料理
            "golden_onigiri", "golden_fried_rice", "golden_bread", "golden_potato_gratin", "golden_tomato_soup", "harvest_stew", "golden_gozen",
            // 2026/12：お肉料理
            "shogayaki", "kakuni", "yakitori", "gyoza", "sukiyaki", "tonkatsu", "roast_chicken", "beef_stew", "jingisukan", "mabo_nasu",
            "katsudon", "oyakodon", "butadon", "negishio_butadon",
            "tokujo_rosukatsu", "shimofuri_sukiyaki", "jidori_sumibiyaki", "lamb_chop_garlic", "gokujo_oyakodon",
            // 2026/12：ご飯もの
            "kuri_gohan", "takenoko_gohan", "matsutake_gohan", "fukagawa_meshi", "corn_gohan", "kombu_onigiri",
            // 2026/12：おかず
            "oden", "buri_daikon", "furofuki_daikon", "tonjiru", "wakatakeni", "chawanmushi", "dobinmushi", "shiitake_butter",
            "yaki_matsutake", "yaki_nasu", "ratatouille", "corn_soup", "yaki_corn", "clam_chowder", "vongole", "asari_sakamushi",
            "peperoncino", "garlic_toast", "walnut_bread", "inferno_ramen", "inferno_skewer",
            // 2026/12：デザート
            "yaki_imo", "daigaku_imo", "sweet_potato_cake", "strawberry_parfait", "ichigo_daifuku", "shortcake", "melon_pan",
            "melon_kakigori", "mont_blanc", "kuri_kinton", "brownie", "kurumi_yubeshi", "ginger_cookie", "star_tart", "stardust_jelly",
            // 2026/12：魚料理
            "kawazakana_shioyaki", "aozakana_misoni", "deep_acqua_pazza", "nether_spice_grill", "end_fish_aspic", "himono_teishoku",
            "niboshi_ramen", "miso_ramen", "gyosho_fried_rice", "fish_jar", "deep_fish_jar",
            // 2026/12：月の料理
            "shiratama_dango", "tsukimi_dango", "tsukimi_soba", "tsukimi_udon", "moon_fish_shioyaki", "moon_smelt_tempura",
            "katsura_lord_sashimi", "katsura_tea", "moon_apple_tart", "moon_apple_daifuku"};

    public static final List<DeferredItem<Item>> DISH_ITEMS = new ArrayList<>();

    /** お酒・飲み物（jsn_craft:drink/<名前>） */
    public static final String[] DRINKS = {
            "soda_water", "beer", "mead", "wine", "sake", "shochu", "rum", "umeshu",
            "highball", "lemon_sour", "sangria", "mojito", "whisky", "nether_fire", "ender_elixir",
            "milk", "milkshake", "hot_cocoa", "watermelon_juice", "berry_smoothie", "amazake", "green_tea", "coffee",
            "matcha", "hot_wine", "cider", "honey_lemon_sour", "berry_orange", "tequila", "blue_lagoon", "martini",
            // 2026/12
            "imo_shochu", "bourbon", "strawberry_liqueur", "melon_liqueur", "kuri_shochu", "inferno_sake", "star_champagne", "ginger_ale", "melon_soda"};

    public static final List<DeferredItem<Item>> DRINK_ITEMS = new ArrayList<>();

    /** 酒樽 */
    public static final DeferredBlock<BrewingBarrelBlock> BREWING_BARREL = BLOCKS.register("brewing_barrel",
            () -> new BrewingBarrelBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.5F).sound(SoundType.WOOD)));
    public static final DeferredItem<BlockItem> BREWING_BARREL_ITEM = ModEntities.ITEMS.registerSimpleBlockItem(BREWING_BARREL);
    public static final Supplier<BlockEntityType<BrewingBarrelBlockEntity>> BREWING_BARREL_BE = BLOCK_ENTITIES.register(
            "brewing_barrel", () -> BlockEntityType.Builder.of(BrewingBarrelBlockEntity::new, BREWING_BARREL.get()).build(null));
    public static final DeferredHolder<MenuType<?>, MenuType<BrewingMenu>> BREWING_MENU = MENUS.register("brewing_barrel",
            () -> IMenuTypeExtension.create(BrewingMenu::new));

    static {
        for (String d : DISHES) DISH_ITEMS.add(ModEntities.ITEMS.register("dish/" + d, (java.util.function.Supplier<Item>) () -> new DishItem()));
        for (String d : DRINKS) DRINK_ITEMS.add(ModEntities.ITEMS.register("drink/" + d, (java.util.function.Supplier<Item>) DrinkItem::new));
    }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        BLOCK_ENTITIES.register(bus);
        MENUS.register(bus);
    }

    private ModCooking() {}
}
