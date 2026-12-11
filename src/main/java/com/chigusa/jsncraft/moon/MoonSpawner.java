package com.chigusa.jsncraft.moon;

import com.chigusa.jsncraft.JsnCraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * 月の敵を湧かせる（明るさは関係なし）。プレイヤーのまわり 18〜40 ブロックに、場所に合った敵を出す。
 *   高地：レゴリスワーム／月狼　　静かの海：星海月／影鱏　　クレーターの底：隕石虫／（まれに）隕石ゴーレム
 * 敵は jsnboss の「ダンジョンモブ」。jsnboss が入っていなければ何も湧かない。
 * 湧いた敵には jsn_natural の印をつける（プレイヤーが離れると消える）。
 */
@EventBusSubscriber(modid = JsnCraft.MODID)
public final class MoonSpawner {
    public static final String TAG = "jsn_natural";
    /** プレイヤー1人のまわり（48ブロック）にいてよい数 */
    private static final int CAP = 6;
    private static final ResourceKey<Biome> MARE = ResourceKey.create(Registries.BIOME, JsnCraft.id("moon_mare"));

    @SubscribeEvent
    public static void onTick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel level) || !ModMoon.isMoon(level)) return;
        if (level.getGameTime() % 40 != 17) return;
        if (!level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING)) return;
        if (level.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL) return;
        RandomSource r = level.random;
        for (ServerPlayer p : level.players()) {
            if (p.isSpectator() || r.nextInt(3) != 0) continue;
            int near = level.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(48, 32, 48), m -> m.getTags().contains(TAG)).size();
            if (near >= CAP) continue;
            for (int tries = 0; tries < 4; tries++) {
                if (trySpawn(level, p, r)) break;
            }
        }
    }

    private static boolean trySpawn(ServerLevel level, ServerPlayer p, RandomSource r) {
        double a = r.nextDouble() * Math.PI * 2, d = 18 + r.nextDouble() * 22;
        int x = (int) Math.floor(p.getX() + Math.cos(a) * d), z = (int) Math.floor(p.getZ() + Math.sin(a) * d);
        if (!level.hasChunkAt(new BlockPos(x, p.getBlockY(), z))) return false;
        BlockPos pos = stand(level, x, p.getBlockY() + 12, z, 32);
        if (pos == null || !level.canSeeSky(pos)) return false;            // 洞窟の敵は次の段階で

        String id;
        int count = 1;
        boolean flying = false;
        if (crater(level, pos)) {
            boolean golem = r.nextInt(14) == 0 && level.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(80),
                    m -> BuiltInRegistries.ENTITY_TYPE.getKey(m.getType()).getPath().equals("meteor_golem")).isEmpty();
            id = golem ? "meteor_golem" : "meteor_beetle";
            if (!golem) count = 1 + r.nextInt(2);
        } else if (level.getBiome(pos).is(MARE)) {
            boolean strong = r.nextInt(4) == 0;
            id = strong ? "shadow_ray" : "star_jelly";
            count = strong ? 1 : 1 + r.nextInt(3);
            flying = true;
        } else {
            boolean strong = r.nextInt(4) == 0;
            id = strong ? "moon_wolf" : "regolith_worm";
            count = strong ? 1 + r.nextInt(2) : 1 + r.nextInt(2);
        }
        boolean any = false;
        for (int i = 0; i < count; i++) {
            BlockPos at = i == 0 ? pos : stand(level, pos.getX() + r.nextInt(5) - 2, pos.getY() + 3, pos.getZ() + r.nextInt(5) - 2, 6);
            if (at != null && spawn(level, id, at.getX() + 0.5, at.getY() + (flying ? 2.5 : 0), at.getZ() + 0.5, r)) any = true;
        }
        return any;
    }

    /** jsnboss:&lt;id&gt; のモブを出す（月の印つき）。出せたら true */
    public static boolean spawn(ServerLevel level, String id, double x, double y, double z, RandomSource r) {
        var type = BuiltInRegistries.ENTITY_TYPE.getOptional(ResourceLocation.fromNamespaceAndPath("jsnboss", id));
        if (type.isEmpty()) return false;
        Entity e = type.get().create(level);
        if (e == null) return false;
        e.moveTo(x, y, z, r.nextFloat() * 360, 0);
        if (!level.noCollision(e)) return false;
        e.addTag(TAG);
        return level.addFreshEntity(e);
    }

    /** (x, z) で、上から下へ探して立てる場所（足元が固く、2マス空いている） */
    static BlockPos stand(ServerLevel level, int x, int fromY, int z, int range) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos(x, fromY, z);
        for (int i = 0; i < range; i++, m.move(0, -1, 0)) {
            if (m.getY() <= level.getMinBuildHeight()) return null;
            if (level.getBlockState(m).getCollisionShape(level, m).isEmpty()
                    && level.getBlockState(m.above()).getCollisionShape(level, m.above()).isEmpty()
                    && level.getFluidState(m).isEmpty()
                    && level.getBlockState(m.below()).isFaceSturdy(level, m.below(), Direction.UP)) return m.immutable();
        }
        return null;
    }

    /** クレーターの底か（まわり6ブロックの地面が、3方向以上で2ブロック以上高い） */
    static boolean crater(ServerLevel level, BlockPos pos) {
        int higher = 0;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            int h = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX() + d.getStepX() * 6, pos.getZ() + d.getStepZ() * 6);
            if (h >= pos.getY() + 2) higher++;
        }
        return higher >= 3;
    }

    private MoonSpawner() {}
}
