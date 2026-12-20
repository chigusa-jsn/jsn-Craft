package com.chigusa.jsncraft;

import com.chigusa.jsncraft.alchemy.ElixirData;
import com.chigusa.jsncraft.alchemy.Elixirs;
import com.chigusa.jsncraft.alchemy.ModAlchemy;
import com.chigusa.jsncraft.cooking.ModCooking;
import com.chigusa.jsncraft.enchanting.ModEnchanting;
import com.chigusa.jsncraft.farming.ModCrops;
import com.chigusa.jsncraft.fishing.FishItems;
import com.chigusa.jsncraft.jewelry.ModJewelry;
import com.chigusa.jsncraft.npc.ModEntities;
import com.chigusa.jsncraft.ranch.ModRanch;
import com.chigusa.jsncraft.ranch.Mutant;
import com.chigusa.jsncraft.ranch.MutantEggItem;
import com.chigusa.jsncraft.smithing.ModSmithing;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** クリエイティブのタブ（職業ごとに小分け）と、突然変異のスポーンエッグ。 */
public final class ModTabs {
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, JsnCraft.MODID);

    private static final Set<String> HERBS = Set.of("herb", "vigor_herb", "moon_herb", "antidote_herb", "fire_herb", "mandrake");

    // ---- 突然変異のスポーンエッグ（クリエイティブ用） ----
    public static final DeferredItem<Item> EGG_GOLDEN_CHICKEN = egg("golden_chicken", Mutant.GOLDEN_CHICKEN, () -> EntityType.CHICKEN, 0xF0C020, 0xFFF0A0);
    public static final DeferredItem<Item> EGG_RAINBOW_SHEEP = egg("rainbow_sheep", Mutant.RAINBOW_SHEEP, () -> EntityType.SHEEP, 0xE04060, 0x40C0F0);
    public static final DeferredItem<Item> EGG_MARBLED_COW = egg("marbled_cow", Mutant.MARBLED_COW, () -> EntityType.COW, 0xF8F0E8, 0xE07890);
    public static final DeferredItem<Item> EGG_TRUFFLE_PIG = egg("truffle_pig", Mutant.TRUFFLE_PIG, () -> EntityType.PIG, 0x4A2E1C, 0x9A7050);
    public static final DeferredItem<Item> EGG_PEGASUS = egg("pegasus", Mutant.PEGASUS, () -> EntityType.HORSE, 0xF8FCFF, 0x70C8F8);
    public static final DeferredItem<Item> EGG_QUEEN_BEE = egg("queen_bee", Mutant.QUEEN_BEE, () -> EntityType.BEE, 0x7A3AC8, 0xF0C030);
    public static final List<DeferredItem<Item>> MUTANT_EGGS = List.of(EGG_GOLDEN_CHICKEN, EGG_RAINBOW_SHEEP, EGG_MARBLED_COW, EGG_TRUFFLE_PIG, EGG_PEGASUS, EGG_QUEEN_BEE);

    private static DeferredItem<Item> egg(String name, Mutant m, Supplier<? extends EntityType<? extends net.minecraft.world.entity.animal.Animal>> type, int base, int spots) {
        return ModEntities.ITEMS.register("mutant_egg_" + name, () -> new MutantEggItem(m, type, base, spots));
    }

    private static DeferredHolder<CreativeModeTab, CreativeModeTab> tab(String id, String title, Supplier<ItemStack> icon, Consumer<CreativeModeTab.Output> items) {
        return TABS.register(id, () -> CreativeModeTab.builder()
                .title(Component.literal(title))
                .icon(icon)
                .displayItems((params, out) -> items.accept(out))
                .build());
    }

    private static void all(CreativeModeTab.Output out, Iterable<? extends DeferredItem<?>> items) {
        for (var i : items) out.accept(i.get());
    }

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MOON = tab("moon", "jsn-Craft：月",
            () -> new ItemStack(com.chigusa.jsncraft.moon.ModMoon.MOONLIGHT_STONE.get()), out -> {
                all(out, com.chigusa.jsncraft.moon.ModMoon.ITEMS);
                all(out, com.chigusa.jsncraft.moon.ModMoon.MATERIALS);
                out.accept(com.chigusa.jsncraft.moon.city.ModMoonCity.COMPASS.get());
                for (var i : com.chigusa.jsncraft.moon.MoonJobItems.ALL) out.accept(i.get());
                out.accept(com.chigusa.jsncraft.moon.MoonJobItems.SHIRATAMA_MOCHI.get());
            });

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> COMMON = tab("common", "jsn-Craft：共通",
            () -> new ItemStack(ModEntities.JOB_MASTER_EGG.get()), out -> {
                out.accept(ModEntities.RECEPTIONIST_EGG.get());
                out.accept(ModEntities.SHOP_NPC_EGG.get());
                for (var f : java.util.List.of(com.chigusa.jsncraft.npc.FestivalFoods.TAKOYAKI, com.chigusa.jsncraft.npc.FestivalFoods.YAKISOBA,
                        com.chigusa.jsncraft.npc.FestivalFoods.IKAYAKI, com.chigusa.jsncraft.npc.FestivalFoods.YAKI_TOUMOROKOSHI,
                        com.chigusa.jsncraft.npc.FestivalFoods.TAIYAKI, com.chigusa.jsncraft.npc.FestivalFoods.RINGO_AME,
                        com.chigusa.jsncraft.npc.FestivalFoods.CHOCO_BANANA, com.chigusa.jsncraft.npc.FestivalFoods.WATAAME,
                        com.chigusa.jsncraft.npc.FestivalFoods.KAKIGORI, com.chigusa.jsncraft.npc.FestivalFoods.RAMUNE)) out.accept(f.get());
                out.accept(ModEntities.JOB_MASTER_EGG.get());
                out.accept(com.chigusa.jsncraft.affix.ModAffix.WORKSHOP_MASTER_EGG.get());
                out.accept(com.chigusa.jsncraft.fishing.FishShopReg.FISHMONGER_EGG.get());
                out.accept(com.chigusa.jsncraft.affix.ModAffix.SHARD.get());
                // 未鑑定品：拾える場所・段階ごと（防具・武器）
                Object[][] unids = {
                        {"overworld", 1, 2, 0}, {"nether", 2, 3, 0}, {"end", 3, 4, 0}, {"dungeon", 2, 4, 0},
                        {"boss", 3, 4, 0}, {"boss", 4, 5, 0}, {"boss", 5, 6, 0},
                        {"tower_overworld", 1, 2, 1}, {"tower_nether", 2, 3, 1}, {"tower_end", 3, 4, 1},
                        {"ominous_overworld", 1, 2, 2}, {"ominous_nether", 2, 3, 2}, {"ominous_end", 3, 4, 2}};
                for (boolean armor : new boolean[]{true, false})
                    for (Object[] u : unids)
                        out.accept(com.chigusa.jsncraft.affix.UnidentifiedItem.make(armor, (String) u[0], (Integer) u[1], (Integer) u[2], (Integer) u[3]));
                for (var k : com.chigusa.jsncraft.rare.RareKind.values())
                    net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(com.chigusa.jsncraft.JsnCraft.id(k.id + "_spawn_egg")).ifPresent(out::accept);
                out.accept(ModEntities.OBLIVION_ORB.get());
                out.accept(com.chigusa.jsncraft.warp.Monuments.ITEM.get());
                out.accept(com.chigusa.jsncraft.bulletin.Bulletin.ITEM.get());
            });

    /** 設計図（家キット）だけのタブ。並びと絵は house/HouseCatalog（tools/house_icons.py） */
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> BLUEPRINTS = tab("blueprints", "jsn-Craft：設計図",
            () -> com.chigusa.jsncraft.house.Houses.kit("guild", "和風ギルド「月灯り亭」"), out -> {
                for (String[] h : com.chigusa.jsncraft.house.HouseCatalog.LIST) out.accept(com.chigusa.jsncraft.house.Houses.kit(h[0], h[1]));
            });

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> FISHING = tab("fishing", "jsn-Craft：釣り",
            () -> new ItemStack(FishItems.ALL.get(0).get()), out -> {
                all(out, FishItems.ALL);
                for (var d : com.chigusa.jsncraft.fishing.FishParts.all()) out.accept(d.get());
                out.accept(com.chigusa.jsncraft.fishing.deco.FishDeco.AQUARIUM_ITEM.get());
                out.accept(com.chigusa.jsncraft.fishing.deco.FishDeco.PAPER.get());
            });

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> FARMING = tab("farming", "jsn-Craft：農業",
            () -> new ItemStack(ModCrops.PRODUCE.get("tomato").get()), out -> {
                for (var e : ModCrops.SEEDS.entrySet()) if (!HERBS.contains(e.getKey()) && e.getValue() != ModCrops.PRODUCE.get(e.getKey())) out.accept(e.getValue().get());
                for (var e : ModCrops.PRODUCE.entrySet()) if (!HERBS.contains(e.getKey())) out.accept(e.getValue().get());
                out.accept(ModCrops.MUSKMELON_SEEDS.get());
                out.accept(ModCrops.MUSKMELON_ITEM.get());
                out.accept(ModCrops.SHIITAKE_SPAWN.get());
            });

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> COOKING = tab("cooking", "jsn-Craft：料理",
            () -> new ItemStack(ModCooking.DISH_ITEMS.get(0).get()), out -> {
                out.accept(ModCooking.COOKING_STATION_ITEM.get());
                out.accept(ModCooking.BREWING_BARREL_ITEM.get());
                all(out, ModCrops.INGREDIENT_ITEMS);
                all(out, ModCooking.DISH_ITEMS);
                all(out, ModCooking.DRINK_ITEMS);
            });

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> SMITHING = tab("smithing", "jsn-Craft：鍛冶",
            () -> new ItemStack(ModSmithing.FORGE_ITEM.get()), out -> {
                out.accept(ModSmithing.FORGE_ITEM.get());
                out.accept(ModSmithing.RECYCLER_ITEM.get());
                out.accept(com.chigusa.jsncraft.furnace.ModFurnaces.BIG_FURNACE_ITEM.get());
                out.accept(com.chigusa.jsncraft.furnace.ModFurnaces.COKE_OVEN_ITEM.get());
                out.accept(com.chigusa.jsncraft.furnace.ModFurnaces.SAWMILL_ITEM.get());
                out.accept(com.chigusa.jsncraft.forestry.ModForestry.FALLEN_LEAVES.get());
                out.accept(com.chigusa.jsncraft.forestry.ModForestry.LEAF_MOLD_ITEM.get());
                out.accept(com.chigusa.jsncraft.forestry.ModForestry.RICH_SOIL_ITEM.get());
                out.accept(com.chigusa.jsncraft.farming.ModFarming.FERTILE_BONE_MEAL.get());
                out.accept(com.chigusa.jsncraft.farming.ModFarming.GIANT_FERTILIZER.get());
                out.accept(com.chigusa.jsncraft.farming.ModFarming.CROSSBREED_ITEM.get());
                all(out, com.chigusa.jsncraft.farming.ModFarming.GOLDEN);
                all(out, com.chigusa.jsncraft.tools.ModTools.TOOLS);
                all(out, com.chigusa.jsncraft.tools.ModTools.RODS);
                out.accept(com.chigusa.jsncraft.tools.ModTools.ROD_TABLE_ITEM.get());
                out.accept(com.chigusa.jsncraft.capture.CaptureItems.WAND.get());
                for (var arr : com.chigusa.jsncraft.tools.RodParts.ITEMS.values()) for (var it : arr) out.accept(it.get());
                out.accept(com.chigusa.jsncraft.furnace.ModFurnaces.COKE.get());
                out.accept(com.chigusa.jsncraft.furnace.ModFurnaces.COKE_BLOCK_ITEM.get());
                all(out, ModSmithing.STONES);
                out.accept(ModSmithing.WHETSTONE.get());
                out.accept(ModSmithing.WHETSTONE_ADV.get());
                out.accept(ModSmithing.REPAIR_KIT.get());
                out.accept(ModSmithing.REPAIR_KIT_ADV.get());
                out.accept(ModSmithing.ARMOR_PLATE.get());
                out.accept(ModSmithing.WHETSTONE_ROUGH.get());
                out.accept(ModSmithing.REPAIR_KIT_SIMPLE.get());
                out.accept(ModSmithing.IRON_PLATE.get());
                out.accept(ModSmithing.HONE_WHITE.get());
                out.accept(ModSmithing.HONE_PURPLE.get());
                out.accept(ModSmithing.REPAIR_KIT_DIVINE.get());
                all(out, com.chigusa.jsncraft.airship.ModAirships.ITEMS);
                all(out, com.chigusa.jsncraft.airship.ModAirships.ATTACHMENTS.values());
                all(out, com.chigusa.jsncraft.smithing.arrow.ModArrows.ARROWS.values());
                out.accept(com.chigusa.jsncraft.smithing.arrow.ModArrows.THROWING_KNIFE.get());
                out.accept(com.chigusa.jsncraft.smithing.arrow.ModArrows.SHURIKEN.get());
                all(out, com.chigusa.jsncraft.smithing.arrow.ModArrows.TIPS);
            });

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> ENCHANTING = tab("enchanting", "jsn-Craft：付与",
            () -> new ItemStack(ModEnchanting.ALTAR_ITEM.get()), out -> {
                out.accept(ModEnchanting.ALTAR_ITEM.get());
                out.accept(com.chigusa.jsncraft.enchanting.SelectEnchant.TABLE_ITEM.get());
                out.accept(ModEnchanting.RUNE_BOOK.get());
                out.accept(ModEnchanting.RUNE_ERASER.get());
            });

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> ALCHEMY = tab("alchemy", "jsn-Craft：調合",
            () -> new ItemStack(ModAlchemy.TABLE_ITEM.get()), out -> {
                out.accept(ModAlchemy.TABLE_ITEM.get());
                for (String h : HERBS) {
                    if (ModCrops.SEEDS.get(h) != ModCrops.PRODUCE.get(h)) out.accept(ModCrops.SEEDS.get(h).get());
                    out.accept(ModCrops.PRODUCE.get(h).get());
                }
                out.accept(ModAlchemy.DUST_BASE.get());
                for (Elixirs.Type t : Elixirs.TYPES) out.accept(ModAlchemy.make(t, ElixirData.DEFAULT, 1));
            });

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> JEWELRY = tab("jewelry", "jsn-Craft：細工",
            () -> new ItemStack(ModJewelry.GEMS.get(4).get()), out -> {
                out.accept(ModJewelry.TABLE_ITEM.get());
                all(out, ModJewelry.RAW_GEMS);
                all(out, ModJewelry.GEMS);
                out.accept(ModJewelry.MOON_SILVER.get());
                out.accept(ModJewelry.STAR_SILVER.get());
                all(out, ModJewelry.JEWELRY.values());
                all(out, ModJewelry.UNIQUES);
                for (var arr : com.chigusa.jsncraft.jewelry.Orbs.ITEMS) for (var o : arr) out.accept(o.get());
                out.accept(com.chigusa.jsncraft.jewelry.Orbs.TWEEZERS.get());
            });

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> WEAPONS = tab("weapons", "jsn-Craft：職業武器",
            () -> new ItemStack(com.chigusa.jsncraft.weapon.ModWeapons.STAFFS.get(5).get()), out -> {
                all(out, com.chigusa.jsncraft.weapon.ModWeapons.TEMPLATES);
                all(out, com.chigusa.jsncraft.weapon.ModWeapons.STAFFS);
                all(out, com.chigusa.jsncraft.weapon.evo.EvoTable.STAFFS);
                out.accept(com.chigusa.jsncraft.weapon.ModWeapons.SPIRIT_STONE.get());
                all(out, com.chigusa.jsncraft.weapon.ModWeapons.GRIMOIRES);
                all(out, com.chigusa.jsncraft.weapon.evo.EvoTable.GRIMOIRES);
                out.accept(com.chigusa.jsncraft.weapon.ModWeapons.SILVER_INGOT.get());
                out.accept(com.chigusa.jsncraft.weapon.ModWeapons.HOLY_CRYSTAL.get());
                all(out, com.chigusa.jsncraft.weapon.ModWeapons.HOLY_STAFFS);
                all(out, com.chigusa.jsncraft.weapon.evo.EvoTable.HOLY_STAFFS);
                all(out, com.chigusa.jsncraft.weapon.ModWeapons.KATANAS);
                out.accept(com.chigusa.jsncraft.weapon.evo.EvoTable.TABLE_ITEM.get());
                all(out, com.chigusa.jsncraft.endworld.ModEnd.TAB);
                all(out, com.chigusa.jsncraft.weapon.evo.EvoTable.KATANAS);
                all(out, com.chigusa.jsncraft.weapon.ModWeapons.JOB_SWORDS);
                all(out, com.chigusa.jsncraft.weapon.evo.EvoTable.SWORDS);
                all(out, com.chigusa.jsncraft.weapon.ModWeapons.TOWER_SHIELDS);
                all(out, com.chigusa.jsncraft.weapon.evo.EvoTable.SHIELDS);
                all(out, com.chigusa.jsncraft.weapon.ModWeapons.JOB_AXES);
                all(out, com.chigusa.jsncraft.weapon.evo.EvoTable.AXES);
                all(out, com.chigusa.jsncraft.weapon.ModWeapons.JOB_BOWS);
                all(out, com.chigusa.jsncraft.weapon.evo.EvoTable.BOWS);
                all(out, com.chigusa.jsncraft.weapon.ModWeapons.SPEARS);
                all(out, com.chigusa.jsncraft.weapon.evo.EvoTable.SPEARS);
                all(out, com.chigusa.jsncraft.weapon.ModWeapons.SEA_TRIDENTS);
                all(out, com.chigusa.jsncraft.weapon.evo.EvoTable.TRIDENTS);
                all(out, com.chigusa.jsncraft.weapon.ModWeapons.GAUNTLETS);
                all(out, com.chigusa.jsncraft.weapon.evo.EvoTable.GAUNTLETS);
                all(out, com.chigusa.jsncraft.weapon.ModWeapons.DAGGERS);
                all(out, com.chigusa.jsncraft.weapon.evo.EvoTable.DAGGERS);
                all(out, com.chigusa.jsncraft.weapon.ModWeapons.WHIPS);
                all(out, com.chigusa.jsncraft.weapon.evo.EvoTable.WHIPS);
                all(out, com.chigusa.jsncraft.weapon.ModWeapons.CARDS);
                all(out, com.chigusa.jsncraft.weapon.evo.EvoTable.CARDS);
                all(out, com.chigusa.jsncraft.armor.ModArmor.ITEMS);
            });

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> CASINO = tab("casino", "jsn-Craft：カジノ",
            () -> new ItemStack(com.chigusa.jsncraft.casino.ModCasino.SLOT_MACHINE_ITEM.get()), out -> {
                out.accept(com.chigusa.jsncraft.casino.ModCasino.EXCHANGER_ITEM.get());
                out.accept(com.chigusa.jsncraft.casino.ModCasino.PRIZE_ITEM.get());
                out.accept(com.chigusa.jsncraft.stall.ModStall.COUNTER_SMALL_ITEM.get());
                out.accept(com.chigusa.jsncraft.stall.ModStall.COUNTER_LARGE_ITEM.get());
                out.accept(com.chigusa.jsncraft.stall.ModStall.SIGN_ITEM.get());
                out.accept(com.chigusa.jsncraft.stall.ModStall.SIGN_LARGE_ITEM.get());
                for (var b : com.chigusa.jsncraft.festival.ModFestival.games()) out.accept(b);
                out.accept(com.chigusa.jsncraft.festival.ModFestival.BAG_RED_ITEM.get());
                out.accept(com.chigusa.jsncraft.festival.ModFestival.BAG_BLACK_ITEM.get());
                out.accept(com.chigusa.jsncraft.festival.ModFestival.BAG_GOLD_ITEM.get());
                for (var y : com.chigusa.jsncraft.festival.ModFestival.YOYOS) out.accept(y.get());
                out.accept(com.chigusa.jsncraft.casino.ModCasino.SLOT_MACHINE_ITEM.get());
                out.accept(com.chigusa.jsncraft.casino.ModCasino.PACHI_CROWN_ITEM.get());
                out.accept(com.chigusa.jsncraft.casino.ModCasino.PACHI_TROPICAL_ITEM.get());
                out.accept(com.chigusa.jsncraft.casino.ModCasino.PACHI_TEMPLE_ITEM.get());
                out.accept(com.chigusa.jsncraft.casino.ModCasino.PACHINKO_ITEM.get());
                for (var m : com.chigusa.jsncraft.gacha.ModGacha.MACHINE_ITEMS) out.accept(m.get());
                out.accept(com.chigusa.jsncraft.wheel.ModWheel.WHEEL_ITEM.get());
                out.accept(com.chigusa.jsncraft.wheel.ModWheel.TERMINAL_ITEM.get());
                out.accept(com.chigusa.jsncraft.race.ModRace.TERMINAL_ITEM.get());
                out.accept(com.chigusa.jsncraft.race.ModRace.MONITOR_ITEM.get());
                out.accept(com.chigusa.jsncraft.casino.ModCasino.LOTTERY_ITEM.get());
                out.accept(com.chigusa.jsncraft.casino.ModCasino.HIGHLOW_ITEM.get());
                out.accept(com.chigusa.jsncraft.casino.ModCasino.CRANE_ITEM.get());
                out.accept(com.chigusa.jsncraft.casino.ModCasino.HOLDEM_ITEM.get());
                out.accept(com.chigusa.jsncraft.casino.ModCasino.MAHJONG_ITEM.get());
                out.accept(com.chigusa.jsncraft.chinchiro.ModChinchiro.TABLE_ITEM.get());
                out.accept(com.chigusa.jsncraft.chohan.ModChohan.TABLE_ITEM.get());
                for (String f : new String[]{"minecraft:creeper", "minecraft:zombie", "minecraft:enderman", "minecraft:warden", "minecraft:ender_dragon"})
                    out.accept(com.chigusa.jsncraft.gacha.FigureItem.of(f));
                out.accept(com.chigusa.jsncraft.gacha.TitleTicketItem.of("ガチャの申し子"));
                out.accept(com.chigusa.jsncraft.card.ModCards.CARD_MACHINE_ITEM.get());
                out.accept(com.chigusa.jsncraft.card.ModCards.BINDER.get());
                out.accept(com.chigusa.jsncraft.card.ModCards.ALBUM.get());
                for (var c : com.chigusa.jsncraft.card.CardList.ALL) out.accept(com.chigusa.jsncraft.card.CardItem.of(c.id()));
                out.accept(com.chigusa.jsncraft.casino.ModCasino.ROULETTE_ITEM.get());
                out.accept(com.chigusa.jsncraft.casino.ModCasino.BLACKJACK_ITEM.get());
                out.accept(com.chigusa.jsncraft.casino.ModCasino.POKER_ITEM.get());
                out.accept(com.chigusa.jsncraft.casino.ModCasino.CHINCHIRO_ITEM.get());
                all(out, com.chigusa.jsncraft.casino.ModCasino.CHIPS);
            });

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> RANCH = tab("ranch", "jsn-Craft：牧場",
            () -> new ItemStack(ModRanch.GOLDEN_EGG.get()), out -> {
                out.accept(ModRanch.FEEDER_ITEM.get());
                out.accept(ModRanch.FRESH_MILK.get());
                out.accept(ModRanch.PREMIUM_BEEF.get());
                out.accept(ModRanch.PREMIUM_PORK.get());
                out.accept(ModRanch.PREMIUM_MUTTON.get());
                out.accept(ModRanch.PREMIUM_CHICKEN.get());
                out.accept(ModRanch.GOLDEN_EGG.get());
                out.accept(ModRanch.TRUFFLE_HINT.get());
                all(out, MUTANT_EGGS);
            });

    public static void init() {}

    private ModTabs() {}
}
