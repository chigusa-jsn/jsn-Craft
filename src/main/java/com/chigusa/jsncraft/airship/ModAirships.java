package com.chigusa.jsncraft.airship;

import com.chigusa.jsncraft.cooking.ModCooking;
import com.chigusa.jsncraft.npc.ModEntities;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** 飛空艇・潜水艦の登録。 */
public final class ModAirships {
    public static final DeferredHolder<EntityType<?>, EntityType<Airship>> AIRSHIP = ModEntities.ENTITY_TYPES.register("airship",
            () -> EntityType.Builder.<Airship>of(Airship::new, MobCategory.MISC).sized(1.5F, 0.6F).clientTrackingRange(10).updateInterval(1).build("airship"));
    public static final DeferredHolder<EntityType<?>, EntityType<Airship>> SUBMARINE = ModEntities.ENTITY_TYPES.register("submarine",
            () -> EntityType.Builder.<Airship>of(Airship::new, MobCategory.MISC).sized(1.5F, 1.2F).clientTrackingRange(10).updateInterval(1).build("submarine"));
    public static final DeferredHolder<EntityType<?>, EntityType<Airship>> SHIP = ModEntities.ENTITY_TYPES.register("ship",
            () -> EntityType.Builder.<Airship>of(Airship::new, MobCategory.MISC).sized(1.5F, 0.8F).clientTrackingRange(10).updateInterval(1).build("ship"));
    public static final DeferredHolder<EntityType<?>, EntityType<ShipShell>> SHELL = ModEntities.ENTITY_TYPES.register("ship_shell",
            () -> EntityType.Builder.<ShipShell>of(ShipShell::new, MobCategory.MISC).sized(0.4F, 0.4F).clientTrackingRange(8).updateInterval(1).build("ship_shell"));

    public static final DeferredItem<AirshipItem> SMALL = ModEntities.ITEMS.register("airship_small",
            () -> new AirshipItem(1, 0, new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<AirshipItem> MEDIUM = ModEntities.ITEMS.register("airship_medium",
            () -> new AirshipItem(2, 0, new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    public static final DeferredItem<AirshipItem> LARGE = ModEntities.ITEMS.register("airship_large",
            () -> new AirshipItem(3, 0, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));
    public static final DeferredItem<AirshipItem> SUB_SMALL = ModEntities.ITEMS.register("submarine_small",
            () -> new AirshipItem(1, 1, new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<AirshipItem> SUB_MEDIUM = ModEntities.ITEMS.register("submarine_medium",
            () -> new AirshipItem(2, 1, new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    public static final DeferredItem<AirshipItem> SUB_LARGE = ModEntities.ITEMS.register("submarine_large",
            () -> new AirshipItem(3, 1, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));
    public static final DeferredItem<AirshipItem> SHIP_SMALL = ModEntities.ITEMS.register("ship_small",
            () -> new AirshipItem(1, 2, new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<AirshipItem> SHIP_MEDIUM = ModEntities.ITEMS.register("ship_medium",
            () -> new AirshipItem(2, 2, new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    public static final DeferredItem<AirshipItem> SHIP_LARGE = ModEntities.ITEMS.register("ship_large",
            () -> new AirshipItem(3, 2, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));
    public static final List<DeferredItem<AirshipItem>> ITEMS = List.of(SMALL, MEDIUM, LARGE, SUB_SMALL, SUB_MEDIUM, SUB_LARGE, SHIP_SMALL, SHIP_MEDIUM, SHIP_LARGE);

    /** 魚雷（見た目用。弾の絵に使う） */
    public static final DeferredItem<Item> TORPEDO = ModEntities.ITEMS.register("torpedo", () -> new Item(new Item.Properties()));

    public static final Map<VehicleAttachment, DeferredItem<AttachmentItem>> ATTACHMENTS = new EnumMap<>(VehicleAttachment.class);

    static {
        for (VehicleAttachment a : VehicleAttachment.values())
            ATTACHMENTS.put(a, ModEntities.ITEMS.register("vehicle_" + a.id, () -> new AttachmentItem(a,
                    new Item.Properties().stacksTo(1).rarity(a == VehicleAttachment.BOOSTER_3 ? Rarity.EPIC : a == VehicleAttachment.BOOSTER_2 || a == VehicleAttachment.AUTOPILOT ? Rarity.RARE : Rarity.UNCOMMON))));
    }

    public static final DeferredHolder<MenuType<?>, MenuType<AirshipMenu>> MENU = ModCooking.MENUS.register("airship",
            () -> IMenuTypeExtension.create(AirshipMenu::new));

    public static Item item(int tier) {
        return item(tier, 0);
    }

    /** kind：0 飛空艇 / 1 潜水艦 / 2 船 */
    public static Item item(int tier, int kind) {
        return ITEMS.get(Math.max(1, Math.min(3, tier)) - 1 + Math.max(0, Math.min(2, kind)) * 3).get();
    }

    public static void init() {}

    private ModAirships() {}
}
