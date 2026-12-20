package com.chigusa.jsncraft.weapon;

import com.chigusa.jsncraft.npc.ModEntities;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.neoforge.registries.DeferredItem;

import java.util.ArrayList;
import java.util.List;

/** 職業武器（6段階）と、全職業共通の鍛冶型。 */
public final class ModWeapons {

    public static final List<DeferredItem<StaffItem>> STAFFS = new ArrayList<>();
    public static final List<DeferredItem<GrimoireItem>> GRIMOIRES = new ArrayList<>();
    public static final List<DeferredItem<HolyStaffItem>> HOLY_STAFFS = new ArrayList<>();
    public static final List<DeferredItem<JobAxeItem>> JOB_AXES = new ArrayList<>();
    public static final List<DeferredItem<JobSwordItem>> JOB_SWORDS = new ArrayList<>();
    public static final List<DeferredItem<JobBowItem>> JOB_BOWS = new ArrayList<>();
    public static final List<DeferredItem<KatanaItem>> KATANAS = new ArrayList<>();
    public static final List<DeferredItem<TowerShieldItem>> TOWER_SHIELDS = new ArrayList<>();
    public static final List<DeferredItem<JobSpearItem>> SPEARS = new ArrayList<>();
    public static final List<DeferredItem<SeaTridentItem>> SEA_TRIDENTS = new ArrayList<>();
    public static final List<DeferredItem<GauntletItem>> GAUNTLETS = new ArrayList<>();
    public static final List<DeferredItem<DaggerItem>> DAGGERS = new ArrayList<>();
    public static final List<DeferredItem<WhipItem>> WHIPS = new ArrayList<>();
    public static final List<DeferredItem<CardDeckItem>> CARDS = new ArrayList<>();

    /** 銀インゴット・聖水晶（聖杖の2・3段目の素材） */
    public static final DeferredItem<Item> SILVER_INGOT = ModEntities.ITEMS.register("silver_ingot", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> HOLY_CRYSTAL = ModEntities.ITEMS.register("holy_crystal",
            () -> new Item(new Item.Properties().rarity(Rarity.UNCOMMON)));

    /** 精霊石（魔導書の3段目の素材） */
    public static final DeferredItem<Item> SPIRIT_STONE = ModEntities.ITEMS.register("spirit_stone",
            () -> new Item(new Item.Properties().rarity(Rarity.UNCOMMON)));

    /** 精霊の岩壁（アースウォール。時間で消える） */
    public static final net.neoforged.neoforge.registries.DeferredBlock<SpiritRockBlock> SPIRIT_ROCK =
            com.chigusa.jsncraft.cooking.ModCooking.BLOCKS.register("spirit_rock", () -> new SpiritRockBlock(
                    net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
                            .mapColor(net.minecraft.world.level.material.MapColor.STONE).strength(1.5F, 6.0F)
                            .lightLevel(st -> 6).noLootTable()
                            .sound(net.minecraft.world.level.block.SoundType.STONE)));

    /** 2段目・3段目の鍛冶型（作業台で作れる） */
    public static final DeferredItem<TemplateItem> TEMPLATE_2 = ModEntities.ITEMS.register("job_template_2",
            () -> new TemplateItem(new Item.Properties(), "職業防具 1段目 → 2段目／武器の2段目の進化"));
    public static final DeferredItem<TemplateItem> TEMPLATE_3 = ModEntities.ITEMS.register("job_template_3",
            () -> new TemplateItem(new Item.Properties().rarity(Rarity.UNCOMMON), "職業防具 2段目 → 3段目／武器の3段目の進化"));
    /** 4段目はバニラの「ネザライト強化」の鍛冶型 */
    /** 5段目・6段目（強敵や宝箱から。素材で複製できる） */
    /** 虚銀の鍛冶型（エンドの外側の島の宝箱や中ボスから） */
    public static final DeferredItem<TemplateItem> TEMPLATE_UTSURO = ModEntities.ITEMS.register("utsuro_silver_template",
            () -> new TemplateItem(new Item.Properties().rarity(Rarity.RARE), "職業防具 ネザライト → 虚銀／武器の5段目の進化"));
    public static final DeferredItem<TemplateItem> TEMPLATE_MOON = ModEntities.ITEMS.register("moon_silver_template",
            () -> new TemplateItem(new Item.Properties().rarity(Rarity.RARE), "職業防具 虚銀 → 月銀／武器の6段目の進化"));
    public static final DeferredItem<TemplateItem> TEMPLATE_STAR = ModEntities.ITEMS.register("star_silver_template",
            () -> new TemplateItem(new Item.Properties().rarity(Rarity.EPIC).fireResistant(), "職業防具 月銀 → 星銀／武器の7段目の進化"));

    public static final List<DeferredItem<TemplateItem>> TEMPLATES = List.of(TEMPLATE_2, TEMPLATE_3, TEMPLATE_UTSURO, TEMPLATE_MOON, TEMPLATE_STAR);

    static {
        for (StaffItem.Tier t : StaffItem.TIERS) STAFFS.add(ModEntities.ITEMS.register(t.id(), () -> new StaffItem(t)));
        for (StaffItem.Tier t : GrimoireItem.TIERS) GRIMOIRES.add(ModEntities.ITEMS.register(t.id(), () -> new GrimoireItem(t)));
        for (StaffItem.Tier t : HolyStaffItem.TIERS) HOLY_STAFFS.add(ModEntities.ITEMS.register(t.id(), () -> new HolyStaffItem(t)));
        for (JobAxeItem.Spec s : JobAxeItem.SPECS) JOB_AXES.add(ModEntities.ITEMS.register(s.id(), () -> new JobAxeItem(s)));
        for (JobSwordItem.Spec s : JobSwordItem.SPECS) JOB_SWORDS.add(ModEntities.ITEMS.register(s.id(), () -> new JobSwordItem(s)));
        for (JobBowItem.Spec s : JobBowItem.SPECS) JOB_BOWS.add(ModEntities.ITEMS.register(s.id(), () -> new JobBowItem(s)));
        for (KatanaItem.Spec s : KatanaItem.SPECS) KATANAS.add(ModEntities.ITEMS.register(s.id(), () -> new KatanaItem(s)));
        for (TowerShieldItem.Spec s : TowerShieldItem.SPECS) TOWER_SHIELDS.add(ModEntities.ITEMS.register(s.id(), () -> new TowerShieldItem(s)));
        for (JobSpearItem.Spec s : JobSpearItem.SPECS) SPEARS.add(ModEntities.ITEMS.register(s.id(), () -> new JobSpearItem(s)));
        for (SeaTridentItem.Spec s : SeaTridentItem.SPECS) SEA_TRIDENTS.add(ModEntities.ITEMS.register(s.id(), () -> new SeaTridentItem(s)));
        for (GauntletItem.Spec s : GauntletItem.SPECS) GAUNTLETS.add(ModEntities.ITEMS.register(s.id(), () -> new GauntletItem(s)));
        for (DaggerItem.Spec s : DaggerItem.SPECS) DAGGERS.add(ModEntities.ITEMS.register(s.id(), () -> new DaggerItem(s)));
        for (WhipItem.Spec s : WhipItem.SPECS) WHIPS.add(ModEntities.ITEMS.register(s.id(), () -> new WhipItem(s)));
        for (CardDeckItem.Spec s : CardDeckItem.SPECS) CARDS.add(ModEntities.ITEMS.register(s.id(), () -> new CardDeckItem(s)));
    }

    public static void init() {}

    private ModWeapons() {}
}
