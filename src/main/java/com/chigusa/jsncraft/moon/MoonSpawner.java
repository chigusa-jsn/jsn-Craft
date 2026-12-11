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
 *   高地：レゴリスワーム／月狼（と、おとなしい月うさぎ）　　静かの海：星海月／影鱏
 *   クレーターの底：隕石虫／（まれに）隕石ゴーレム
 *   洞窟：光蝙蝠／月影　　霜の晶洞：霜の子／霜の蜘蛛　　水晶の晶洞：晶蜥蜴／（まれに）水晶の番人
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
            int near = level.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(48, 32, 48),
                    m -> m.getTags().contains(TAG) && m instanceof net.minecraft.world.entity.monster.Enemy).size();
            if (near >= CAP) continue;
            var city = com.chigusa.jsncraft.moon.city.MoonCityProtect.cityAt(level, p.blockPosition());
            if (city != null) {                                              // 都の中：うさぎ兵と月の亡霊
                if (near < CITY_CAP) for (int tries = 0; tries < 4; tries++) if (citySpawn(level, p, city, r)) break;
                continue;
            }
            for (int tries = 0; tries < 4; tries++) {
                if (trySpawn(level, p, r)) break;
            }
        }
    }

    /** /moon spawn：湧かない原因を調べる（数や確率を無視して20回ためす） */
    public static String diagnose(ServerLevel level, ServerPlayer p) {
        StringBuilder sb = new StringBuilder();
        boolean boss = BuiltInRegistries.ENTITY_TYPE.containsKey(ResourceLocation.fromNamespaceAndPath("jsnboss", "regolith_worm"));
        sb.append("月か: ").append(ModMoon.isMoon(level)).append(" / jsnbossの月の敵: ").append(boss ? "あり" : "なし（jsnbossが古い）")
          .append(" / doMobSpawning: ").append(level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING))
          .append(" / 難易度: ").append(level.getDifficulty().getKey());
        int near = level.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(48, 32, 48),
                m -> m.getTags().contains(TAG) && m instanceof net.minecraft.world.entity.monster.Enemy).size();
        sb.append(" / 近くの月の敵: ").append(near).append("/").append(CAP);
        int ok = 0, noChunk = 0, noGround = 0;
        RandomSource r = level.random;
        for (int i = 0; i < 20; i++) {
            double a = r.nextDouble() * Math.PI * 2, d = 18 + r.nextDouble() * 22;
            int x = (int) Math.floor(p.getX() + Math.cos(a) * d), z = (int) Math.floor(p.getZ() + Math.sin(a) * d);
            if (!level.hasChunkAt(new BlockPos(x, p.getBlockY(), z))) { noChunk++; continue; }
            if (pick(level, x, p.getBlockY() + 12, z, 34, r) == null) { noGround++; continue; }
            if (trySpawn(level, p, r)) ok++;
        }
        sb.append(" / 20回ためして 湧いた: ").append(ok).append("・読み込まれていない: ").append(noChunk).append("・足場なし: ").append(noGround);
        return sb.toString();
    }

    /** 都の中にいるプレイヤーのまわりにいてよい都の敵の数 */
    private static final int CITY_CAP = 5;

    private static boolean citySpawn(ServerLevel level, ServerPlayer p, com.chigusa.jsncraft.moon.city.MoonCityPiece city, RandomSource r) {
        double a = r.nextDouble() * Math.PI * 2, d = 8 + r.nextDouble() * 12;
        int x = (int) Math.floor(p.getX() + Math.cos(a) * d), z = (int) Math.floor(p.getZ() + Math.sin(a) * d);
        BlockPos pos = stand(level, x, city.origin().getY() + 3, z, 6);
        if (pos == null || !city.isCityBlock(pos) || pos.closerThan(p.blockPosition(), 6)) return false;
        boolean ghost = r.nextInt(10) < 3;
        if (ghost) return spawn(level, "moon_ghost", pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5, r);
        boolean any = false;
        for (int i = 0, n = 1 + r.nextInt(2); i < n; i++) {
            BlockPos at = i == 0 ? pos : stand(level, pos.getX() + r.nextInt(3) - 1, pos.getY() + 2, pos.getZ() + r.nextInt(3) - 1, 4);
            if (at != null && spawn(level, "rabbit_soldier", at.getX() + 0.5, at.getY(), at.getZ() + 0.5, r)) any = true;
        }
        return any;
    }

    private static boolean trySpawn(ServerLevel level, ServerPlayer p, RandomSource r) {
        // 晶洞の中・近くにいるときは、晶洞の中（近め 5〜14ブロック）に湧かせる。晶洞は小さいので、遠くの列ではまず当たらない
        boolean inGeode = !level.canSeeSky(p.blockPosition()) && geode(level, p.blockPosition(), 14) != 0;
        double a = r.nextDouble() * Math.PI * 2, d = inGeode ? 5 + r.nextDouble() * 9 : 18 + r.nextDouble() * 22;
        int x = (int) Math.floor(p.getX() + Math.cos(a) * d), z = (int) Math.floor(p.getZ() + Math.sin(a) * d);
        if (!level.hasChunkAt(new BlockPos(x, p.getBlockY(), z))) return false;
        BlockPos pos = inGeode ? pick(level, x, p.getBlockY() + 6, z, 14, r) : pick(level, x, p.getBlockY() + 12, z, 34, r);
        if (pos == null) return false;
        if (com.chigusa.jsncraft.moon.city.MoonCityProtect.inCity(level, pos)) return false;   // 都の中は都の敵だけ（あとで）

        String id;
        int count = 1;
        boolean flying = false;
        if (!level.canSeeSky(pos)) {                                     // 地下
            int geode = geode(level, pos, 5);
            if (geode == 1) {
                boolean strong = r.nextInt(4) == 0;
                id = strong ? "frost_spider" : "frost_child";
                count = strong ? 1 : 1 + r.nextInt(2);
            } else if (geode == 2) {
                boolean golem = r.nextInt(12) == 0 && none(level, p, "crystal_guardian");
                id = golem ? "crystal_guardian" : "crystal_lizard";
                count = golem ? 1 : 1 + r.nextInt(2);
            } else {
                boolean strong = r.nextInt(10) < 3;
                id = strong ? "moon_shade" : "glow_bat";
                count = strong ? 1 : 1 + r.nextInt(3);
                flying = !strong;
            }
        } else if (crater(level, pos)) {
            boolean golem = r.nextInt(14) == 0 && none(level, p, "meteor_golem");
            id = golem ? "meteor_golem" : "meteor_beetle";
            if (!golem) count = 1 + r.nextInt(2);
        } else if (level.getBiome(pos).is(MARE)) {
            boolean strong = r.nextInt(4) == 0;
            id = strong ? "shadow_ray" : "star_jelly";
            count = strong ? 1 : 1 + r.nextInt(3);
            flying = true;
        } else {
            if (r.nextInt(5) == 0) {                                     // おとなしい月うさぎ（敵の数には数えない）
                int rabbits = level.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(48, 32, 48),
                        m -> m.getTags().contains(TAG) && !(m instanceof net.minecraft.world.entity.monster.Enemy)).size();
                if (rabbits < 4) {
                    boolean any = false;
                    for (int i = 0, n = 1 + r.nextInt(2); i < n; i++) {
                        BlockPos at = i == 0 ? pos : stand(level, pos.getX() + r.nextInt(5) - 2, pos.getY() + 3, pos.getZ() + r.nextInt(5) - 2, 6);
                        if (at != null && spawn(level, "moon_rabbit", at.getX() + 0.5, at.getY(), at.getZ() + 0.5, r)) any = true;
                    }
                    return any;
                }
            }
            boolean strong = r.nextInt(4) == 0;
            id = strong ? "moon_wolf" : "regolith_worm";
            count = 1 + r.nextInt(2);
        }
        boolean any = false;
        for (int i = 0; i < count; i++) {
            BlockPos at = i == 0 ? pos : stand(level, pos.getX() + r.nextInt(5) - 2, pos.getY() + 3, pos.getZ() + r.nextInt(5) - 2, 6);
            if (at != null && spawn(level, id, at.getX() + 0.5, at.getY() + (flying ? 1.5 : 0), at.getZ() + 0.5, r)) any = true;
        }
        return any;
    }

    /** 近く（80ブロック）にその中ボスがいないか */
    private static boolean none(ServerLevel level, ServerPlayer p, String id) {
        return level.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(80),
                m -> BuiltInRegistries.ENTITY_TYPE.getKey(m.getType()).getPath().equals(id)).isEmpty();
    }

    /** (x, z) の縦の列で立てる場所を全部さがして、1つ選ぶ（地上も洞窟も） */
    private static BlockPos pick(ServerLevel level, int x, int fromY, int z, int range, RandomSource r) {
        java.util.List<BlockPos> found = new java.util.ArrayList<>();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos(x, fromY, z);
        for (int i = 0; i < range && m.getY() > level.getMinBuildHeight(); i++, m.move(0, -1, 0)) {
            if (standable(level, m)) found.add(m.immutable());
        }
        return found.isEmpty() ? null : found.get(r.nextInt(found.size()));
    }

    /** 晶洞の中か：1＝霜の晶洞（月の氷・霜の芽）、2＝水晶の晶洞、0＝ふつうの洞窟 */
    static int geode(ServerLevel level, BlockPos pos, int rad) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dx = -rad; dx <= rad; dx++) for (int dy = -rad; dy <= rad; dy++) for (int dz = -rad; dz <= rad; dz++) {
            var s = level.getBlockState(m.set(pos.getX() + dx, pos.getY() + dy, pos.getZ() + dz));
            if (s.is(ModMoon.MOON_ICE.get()) || s.is(ModMoon.LAKE_ICE.get()) || s.is(ModMoon.FROST_S.get()) || s.is(ModMoon.FROST_M.get())
                    || s.is(ModMoon.FROST_L.get()) || s.is(ModMoon.FROST_C.get())) return 1;
            if (s.is(ModMoon.CRYSTAL_BLOCK.get()) || s.is(ModMoon.BUDDING_CRYSTAL.get()) || s.is(ModMoon.CRYSTAL_L.get())
                    || s.is(ModMoon.CRYSTAL_C.get())) return 2;
        }
        return 0;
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
        for (int i = 0; i < range && m.getY() > level.getMinBuildHeight(); i++, m.move(0, -1, 0)) {
            if (standable(level, m)) return m.immutable();
        }
        return null;
    }

    private static boolean standable(ServerLevel level, BlockPos m) {
        return level.getBlockState(m).getCollisionShape(level, m).isEmpty()
                && level.getBlockState(m.above()).getCollisionShape(level, m.above()).isEmpty()
                && level.getFluidState(m).isEmpty()
                && level.getBlockState(m.below()).isFaceSturdy(level, m.below(), Direction.UP);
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
