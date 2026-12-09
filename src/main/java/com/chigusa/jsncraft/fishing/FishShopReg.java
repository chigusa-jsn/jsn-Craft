package com.chigusa.jsncraft.fishing;

import com.chigusa.jsncraft.cooking.ModCooking;
import com.chigusa.jsncraft.npc.ModEntities;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/** 魚屋の登録 */
public final class FishShopReg {
    public static final DeferredHolder<EntityType<?>, EntityType<FishmongerEntity>> FISHMONGER = ModEntities.ENTITY_TYPES.register("fishmonger",
            () -> EntityType.Builder.of(FishmongerEntity::new, MobCategory.MISC).sized(0.6F, 1.8F).clientTrackingRange(10).build("fishmonger"));
    public static final DeferredItem<DeferredSpawnEggItem> FISHMONGER_EGG = ModEntities.ITEMS.register("fishmonger_spawn_egg",
            () -> new DeferredSpawnEggItem(FISHMONGER, 0x2A6A9A, 0xF0F0E8, new Item.Properties()));
    public static final DeferredHolder<MenuType<?>, MenuType<FishShopMenu>> MENU = ModCooking.MENUS.register("fish_shop",
            () -> new MenuType<>(FishShopMenu::new, FeatureFlags.DEFAULT_FLAGS));

    public static void init() {}

    private FishShopReg() {}
}
