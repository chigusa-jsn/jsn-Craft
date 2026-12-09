package com.chigusa.jsncraft.tower;

import com.chigusa.jsncraft.JsnCraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;

import java.lang.reflect.Method;

/**
 * 試練の塔の敵を強くする。
 * ・1階上がるごとに HP と攻撃力 +10%（1階は素のまま）
 * ・ネザーの塔は +30%、エンドの塔は +60%（階の分と足し算）
 * ・最上階の敵は必ずエリート（jsn-boss が入っているとき）
 */
@EventBusSubscriber(modid = JsnCraft.MODID)
public final class TowerMobBuffs {
    private static final double PER_FLOOR = 0.10, NETHER = 0.30, END = 0.60;
    private static final net.minecraft.resources.ResourceLocation ID = JsnCraft.id("tower_floor");

    @SubscribeEvent
    public static void onSpawn(FinalizeSpawnEvent e) {
        if (e.getSpawnType() != MobSpawnType.TRIAL_SPAWNER) return;
        Mob mob = e.getEntity();
        ServerLevel level = e.getLevel().getLevel();
        BlockPos pos = BlockPos.containing(e.getX(), e.getY(), e.getZ());
        StructureStart start = level.structureManager().getStructureWithPieceAt(pos, TowerProtect.TOWERS);
        if (!start.isValid()) return;
        TowerPiece tower = null;
        for (StructurePiece p : start.getPieces()) if (p instanceof TowerPiece t) { tower = t; break; }
        if (tower == null) return;

        int floors = tower.floors();
        int floor = Math.max(0, Math.min(floors - 1, (pos.getY() - tower.origin().getY()) / tower.floorHeight()));
        double bonus = floor * PER_FLOOR
                + (tower.theme().equals("nether") ? NETHER : tower.theme().equals("end") ? END : 0);
        if (bonus > 0) {
            boost(mob, Attributes.MAX_HEALTH, bonus);
            boost(mob, Attributes.ATTACK_DAMAGE, bonus);
            mob.setHealth(mob.getMaxHealth());
        }
        if (floor == floors - 1) makeElite(mob);
    }

    private static void boost(Mob mob, Holder<Attribute> attr, double amount) {
        AttributeInstance inst = mob.getAttribute(attr);
        if (inst == null) return;
        inst.addOrReplacePermanentModifier(new AttributeModifier(ID, amount, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
    }

    private static Method elite;
    private static boolean looked;

    /** jsn-boss の EliteMobs.makeRandomElite(Mob) を呼ぶ（無ければ何もしない） */
    private static void makeElite(Mob mob) {
        if (!looked) {
            looked = true;
            try {
                elite = Class.forName("com.chigusa.jsnboss.mob.EliteMobs").getMethod("makeRandomElite", Mob.class);
            } catch (ReflectiveOperationException | LinkageError ignored) {
                elite = null;
            }
        }
        if (elite == null) return;
        try {
            elite.invoke(null, mob);
        } catch (ReflectiveOperationException | RuntimeException ex) {
            JsnCraft.LOGGER.warn("tower elite failed: {}", ex.toString());
        }
    }

    private TowerMobBuffs() {}
}
