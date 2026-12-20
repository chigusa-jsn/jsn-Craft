package com.chigusa.jsncraft.endworld;

import com.chigusa.jsncraft.JsnCraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * エンドの外側の島に新しい敵を湧かせる（jsnboss の虚ろ武者・浮き灯籠・紫晶喰い）。
 * 中央の島（ドラゴンの島）には湧かない。プレイヤーのまわり 16〜36 ブロック、1人あたり4体まで。
 * 虚晶の結晶の近くでは紫晶喰いが出やすい。湧いた敵はプレイヤーが離れると消える。
 */
@EventBusSubscriber(modid = JsnCraft.MODID)
public final class EndSpawner {
    private static final int CAP = 4;

    @SubscribeEvent
    public static void onTick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel level) || level.dimension() != Level.END) return;
        if (level.getGameTime() % 60 != 23) return;
        if (!level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING)) return;
        if (level.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL) return;
        RandomSource r = level.random;
        for (ServerPlayer p : level.players()) {
            if (p.isSpectator()) continue;
            if (p.getX() * p.getX() + p.getZ() * p.getZ() < 900 * 900) continue;   // 中央の島のまわりは出さない
            boolean inside = inBuilding(level, p.blockPosition());   // 砦・塔の中は多め
            if (r.nextInt(inside ? 1 : 3) != 0) continue;
            int near = level.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(48, 32, 48), m -> m.getTags().contains("jsn_natural")).size();
            if (near >= (inside ? CAP + 3 : CAP)) continue;
            for (int i = 0; i < 4; i++) if (trySpawn(level, p, r, inside)) break;
        }
    }

    private static boolean inBuilding(ServerLevel level, BlockPos pos) {
        return level.structureManager().getStructureWithPieceAt(pos,
                h -> h.value() instanceof EndStructure es && (es.kind().equals("fort") || es.kind().equals("pagoda"))).isValid();
    }

    private static boolean trySpawn(ServerLevel level, ServerPlayer p, RandomSource r, boolean inside) {
        double a = r.nextDouble() * Math.PI * 2, d = inside ? 7 + r.nextDouble() * 9 : 16 + r.nextDouble() * 20;
        int x = (int) Math.floor(p.getX() + Math.cos(a) * d), z = (int) Math.floor(p.getZ() + Math.sin(a) * d);
        if (!level.hasChunkAt(new BlockPos(x, p.getBlockY(), z))) return false;
        BlockPos pos = inside ? stand(level, x, p.getBlockY() + 3, z, 7) : stand(level, x, p.getBlockY() + 10, z, 30);
        if (pos == null) return false;
        String id;
        int roll = r.nextInt(10);
        if (nearCrystal(level, pos) && roll < 6) id = "shishou_kui";
        else id = roll < 5 ? "utsuro_musha" : roll < 8 ? "uki_tourou" : "shishou_kui";
        double y = pos.getY() + (id.equals("uki_tourou") ? 2.5 : 0);
        return spawn(level, id, pos.getX() + 0.5, y, pos.getZ() + 0.5, r);
    }

    private static boolean nearCrystal(ServerLevel level, BlockPos pos) {
        for (BlockPos q : BlockPos.betweenClosed(pos.offset(-4, -2, -4), pos.offset(4, 2, 4)))
            if (level.getBlockState(q).is(ModEnd.UTSURO_CLUSTER.get())) return true;
        return false;
    }

    static boolean spawn(ServerLevel level, String id, double x, double y, double z, RandomSource r) {
        var type = BuiltInRegistries.ENTITY_TYPE.getOptional(ResourceLocation.fromNamespaceAndPath("jsnboss", id));
        if (type.isEmpty()) return false;
        Entity e = type.get().create(level);
        if (e == null) return false;
        e.moveTo(x, y, z, r.nextFloat() * 360, 0);
        if (!level.noCollision(e)) return false;
        e.addTag("jsn_natural");
        return level.addFreshEntity(e);
    }

    private static BlockPos stand(ServerLevel level, int x, int fromY, int z, int range) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos(x, fromY, z);
        for (int i = 0; i < range && m.getY() > level.getMinBuildHeight(); i++, m.move(0, -1, 0)) {
            if (level.getBlockState(m).getCollisionShape(level, m).isEmpty()
                    && level.getBlockState(m.above()).getCollisionShape(level, m.above()).isEmpty()
                    && level.getFluidState(m).isEmpty()
                    && level.getBlockState(m.below()).isFaceSturdy(level, m.below(), Direction.UP)) return m.immutable();
        }
        return null;
    }

    private EndSpawner() {}
}
