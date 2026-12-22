package com.chigusa.jsncraft.necro;

import com.chigusa.jsncraft.JsnCraft;
import com.chigusa.jsncraft.npc.ModEntities;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/** ネクロマンサー：死霊の書と、しもべの種類。 */
@EventBusSubscriber(modid = JsnCraft.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class ModNecro {

    public static final DeferredItem<NecroTomeItem> TOME = ModEntities.ITEMS.register("necro_tome",
            () -> new NecroTomeItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));

    public static final DeferredHolder<EntityType<?>, EntityType<NecroSkeleton>> SKELETON = ModEntities.ENTITY_TYPES.register("necro_skeleton",
            () -> EntityType.Builder.of(NecroSkeleton::new, MobCategory.MISC).sized(0.6F, 1.99F).eyeHeight(1.74F).clientTrackingRange(10).build("necro_skeleton"));
    public static final DeferredHolder<EntityType<?>, EntityType<NecroKnight>> KNIGHT = ModEntities.ENTITY_TYPES.register("necro_knight",
            () -> EntityType.Builder.of(NecroKnight::new, MobCategory.MISC).fireImmune().sized(0.7F, 2.4F).eyeHeight(2.1F).clientTrackingRange(10).build("necro_knight"));
    public static final DeferredHolder<EntityType<?>, EntityType<NecroWraith>> WRAITH = ModEntities.ENTITY_TYPES.register("necro_wraith",
            () -> EntityType.Builder.of(NecroWraith::new, MobCategory.MISC).fireImmune().sized(0.4F, 0.8F).eyeHeight(0.51875F).clientTrackingRange(10).build("necro_wraith"));
    public static final DeferredHolder<EntityType<?>, EntityType<NecroBoneDragon>> DRAGON = ModEntities.ENTITY_TYPES.register("necro_bone_dragon",
            () -> EntityType.Builder.of(NecroBoneDragon::new, MobCategory.MISC).fireImmune().sized(1.6F, 1.3F).passengerAttachments(1.15F).clientTrackingRange(12).build("necro_bone_dragon"));

    @SubscribeEvent
    public static void onAttributes(EntityAttributeCreationEvent event) {
        event.put(SKELETON.get(), AbstractSkeleton.createAttributes().add(Attributes.FOLLOW_RANGE, 32.0).build());
        event.put(KNIGHT.get(), AbstractSkeleton.createAttributes().add(Attributes.FOLLOW_RANGE, 32.0).add(Attributes.KNOCKBACK_RESISTANCE, 0.6).build());
        event.put(WRAITH.get(), Vex.createAttributes().add(Attributes.FOLLOW_RANGE, 32.0).build());
        event.put(DRAGON.get(), net.minecraft.world.entity.Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 90).add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 8).add(Attributes.FOLLOW_RANGE, 32.0).add(Attributes.FLYING_SPEED, 0.7).add(Attributes.STEP_HEIGHT, 1.0).build());
    }

    public static void init() {}

    private ModNecro() {}
}
