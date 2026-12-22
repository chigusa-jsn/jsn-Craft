package com.chigusa.jsncraft.compat.jei;

import com.chigusa.jsncraft.JsnCraft;
import com.chigusa.jsncraft.affix.Affixes;
import com.chigusa.jsncraft.affix.GearProduction;
import com.chigusa.jsncraft.alchemy.ElixirData;
import com.chigusa.jsncraft.alchemy.Elixirs;
import com.chigusa.jsncraft.alchemy.ModAlchemy;
import com.chigusa.jsncraft.alchemy.Transmutes;
import com.chigusa.jsncraft.compat.JeiHook;
import com.chigusa.jsncraft.cooking.ModCooking;
import com.chigusa.jsncraft.furnace.ModFurnaces;
import com.chigusa.jsncraft.jewelry.Jewels;
import com.chigusa.jsncraft.jewelry.ModJewelry;
import com.chigusa.jsncraft.network.CookingRecipesPayload;
import com.chigusa.jsncraft.smithing.ModSmithing;
import com.chigusa.jsncraft.smithing.SmithingService;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * JEI：jsn-Craft の作業台のレシピを出す。
 * 調理台・酒樽のレシピはサーバーから届くので、届いたら入れ替える（JeiHook）。
 */
@JeiPlugin
public class JsnJeiPlugin implements IModPlugin {
    private static RecipeType<SimpleRecipe> type(String path) {
        return RecipeType.create(JsnCraft.MODID, path, SimpleRecipe.class);
    }

    public static final RecipeType<SimpleRecipe> COOKING = type("cooking");
    public static final RecipeType<SimpleRecipe> BREWING = type("brewing");
    public static final RecipeType<SimpleRecipe> ALCHEMY = type("alchemy");
    public static final RecipeType<SimpleRecipe> TRANSMUTE = type("transmute");
    public static final RecipeType<SimpleRecipe> JEWEL_MAKE = type("jewel_make");
    public static final RecipeType<SimpleRecipe> JEWEL_POLISH = type("jewel_polish");
    public static final RecipeType<SimpleRecipe> JEWEL_UNIQUE = type("jewel_unique");
    public static final RecipeType<SimpleRecipe> FORGE = type("forge");
    public static final RecipeType<SimpleRecipe> WORKSHOP = type("workshop");
    public static final RecipeType<SimpleRecipe> COKE = type("coke_oven");
    public static final RecipeType<SimpleRecipe> SAWMILL = type("sawmill");

    private static IJeiRuntime runtime;
    private static List<SimpleRecipe> shownCooking = List.of(), shownBrewing = List.of();

    @Override
    public ResourceLocation getPluginUid() {
        return JsnCraft.id("jei");
    }

    // ---------------------------------------------------------------- 表示の形

    @Override
    public void registerCategories(IRecipeCategoryRegistration reg) {
        IGuiHelper g = reg.getJeiHelpers().getGuiHelper();
        reg.addRecipeCategories(
                new SimpleCategory(g, COOKING, "調理台", stack(ModCooking.COOKING_STATION_ITEM), 1, 1),
                new SimpleCategory(g, BREWING, "酒樽", stack(ModCooking.BREWING_BARREL_ITEM), 1, 1),
                new SimpleCategory(g, ALCHEMY, "調合台：調合", stack(ModAlchemy.TABLE_ITEM), 1, 2),
                new SimpleCategory(g, TRANSMUTE, "調合台：錬金", stack(ModAlchemy.TABLE_ITEM), 1, 2),
                new SimpleCategory(g, JEWEL_MAKE, "細工台：装飾品を作る", stack(ModJewelry.TABLE_ITEM), 1, 2),
                new SimpleCategory(g, JEWEL_POLISH, "細工台：研磨", stack(ModJewelry.TABLE_ITEM), 1, 1),
                new SimpleCategory(g, JEWEL_UNIQUE, "細工台：特別な装飾品", stack(ModJewelry.TABLE_ITEM), 1, 3),
                new SimpleCategory(g, FORGE, "鍛冶台：製作", stack(ModSmithing.FORGE_ITEM), 1, 1),
                new SimpleCategory(g, WORKSHOP, "工房の親方：生産", new ItemStack(Items.SMITHING_TABLE), 2, 2),
                new SimpleCategory(g, COKE, "コークス炉", stack(ModFurnaces.COKE_OVEN_ITEM), 1, 1),
                new SimpleCategory(g, SAWMILL, "製材台", stack(ModFurnaces.SAWMILL_ITEM), 1, 1),
                new EvoCategory(g));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration reg) {
        reg.addRecipeCatalyst(stack(ModCooking.COOKING_STATION_ITEM), COOKING);
        reg.addRecipeCatalyst(stack(ModCooking.BREWING_BARREL_ITEM), BREWING);
        reg.addRecipeCatalyst(stack(ModAlchemy.TABLE_ITEM), ALCHEMY, TRANSMUTE);
        reg.addRecipeCatalyst(stack(ModJewelry.TABLE_ITEM), JEWEL_MAKE, JEWEL_POLISH, JEWEL_UNIQUE);
        reg.addRecipeCatalyst(stack(ModSmithing.FORGE_ITEM), FORGE);
        reg.addRecipeCatalyst(stack(ModFurnaces.COKE_OVEN_ITEM), COKE);
        reg.addRecipeCatalyst(stack(ModFurnaces.SAWMILL_ITEM), SAWMILL);
        reg.addRecipeCatalyst(new ItemStack(com.chigusa.jsncraft.weapon.evo.EvoTable.TABLE_ITEM.get()), EvoCategory.TYPE);
        reg.addRecipeCatalyst(stack(ModFurnaces.BIG_FURNACE_ITEM), RecipeTypes.SMELTING);   // 大きい炉はかまどのレシピ
    }

    // ---------------------------------------------------------------- レシピ

    @Override
    public void registerRecipes(IRecipeRegistration reg) {
        shownCooking = cooking(false);
        shownBrewing = cooking(true);
        reg.addRecipes(COOKING, shownCooking);
        reg.addRecipes(BREWING, shownBrewing);
        reg.addRecipes(ALCHEMY, safe(JsnJeiPlugin::alchemy));
        reg.addRecipes(TRANSMUTE, safe(JsnJeiPlugin::transmute));
        reg.addRecipes(JEWEL_MAKE, safe(JsnJeiPlugin::jewelMake));
        reg.addRecipes(JEWEL_POLISH, safe(JsnJeiPlugin::jewelPolish));
        reg.addRecipes(JEWEL_UNIQUE, safe(JsnJeiPlugin::jewelUnique));
        reg.addRecipes(FORGE, safe(JsnJeiPlugin::forge));
        reg.addRecipes(WORKSHOP, safe(JsnJeiPlugin::workshop));
        reg.addRecipes(COKE, safe(JsnJeiPlugin::coke));
        reg.addRecipes(SAWMILL, safe(JsnJeiPlugin::sawmill));
        shownEvo = evoRecipes();
        reg.addRecipes(EvoCategory.TYPE, shownEvo);

        // 調合の追加素材は、何に効くかを説明に
        for (Elixirs.Additive a : Elixirs.ADDITIVES) {
            try {
                Item it = a.item().get();
                if (it != null && it != Items.AIR)
                    reg.addIngredientInfo(new ItemStack(it), mezz.jei.api.constants.VanillaTypes.ITEM_STACK, Component.literal("【調合台の追加素材】"), Component.literal(a.desc()));
            } catch (Exception ignored) {
            }
        }
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime rt) {
        runtime = rt;
        JeiHook.refreshCooking = JsnJeiPlugin::refreshCooking;
        refreshCooking();   // 先にレシピが届いていたとき
        JeiHook.refreshEvo = JsnJeiPlugin::refreshEvo;
        hiddenEvo.clear();
        refreshEvo();
    }

    @Override
    public void onRuntimeUnavailable() {
        runtime = null;
        JeiHook.refreshCooking = null;
        JeiHook.refreshEvo = null;
    }

    // ---------------------------------------------------------------- 進化台

    private static List<EvoRecipe> shownEvo = List.of();
    /** JEI の一覧から隠している分岐ツリーの武器（作ったことがないもの） */
    private static final java.util.Set<Item> hiddenEvo = new java.util.HashSet<>();

    private static boolean necroUnlocked() {
        return com.chigusa.jsncraft.secret.SecretSyncPayload.client.contains(com.chigusa.jsncraft.secret.Secrets.NECROMANCER.toString());
    }

    private static Item evoItem(String id) {
        return BuiltInRegistries.ITEM.get(JsnCraft.id(id));
    }

    private static List<EvoRecipe> evoRecipes() {
        java.util.Set<String> known = com.chigusa.jsncraft.network.EvoKnownPayload.client;
        List<EvoRecipe> out = new ArrayList<>();
        boolean necro = necroUnlocked();
        for (var n : com.chigusa.jsncraft.weapon.evo.EvoTree.NODES.values()) {
            if (n.parent() == null) continue;
            if (n.w().secret() && !necro) continue;   // 大鎌（かくし職業）は解放するまで出さない
            var pn = com.chigusa.jsncraft.weapon.evo.EvoTree.NODES.get(n.parent());
            boolean fromKnown = pn == null || pn.kind() == com.chigusa.jsncraft.weapon.evo.EvoTree.Kind.START || known.contains(n.parent());
            ItemStack from = fromKnown ? new ItemStack(evoItem(n.parent())) : ItemStack.EMPTY;
            ItemStack to = known.contains(n.id()) ? new ItemStack(evoItem(n.id())) : ItemStack.EMPTY;
            List<List<ItemStack>> mats = new ArrayList<>();
            for (var need : n.needs()) {
                Item it = need.resolve();
                if (it != Items.AIR) mats.add(List.of(new ItemStack(it, need.count())));
            }
            out.add(new EvoRecipe(n, from, pn == null ? "" : pn.name(), mats, to));
        }
        return out;
    }

    /** 作ったことのある武器が変わったら、進化台のレシピと、一覧に出す武器を入れ替える */
    private static void refreshEvo() {
        IJeiRuntime rt = runtime;
        if (rt == null) return;
        var rm = rt.getRecipeManager();
        if (!shownEvo.isEmpty()) rm.hideRecipes(EvoCategory.TYPE, shownEvo);
        shownEvo = evoRecipes();
        if (!shownEvo.isEmpty()) rm.addRecipes(EvoCategory.TYPE, shownEvo);
        java.util.Set<String> known = com.chigusa.jsncraft.network.EvoKnownPayload.client;
        List<ItemStack> hide = new ArrayList<>(), show = new ArrayList<>();
        for (var d : com.chigusa.jsncraft.weapon.evo.EvoTable.ALL) {
            Item it = d.get();
            // 進化した武器は JEI の一覧には出さない（職業メニューの武器図鑑で見る）。はじめの武器だけ出す
            boolean k = it instanceof com.chigusa.jsncraft.weapon.evo.EvoItem ei && ei.node().kind() == com.chigusa.jsncraft.weapon.evo.EvoTree.Kind.START
                    && (!ei.node().w().secret() || necroUnlocked());
            if (!k && hiddenEvo.add(it)) hide.add(new ItemStack(it));
            if (k && hiddenEvo.remove(it)) show.add(new ItemStack(it));
        }
        // 死霊の書・死霊使いの服：解放するまで一覧に出さない（死霊の書は、手に入れた人が「なんだこれ？」となるように）
        List<Item> secret = new ArrayList<>();
        secret.add(com.chigusa.jsncraft.necro.ModNecro.TOME.get());
        for (var d : com.chigusa.jsncraft.armor.ModArmor.ITEMS) if (d.get().style.secret()) secret.add(d.get());
        for (Item it : secret) {
            if (!necroUnlocked() && hiddenEvo.add(it)) hide.add(new ItemStack(it));
            if (necroUnlocked() && hiddenEvo.remove(it)) show.add(new ItemStack(it));
        }
        // 死霊使いの服を鍛冶台で上げるレシピも隠す
        try {
            var level = Minecraft.getInstance().level;
            if (level != null) {
                List<net.minecraft.world.item.crafting.RecipeHolder<net.minecraft.world.item.crafting.SmithingRecipe>> sm = new ArrayList<>();
                for (var h : level.getRecipeManager().getAllRecipesFor(net.minecraft.world.item.crafting.RecipeType.SMITHING))
                    if (h.id().getNamespace().equals(JsnCraft.MODID) && h.id().getPath().startsWith("necro_")) sm.add(h);
                if (!sm.isEmpty()) {
                    if (necroUnlocked()) rm.unhideRecipes(RecipeTypes.SMITHING, sm);
                    else rm.hideRecipes(RecipeTypes.SMITHING, sm);
                }
            }
        } catch (Throwable t) {
            JsnCraft.LOGGER.warn("JEI：死霊使いの服のレシピを隠せませんでした", t);
        }
        var im = rt.getIngredientManager();
        if (!hide.isEmpty()) im.removeIngredientsAtRuntime(mezz.jei.api.constants.VanillaTypes.ITEM_STACK, hide);
        if (!show.isEmpty()) im.addIngredientsAtRuntime(mezz.jei.api.constants.VanillaTypes.ITEM_STACK, show);
    }

    /** 調理台・酒樽のレシピを、今届いているものに入れ替える */
    private static void refreshCooking() {
        IJeiRuntime rt = runtime;
        if (rt == null) return;
        var rm = rt.getRecipeManager();
        List<SimpleRecipe> c = cooking(false), b = cooking(true);
        if (!shownCooking.isEmpty()) rm.hideRecipes(COOKING, shownCooking);
        if (!shownBrewing.isEmpty()) rm.hideRecipes(BREWING, shownBrewing);
        if (!c.isEmpty()) rm.addRecipes(COOKING, c);
        if (!b.isEmpty()) rm.addRecipes(BREWING, b);
        shownCooking = c;
        shownBrewing = b;
    }

    private static List<SimpleRecipe> safe(Supplier<List<SimpleRecipe>> s) {
        try {
            return s.get();
        } catch (Exception e) {
            JsnCraft.LOGGER.warn("JEI のレシピを作れませんでした", e);
            return List.of();
        }
    }

    private static ItemStack stack(Supplier<? extends Item> s) {
        try {
            Item i = s.get();
            return i == null ? ItemStack.EMPTY : new ItemStack(i);
        } catch (Exception e) {
            return ItemStack.EMPTY;
        }
    }

    private static ItemStack stack(Supplier<? extends Item> s, int n) {
        ItemStack st = stack(s);
        if (!st.isEmpty()) st.setCount(Math.max(1, n));
        return st;
    }

    /** 調理のレシピの材料の書き方（"#タグ" か "アイテムID"）から、候補を */
    private static List<ItemStack> spec(String s) {
        List<ItemStack> out = new ArrayList<>();
        if (s.startsWith("#")) {
            ResourceLocation id = ResourceLocation.tryParse(s.substring(1));
            if (id != null) {
                BuiltInRegistries.ITEM.getTag(TagKey.create(Registries.ITEM, id))
                        .ifPresent(set -> set.forEach(h -> out.add(new ItemStack(h))));
            }
            return out;
        }
        ResourceLocation id = ResourceLocation.tryParse(s);
        if (id == null) return out;
        Item it = BuiltInRegistries.ITEM.get(id);
        if (it != Items.AIR) out.add(new ItemStack(it));
        ResourceLocation pre = com.chigusa.jsncraft.ranch.RanchIngredients.premiumFor(id);   // 牧場の上質な材料でもOK
        if (pre != null) {
            Item p = BuiltInRegistries.ITEM.get(pre);
            if (p != Items.AIR) out.add(new ItemStack(p));
        }
        return out;
    }

    // ---- 調理台・酒樽（サーバーから届いた一覧） ----
    private static List<SimpleRecipe> cooking(boolean brewing) {
        List<CookingRecipesPayload.Entry> list = brewing
                ? com.chigusa.jsncraft.client.BrewingScreen.BrewingRecipesCache.list()
                : CookingRecipesPayload.client.recipes();
        List<SimpleRecipe> out = new ArrayList<>();
        for (CookingRecipesPayload.Entry e : list) {
            SimpleRecipe.Builder b = SimpleRecipe.of();
            for (String s : e.ingredients()) b.in(spec(s));
            b.out(e.result().copy());
            b.note((brewing ? "醸造" : "調理") + "の腕 Lv" + e.level() + " から");
            SimpleRecipe r = b.build();
            if (r != null) out.add(r);
        }
        return out;
    }

    // ---- 調合台：調合（ビン＋主素材） ----
    private static List<SimpleRecipe> alchemy() {
        List<SimpleRecipe> out = new ArrayList<>();
        for (Elixirs.Type t : Elixirs.TYPES) {
            SimpleRecipe r = SimpleRecipe.of()
                    .in(new ItemStack(Items.GLASS_BOTTLE))
                    .in(stack(t.main()))
                    .out(ModAlchemy.make(t, ElixirData.DEFAULT, 1))
                    .note("調合の腕 Lv" + t.unlock() + " から（錬金術師）")
                    .note("追加素材を3つまで足せる（強さ・長さ・投げ薬など）")
                    .build();
            if (r != null) out.add(r);
        }
        return out;
    }

    // ---- 調合台：錬金（錬金の賢者だけ） ----
    private static List<SimpleRecipe> transmute() {
        List<SimpleRecipe> out = new ArrayList<>();
        for (Transmutes.Recipe t : Transmutes.LIST) {
            SimpleRecipe.Builder b = SimpleRecipe.of().in(stack(t.a(), t.aCount()));
            if (t.hasB()) b.in(stack(t.b(), t.bCount()));
            SimpleRecipe r = b.out(stack(t.out(), t.outCount()))
                    .note("錬金の賢者 Lv" + t.unlock() + " から（" + t.group() + "）")
                    .note("経験値 " + t.xp() + " レベルを使う")
                    .build();
            if (r != null) out.add(r);
        }
        return out;
    }

    // ---- 細工台：装飾品（金属 → 指輪・首飾り…） ----
    private static List<SimpleRecipe> jewelMake() {
        List<SimpleRecipe> out = new ArrayList<>();
        for (Jewels.Tier t : Jewels.TIERS) {
            for (Jewels.Kind k : Jewels.KINDS) {
                SimpleRecipe r = SimpleRecipe.of()
                        .in(stack(t.metal(), t.count()))
                        .out(new ItemStack(ModJewelry.jewelry(t, k)))
                        .note("細工の腕 Lv" + t.unlock() + " から（細工師）")
                        .note("宝石の穴 " + t.sockets() + " つ")
                        .build();
                if (r != null) out.add(r);
            }
        }
        return out;
    }

    // ---- 細工台：研磨（原石 → 宝石） ----
    private static List<SimpleRecipe> jewelPolish() {
        List<SimpleRecipe> out = new ArrayList<>();
        int n = Math.min(ModJewelry.RAW_GEMS.size(), ModJewelry.GEMS.size());
        for (int i = 0; i < n; i++) {
            SimpleRecipe r = SimpleRecipe.of().in(stack(ModJewelry.RAW_GEMS.get(i))).out(stack(ModJewelry.GEMS.get(i)))
                    .note("細工師ならだれでも").build();
            if (r != null) out.add(r);
        }
        return out;
    }

    // ---- 細工台：特別な装飾品 ----
    private static List<SimpleRecipe> jewelUnique() {
        List<SimpleRecipe> out = new ArrayList<>();
        for (Jewels.Unique u : Jewels.UNIQUES) {
            if (u.index() >= ModJewelry.UNIQUES.size()) continue;
            SimpleRecipe r = SimpleRecipe.of()
                    .in(stack(u.a(), u.aCount()))
                    .in(stack(u.b(), u.bCount()))
                    .out(stack(ModJewelry.UNIQUES.get(u.index())))
                    .note("宝飾師だけ（細工の腕 Lv" + u.unlock() + " から）")
                    .note(u.specialText())
                    .build();
            if (r != null) out.add(r);
        }
        return out;
    }

    // ---- 鍛冶台：製作（砥石・特別な矢など） ----
    private static List<SimpleRecipe> forge() {
        List<SimpleRecipe> out = new ArrayList<>();
        for (SmithingService.Craft c : SmithingService.CRAFTS) {
            SimpleRecipe.Builder b = SimpleRecipe.of();
            if (c.base() != null) b.in(new ItemStack(c.base(), Math.max(1, c.baseCount())));
            b.in(new ItemStack(c.input(), Math.max(1, c.count())));
            b.out(new ItemStack(c.output().get(), Math.max(1, c.outCount())));
            b.note(SmithingService.levelText(c.minLevel()) + " から");
            SimpleRecipe r = b.build();
            if (r != null) out.add(r);
        }
        return out;
    }

    // ---- 工房の親方：生産（段階2・3・ネザライトの職業装備） ----
    private static List<SimpleRecipe> workshop() {
        List<SimpleRecipe> out = new ArrayList<>();
        for (Affixes.Gear g : Affixes.gear()) {
            GearProduction.Recipe rec = GearProduction.recipe(g.item());
            if (rec == null) continue;
            SimpleRecipe.Builder b = SimpleRecipe.of();
            for (GearProduction.Need n : rec.needs()) b.in(withCount(n.ing(), n.n()));
            b.out(new ItemStack(g.item()));
            b.note("工房の親方の「作る」で生産");
            b.note("お金：カジノチップ " + rec.chips() + " 枚ぶん");
            SimpleRecipe r = b.build();
            if (r != null) out.add(r);
        }
        return out;
    }

    private static List<ItemStack> withCount(Ingredient ing, int n) {
        List<ItemStack> l = new ArrayList<>();
        for (ItemStack s : ing.getItems()) l.add(s.copyWithCount(Math.max(1, n)));
        return l;
    }

    // ---- コークス炉 ----
    private static List<SimpleRecipe> coke() {
        List<SimpleRecipe> out = new ArrayList<>();
        add(out, SimpleRecipe.of().in(List.of(new ItemStack(Items.COAL), new ItemStack(Items.CHARCOAL))).out(stack(ModFurnaces.COKE)).note("掘り師だけ。腕が上がると多めに取れる"));
        add(out, SimpleRecipe.of().in(new ItemStack(Items.COAL_BLOCK)).out(stack(ModFurnaces.COKE_BLOCK_ITEM)).note("掘り師だけ。腕が上がると多めに取れる"));
        add(out, SimpleRecipe.of().in(List.of(new ItemStack(Items.COBBLESTONE), new ItemStack(Items.STONE))).out(new ItemStack(Items.COAL)).note("ときどき取れる（25%〜）"));
        add(out, SimpleRecipe.of().in(List.of(new ItemStack(Items.COBBLED_DEEPSLATE), new ItemStack(Items.DEEPSLATE))).out(new ItemStack(Items.COAL)).note("ときどき取れる（35%〜）"));
        return out;
    }

    private static void add(List<SimpleRecipe> out, SimpleRecipe.Builder b) {
        SimpleRecipe r = b.build();
        if (r != null) out.add(r);
    }

    // ---- 製材台：原木・竹・板を、材料1つの作業台レシピで ----
    private static List<SimpleRecipe> sawmill() {
        List<SimpleRecipe> out = new ArrayList<>();
        var level = Minecraft.getInstance().level;
        if (level == null) return out;
        var rm = level.getRecipeManager();
        for (Item item : BuiltInRegistries.ITEM) {
            ItemStack in = new ItemStack(item);
            if (!(in.is(ItemTags.LOGS) || in.is(ItemTags.BAMBOO_BLOCKS) || in.is(ItemTags.PLANKS))) continue;
            ItemStack res = ItemStack.EMPTY;
            for (var h : rm.getAllRecipesFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING)) {
                var ings = h.value().getIngredients().stream().filter(i -> !i.isEmpty()).toList();
                if (ings.size() != 1 || !ings.get(0).test(in)) continue;
                ItemStack r;
                try {
                    r = h.value().getResultItem(level.registryAccess());
                } catch (Exception e) {
                    continue;
                }
                if (r.isEmpty() || r.is(item)) continue;
                if (res.isEmpty() || r.is(ItemTags.PLANKS)) res = r.copy();
            }
            if (!res.isEmpty()) add(out, SimpleRecipe.of().in(in).out(res).note("伐り手だけ。腕が上がると多めに取れる"));
        }
        return out;
    }
}
