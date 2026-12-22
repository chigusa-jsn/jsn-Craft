package com.chigusa.jsncraft.necro;

import com.chigusa.jsncraft.JsnCraft;
import com.chigusa.jsncraft.beast.PetCommon;
import com.chigusa.jsncraft.secret.Secrets;
import com.chigusa.jsncraft.skill.SkillDefinition;
import com.chigusa.jsncraft.skill.SkillService;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.LootTableLoadEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * ネクロマンサーのしくみ：しもべのダメージ（弓・墓標・不死王）、不死の契約（一度だけ起き上がる）、魂、
 * 死霊の書の出どころ（古代都市・ダンジョンの宝箱 5%、ウィザーと大きなアンデッド 5%、ふつうのアンデッド 0.05%）、
 * 解放前の人が持つ大鎌は弱い、墓標の光。
 */
@EventBusSubscriber(modid = JsnCraft.MODID)
public final class NecroEvents {

    // ================= ダメージ =================

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onIncoming(LivingIncomingDamageEvent e) {
        LivingEntity victim = e.getEntity();
        if (victim.level().isClientSide) return;
        Entity src = e.getSource().getEntity();

        // しもべは、だれかに飼われた動物（オオカミなど）からは攻撃されない
        if (NecroMinions.isMinion(victim) && src instanceof OwnableEntity o && o.getOwnerUUID() != null) {
            e.setCanceled(true);
            return;
        }

        // しもべが与えるダメージ
        if (src instanceof Mob m && NecroMinions.isMinion(m)) {
            if (e.getSource().getDirectEntity() instanceof AbstractArrow) e.setAmount((float) m.getAttributeValue(Attributes.ATTACK_DAMAGE));
            ServerPlayer owner = PetCommon.owner(m);
            if (owner == null) return;
            double mult = 1;
            if (nearMark(owner, m, 8)) mult += 0.2;   // 墓標のまわりでは +20%
            if (NecroSkills.lich(owner)) mult += 0.5;
            e.setAmount((float) (e.getAmount() * mult));
            return;
        }

        // 解放していない人が持つ大鎌は、ふつうの剣より弱い
        if (src instanceof ServerPlayer p && e.getSource().getDirectEntity() == p
                && p.getMainHandItem().getItem() instanceof com.chigusa.jsncraft.weapon.evo.EvoScytheItem
                && !Secrets.unlocked(p, Secrets.NECROMANCER)) {
            e.setAmount(e.getAmount() * 0.6F);
        }
    }

    /** しもべが主人の墓標の近くにいるか */
    private static boolean nearMark(ServerPlayer owner, Mob m, double r) {
        for (NecroSkills.Mark k : NecroSkills.marks(owner)) {
            if (k.dim() != m.level().dimension()) continue;
            if (Vec3.atCenterOf(k.pos()).distanceToSqr(m.position()) <= r * r) return true;
        }
        return false;
    }

    // ================= 死んだとき =================

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onDeath(LivingDeathEvent e) {
        LivingEntity v = e.getEntity();
        if (!(v.level() instanceof ServerLevel level)) return;
        // 不死の契約：しもべは一度だけ起き上がる
        if (NecroMinions.isMinion(v) && !v.getPersistentData().getBoolean(NecroMinions.REVIVED)) {
            ServerPlayer owner = PetCommon.owner(v);
            SkillDefinition pact = owner == null ? null : SkillService.passive(owner, "necro_undying_pact");
            if (pact != null) {
                e.setCanceled(true);
                v.getPersistentData().putBoolean(NecroMinions.REVIVED, true);
                v.setHealth(Math.max(1, v.getMaxHealth() * (float) pact.power()));
                level.sendParticles(ParticleTypes.SCULK_SOUL, v.getX(), v.getY() + 0.8, v.getZ(), 16, 0.3, 0.5, 0.3, 0.03);
                level.playSound(null, v.blockPosition(), SoundEvents.SKELETON_AMBIENT, SoundSource.NEUTRAL, 1.0F, 0.5F);
                return;
            }
        }
        if (NecroMinions.isMinion(v) || v instanceof Player || PetCommon.isPet(v)) return;
        // 魂：ネクロマンサー（またはしもべ）が倒した
        Entity src = e.getSource().getEntity();
        ServerPlayer necro = src instanceof ServerPlayer sp ? sp : src != null && NecroMinions.isMinion(src) ? PetCommon.owner(src) : null;
        if (necro != null && NecroMinions.level(necro) > 0) NecroMinions.addSouls(necro, 1);
    }

    // ================= 死霊の書の出どころ =================

    @SubscribeEvent
    public static void onLootLoad(LootTableLoadEvent event) {
        if (!event.getName().equals(BuiltInLootTables.ANCIENT_CITY.location())
                && !event.getName().equals(BuiltInLootTables.SIMPLE_DUNGEON.location())) return;
        event.getTable().addPool(LootPool.lootPool().name(JsnCraft.MODID + ":necro_tome").setRolls(ConstantValue.exactly(1))
                .add(LootItem.lootTableItem(ModNecro.TOME.get())).when(LootItemRandomChanceCondition.randomChance(0.05F)).build());
    }

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        LivingEntity v = event.getEntity();
        if (!(v.level() instanceof ServerLevel level) || NecroMinions.isMinion(v)) return;
        Entity src = event.getSource().getEntity();
        if (!(src instanceof Player) && !(src != null && PetCommon.isPet(src))) return;   // プレイヤー（か相棒・しもべ）が倒したときだけ
        if (!v.getType().is(EntityTypeTags.UNDEAD)) return;
        boolean big = v instanceof WitherBoss || v.getMaxHealth() >= 150;   // ウィザー・ダンジョンのアンデッドのボスなど
        float chance = big ? 0.05F : 0.0005F;
        if (v.getRandom().nextFloat() >= chance) return;
        event.getDrops().add(new ItemEntity(level, v.getX(), v.getY(), v.getZ(), new ItemStack(ModNecro.TOME.get())));
        level.playSound(null, v.blockPosition(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.HOSTILE, 1.5F, 0.5F);
    }

    // ================= 毎秒：墓標の光・不死王の気配 =================

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || p.tickCount % 20 != 0) return;
        if (NecroMinions.level(p) <= 0) return;
        ServerLevel level = p.serverLevel();
        for (NecroSkills.Mark k : NecroSkills.marks(p)) {
            if (k.dim() != level.dimension() || !k.pos().closerThan(p.blockPosition(), 48)) continue;
            Vec3 c = Vec3.atBottomCenterOf(k.pos());
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, c.x, c.y + 0.2, c.z, 4, 0.15, 0.05, 0.15, 0.01);
            level.sendParticles(ParticleTypes.SOUL, c.x, c.y + 1.0, c.z, 1, 0.1, 0.4, 0.1, 0.01);
        }
        if (NecroSkills.lich(p)) {
            level.sendParticles(ParticleTypes.SCULK_SOUL, p.getX(), p.getY() + 1.6, p.getZ(), 4, 0.4, 0.4, 0.4, 0.01);
            level.sendParticles(NecroMinions.VIOLET, p.getX(), p.getY() + 0.2, p.getZ(), 8, 0.6, 0.05, 0.6, 0);
        }
    }

    // ================= /jsnnecro accept（墓蘇生の呼びかけに答える） =================

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("jsnnecro").then(Commands.literal("accept").executes(ctx -> {
            ServerPlayer p = ctx.getSource().getPlayerOrException();
            NecroSkills.accept(p);
            return 1;
        })));
    }

    private NecroEvents() {}
}
