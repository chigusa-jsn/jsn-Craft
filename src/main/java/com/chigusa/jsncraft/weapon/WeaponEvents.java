package com.chigusa.jsncraft.weapon;

import com.chigusa.jsncraft.JsnCraft;
import com.chigusa.jsncraft.smithing.SmithData;
import com.chigusa.jsncraft.stat.ModAttributes;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.ElderGuardian;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;
import net.neoforged.neoforge.event.LootTableLoadEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;

import java.util.Map;

/** 職業武器：杖の魔法の能力値、月銀・星銀の鍛冶型の入手（ボスと宝箱）。 */
@EventBusSubscriber(modid = JsnCraft.MODID)
public final class WeaponEvents {

    // ================= 杖の能力値 =================

    @SubscribeEvent
    public static void onModifiers(ItemAttributeModifierEvent event) {
        ItemStack stack = event.getItemStack();
        // 分岐ツリーの武器（迅・極）：会心率（大盾は左手なので無し）
        if (stack.getItem() instanceof com.chigusa.jsncraft.weapon.evo.EvoItem evo && !(stack.getItem() instanceof TowerShieldItem)
                && !(stack.getItem() instanceof com.chigusa.jsncraft.weapon.evo.EvoMagic)
                && !(stack.getItem() instanceof com.chigusa.jsncraft.weapon.GauntletItem) && evo.node().crit() > 0)
            event.addModifier(ModAttributes.CRIT_CHANCE, new AttributeModifier(JsnCraft.id("evo/crit"), evo.node().crit(),
                    AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
        if (stack.getItem() instanceof JobAxeItem axe) {
            event.addModifier(ModAttributes.SKILL_DAMAGE, new AttributeModifier(JsnCraft.id("job_axe/skill"), axe.spec().skill(),
                    AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
            return;
        }
        if (stack.getItem() instanceof JobBowItem bow) {
            event.addModifier(ModAttributes.SKILL_DAMAGE, new AttributeModifier(JsnCraft.id("job_bow/skill"), bow.spec().skill(),
                    AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
            return;
        }
        if (stack.getItem() instanceof TowerShieldItem shield) {
            var sp = shield.spec();
            event.addModifier(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR, new AttributeModifier(JsnCraft.id("tower_shield/armor"), sp.armor(),
                    AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.HAND);
            event.addModifier(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE, new AttributeModifier(JsnCraft.id("tower_shield/kb"), sp.kb(),
                    AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.HAND);
            event.addModifier(ModAttributes.DAMAGE_REDUCTION, new AttributeModifier(JsnCraft.id("tower_shield/dr"), sp.dr(),
                    AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.HAND);
            return;
        }
        if (stack.getItem() instanceof DaggerItem dagger) {
            event.addModifier(ModAttributes.SKILL_DAMAGE, new AttributeModifier(JsnCraft.id("dagger/skill"), dagger.spec().skill(),
                    AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
            return;
        }
        if (stack.getItem() instanceof CardDeckItem cards) {
            event.addModifier(ModAttributes.SKILL_DAMAGE, new AttributeModifier(JsnCraft.id("cards/skill"), cards.spec().skill(),
                    AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
            event.addModifier(net.minecraft.world.entity.ai.attributes.Attributes.LUCK, new AttributeModifier(JsnCraft.id("cards/luck"), cards.spec().luck(),
                    AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
            return;
        }
        if (stack.getItem() instanceof WhipItem whip) {
            event.addModifier(ModAttributes.SKILL_DAMAGE, new AttributeModifier(JsnCraft.id("whip/skill"), whip.spec().skill(),
                    AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
            return;
        }
        if (stack.getItem() instanceof JobSpearItem spear) {
            event.addModifier(ModAttributes.SKILL_DAMAGE, new AttributeModifier(JsnCraft.id("spear/skill"), spear.spec().skill(),
                    AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
            return;
        }
        if (stack.getItem() instanceof KatanaItem katana) {
            event.addModifier(ModAttributes.SKILL_DAMAGE, new AttributeModifier(JsnCraft.id("katana/skill"), katana.spec().skill(),
                    AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
            return;
        }
        if (stack.getItem() instanceof JobSwordItem sword) {
            event.addModifier(ModAttributes.SKILL_DAMAGE, new AttributeModifier(JsnCraft.id("job_sword/skill"), sword.spec().skill(),
                    AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
            if (sword instanceof com.chigusa.jsncraft.weapon.evo.EvoScytheItem sc) {   // 大鎌：しもべを呼ぶマナ・長い柄（鎖鎌はもっと遠くまで届く）
                event.addModifier(ModAttributes.MAX_MANA, new AttributeModifier(JsnCraft.id("scythe/mana"), com.chigusa.jsncraft.weapon.evo.EvoScytheItem.mana(sc.node()),
                        AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
                event.addModifier(net.minecraft.world.entity.ai.attributes.Attributes.ENTITY_INTERACTION_RANGE, new AttributeModifier(JsnCraft.id("scythe/reach"),
                        com.chigusa.jsncraft.weapon.evo.EvoScytheItem.reach(sc.node()), AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
            }
            return;
        }
        if (!(stack.getItem() instanceof StaffItem staff)) return;
        StaffItem.Tier t = staff.tier();
        int plus = SmithData.plus(stack);
        event.addModifier(ModAttributes.MAGIC_POWER, new AttributeModifier(JsnCraft.id("staff/magic"), t.magic() + 0.02 * plus,
                AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
        event.addModifier(ModAttributes.MAX_MANA, new AttributeModifier(JsnCraft.id("staff/mana"), t.mana(),
                AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
        if (staff instanceof com.chigusa.jsncraft.weapon.evo.EvoMagic em && com.chigusa.jsncraft.weapon.evo.EvoMagic.heal(em.node()) > 0)
            event.addModifier(ModAttributes.HEALING_POWER, new AttributeModifier(JsnCraft.id("staff/heal"), com.chigusa.jsncraft.weapon.evo.EvoMagic.heal(em.node()),
                    AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
    }

    // ================= 宝箱 =================

    /** 宝箱 → (月銀の鍛冶型の確率, 星銀の鍛冶型の確率) */
    private static final Map<ResourceKey<LootTable>, float[]> CHESTS = Map.of(
            BuiltInLootTables.ANCIENT_CITY, new float[]{0.08F, 0.015F},
            BuiltInLootTables.END_CITY_TREASURE, new float[]{0.06F, 0.03F},
            BuiltInLootTables.BASTION_TREASURE, new float[]{0.10F, 0.0F},
            BuiltInLootTables.STRONGHOLD_LIBRARY, new float[]{0.05F, 0.0F},
            BuiltInLootTables.WOODLAND_MANSION, new float[]{0.05F, 0.01F});

    @SubscribeEvent
    public static void onLootLoad(LootTableLoadEvent event) {
        for (var e : CHESTS.entrySet()) {
            if (!e.getKey().location().equals(event.getName())) continue;
            float[] ch = e.getValue();
            add(event.getTable(), "moon_template", ModWeapons.TEMPLATE_MOON.get(), ch[0]);
            add(event.getTable(), "star_template", ModWeapons.TEMPLATE_STAR.get(), ch[1]);
        }
    }

    private static void add(LootTable table, String name, Item item, float chance) {
        if (chance <= 0) return;
        table.addPool(LootPool.lootPool().name(JsnCraft.MODID + ":" + name).setRolls(ConstantValue.exactly(1))
                .add(LootItem.lootTableItem(item)).when(LootItemRandomChanceCondition.randomChance(chance)).build());
    }

    // ================= ボス =================

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        var e = event.getEntity();
        if (!(e.level() instanceof ServerLevel level)) return;
        var r = e.getRandom();
        Item drop = null;
        if (e instanceof Warden || e instanceof WitherBoss) drop = ModWeapons.TEMPLATE_MOON.get();
        else if (e instanceof ElderGuardian && r.nextFloat() < 0.5F) drop = ModWeapons.TEMPLATE_MOON.get();
        if (e instanceof WitherBoss && r.nextFloat() < 0.25F) {
            event.getDrops().add(new ItemEntity(level, e.getX(), e.getY(), e.getZ(), new ItemStack(ModWeapons.TEMPLATE_STAR.get())));
        }
        if (drop != null) event.getDrops().add(new ItemEntity(level, e.getX(), e.getY(), e.getZ(), new ItemStack(drop)));
    }

    /** エンダードラゴンはドロップがないので、近くで戦った人みんなに星銀の鍛冶型 */
    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof EnderDragon dragon) || !(dragon.level() instanceof ServerLevel level)) return;
        for (ServerPlayer p : level.players()) {
            if (p.distanceToSqr(dragon) > 200 * 200) continue;
            ItemStack stack = new ItemStack(ModWeapons.TEMPLATE_STAR.get());
            if (!p.getInventory().add(stack)) p.drop(stack, false);
            p.displayClientMessage(Component.literal("星銀の鍛冶型を手に入れた！").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), false);
        }
    }

    private WeaponEvents() {}
}
