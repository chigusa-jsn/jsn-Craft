package com.chigusa.jsncraft.affix;

import com.chigusa.jsncraft.npc.ModEntities;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/** ハクスラ装備：装備のかけら・工房の親方 */
public final class ModAffix {
    public static final DeferredItem<Item> SHARD = ModEntities.ITEMS.registerSimpleItem("gear_shard", new Item.Properties().rarity(Rarity.UNCOMMON));

    public static final DeferredHolder<EntityType<?>, EntityType<WorkshopMasterEntity>> WORKSHOP_MASTER = ModEntities.ENTITY_TYPES.register(
            "workshop_master",
            () -> EntityType.Builder.of(WorkshopMasterEntity::new, MobCategory.MISC).sized(0.6F, 1.8F).clientTrackingRange(10).build("workshop_master"));

    public static final DeferredItem<DeferredSpawnEggItem> WORKSHOP_MASTER_EGG = ModEntities.ITEMS.register("workshop_master_spawn_egg",
            () -> new DeferredSpawnEggItem(WORKSHOP_MASTER, 0x6B4423, 0xD9C08A, new Item.Properties()));

    public static final DeferredItem<UnidentifiedItem> UNID_ARMOR = ModEntities.ITEMS.register("unidentified_armor",
            () -> new UnidentifiedItem("A", new Item.Properties().stacksTo(16)));
    public static final DeferredItem<UnidentifiedItem> UNID_WEAPON = ModEntities.ITEMS.register("unidentified_weapon",
            () -> new UnidentifiedItem("W", new Item.Properties().stacksTo(16)));

    public static void init() {}

    private ModAffix() {}
}
