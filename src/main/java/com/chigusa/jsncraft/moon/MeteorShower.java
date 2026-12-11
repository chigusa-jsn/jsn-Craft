package com.chigusa.jsncraft.moon;

import com.chigusa.jsncraft.JsnCraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 月の流星群。30〜60分（ゲーム内時間でなく実時間）に1回、3分ほど星が降る。
 *  - 落ちた所に小さなクレーターとメテオライト。壊すのは自然のブロック（月の砂・岩・鉱石・草など）だけ。
 *    レンガや磨いた石、チェストなどのブロックエンティティは壊さない（月の都や、プレイヤーの建物を守る）
 *  - 大きな流れ星（1割ちょっと）は、星のクリスタルを落とすことがあり、彗星の騎士が乗ってくることも
 *  - 小さな流れ星からは星くずが出てくる
 */
@EventBusSubscriber(modid = JsnCraft.MODID)
public final class MeteorShower {
    private static final int MIN_GAP = 36_000, MAX_GAP = 72_000, LENGTH = 3_600;
    private static final Map<ResourceKey<Level>, State> STATES = new HashMap<>();

    private static final class State {
        long next = -1, end = -1;
        final List<Meteor> meteors = new ArrayList<>();
    }

    private static final class Meteor {
        Vec3 pos;
        final Vec3 vel;
        final BlockPos target;
        final boolean big;
        int age;

        Meteor(Vec3 pos, Vec3 vel, BlockPos target, boolean big) { this.pos = pos; this.vel = vel; this.target = target; this.big = big; }
    }

    public static boolean active(ServerLevel level) {
        State s = STATES.get(level.dimension());
        return s != null && level.getGameTime() < s.end;
    }

    /** すぐに流星群を始める（/moon shower） */
    public static void start(ServerLevel level) {
        State s = STATES.computeIfAbsent(level.dimension(), k -> new State());
        begin(level, s);
    }

    @SubscribeEvent
    public static void onTick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel level) || !ModMoon.isMoon(level)) return;
        State s = STATES.computeIfAbsent(level.dimension(), k -> new State());
        long now = level.getGameTime();
        RandomSource r = level.random;
        if (s.next < 0) s.next = now + MIN_GAP + r.nextInt(MAX_GAP - MIN_GAP);
        if (now >= s.next && now >= s.end) begin(level, s);
        if (now == s.end) {
            for (ServerPlayer p : level.players()) p.displayClientMessage(Component.literal("§7流星群が去っていった…"), true);
        }

        if (now < s.end && !level.players().isEmpty()) {
            for (ServerPlayer p : level.players()) {
                if (p.isSpectator()) continue;
                if (now % 4 == 0) skyStreak(level, p, r);                          // 空を流れる星（見た目だけ）
                if (now % 20 == 0 && r.nextInt(100) < 35) launch(level, s, p, r);  // 落ちてくる星
            }
        }

        for (Iterator<Meteor> it = s.meteors.iterator(); it.hasNext(); ) {
            Meteor m = it.next();
            m.pos = m.pos.add(m.vel);
            m.age++;
            trail(level, m);
            BlockPos bp = BlockPos.containing(m.pos);
            boolean hit = m.pos.y <= m.target.getY() + 0.5
                    || (level.hasChunkAt(bp) && !level.getBlockState(bp).getCollisionShape(level, bp).isEmpty());
            if (hit || m.age > 200) {
                it.remove();
                if (hit) impact(level, bp, m.big, r);
            }
        }
    }

    private static void begin(ServerLevel level, State s) {
        long now = level.getGameTime();
        s.end = now + LENGTH;
        s.next = s.end + MIN_GAP + level.random.nextInt(MAX_GAP - MIN_GAP);
        for (ServerPlayer p : level.players()) {
            p.connection.send(new ClientboundSetTitlesAnimationPacket(10, 60, 20));
            p.connection.send(new ClientboundSetTitleTextPacket(Component.literal("§e☄ 流星群")));
            p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal("§f星が降ってくる！ 落ちた所には星のかけらが…")));
            level.playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.AMBIENT, 2.0F, 0.6F);
        }
    }

    private static void launch(ServerLevel level, State s, ServerPlayer p, RandomSource r) {
        double a = r.nextDouble() * Math.PI * 2, d = 6 + r.nextDouble() * 40;
        int x = (int) Math.floor(p.getX() + Math.cos(a) * d), z = (int) Math.floor(p.getZ() + Math.sin(a) * d);
        BlockPos probe = new BlockPos(x, p.getBlockY(), z);
        if (!level.hasChunkAt(probe)) return;
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        BlockPos target = new BlockPos(x, y, z);
        boolean big = r.nextInt(100) < 12;
        double ang = r.nextDouble() * Math.PI * 2;
        Vec3 from = new Vec3(x + 0.5 + Math.cos(ang) * 35, y + 70, z + 0.5 + Math.sin(ang) * 35);
        int ticks = 40;
        Vec3 vel = new Vec3(x + 0.5, y, z + 0.5).subtract(from).scale(1.0 / ticks);
        s.meteors.add(new Meteor(from, vel, target, big));
        if (big) level.playSound(null, target, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST_FAR, SoundSource.AMBIENT, 4.0F, 0.5F);
    }

    // ------------------------------------------------------------ 見た目
    private static void send(ServerLevel level, ParticleOptions type, Vec3 at, int n, double spread, double speed) {
        for (ServerPlayer p : level.players()) {
            if (p.distanceToSqr(at) < 200 * 200) level.sendParticles(p, type, true, at.x, at.y, at.z, n, spread, spread, spread, speed);
        }
    }

    private static void trail(ServerLevel level, Meteor m) {
        send(level, ParticleTypes.END_ROD, m.pos, m.big ? 6 : 3, m.big ? 0.4 : 0.15, 0.01);
        send(level, ParticleTypes.FLAME, m.pos, m.big ? 6 : 2, m.big ? 0.5 : 0.2, 0.02);
        if (m.big) send(level, ParticleTypes.LARGE_SMOKE, m.pos, 2, 0.4, 0.01);
    }

    private static void skyStreak(ServerLevel level, ServerPlayer p, RandomSource r) {
        if (r.nextInt(3) != 0) return;
        double a = r.nextDouble() * Math.PI * 2, d = 40 + r.nextDouble() * 60;
        Vec3 start = new Vec3(p.getX() + Math.cos(a) * d, p.getY() + 70 + r.nextDouble() * 40, p.getZ() + Math.sin(a) * d);
        Vec3 dir = new Vec3(r.nextDouble() - 0.5, -0.5, r.nextDouble() - 0.5).normalize();
        for (int i = 0; i < 14; i++) {
            Vec3 at = start.add(dir.scale(i * 1.2));
            level.sendParticles(p, ParticleTypes.END_ROD, true, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        }
    }

    // ------------------------------------------------------------ 落ちた所
    private static void impact(ServerLevel level, BlockPos at, boolean big, RandomSource r) {
        if (!level.hasChunkAt(at)) return;
        if (com.chigusa.jsncraft.moon.city.MoonCityProtect.inCity(level, at)) return;   // 都には落ちない（光って消える）
        Vec3 c = Vec3.atCenterOf(at);
        level.explode(null, c.x, c.y, c.z, big ? 3.5F : 2.0F, Level.ExplosionInteraction.NONE);   // ブロックは壊さない爆発
        send(level, ParticleTypes.FLASH, c, 1, 0, 0);
        send(level, ParticleTypes.LAVA, c, big ? 20 : 8, 1.0, 0);

        // 自然のブロックだけを、おわん形にくり抜く
        double rad = big ? 4.0 : 2.4;
        int ri = (int) Math.ceil(rad);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int dx = -ri; dx <= ri; dx++) for (int dz = -ri; dz <= ri; dz++) for (int dy = -ri; dy <= ri; dy++) {
            double dist = Math.sqrt(dx * dx + dz * dz + dy * dy * 2.2);
            if (dist > rad) continue;
            p.set(at.getX() + dx, at.getY() + dy, at.getZ() + dz);
            if (natural(level, p)) level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
        }
        // 底にメテオライト
        BlockPos bottom = floor(level, at);
        if (bottom != null) {
            BlockState met = ModMoon.METEORITE.get().defaultBlockState();
            level.setBlock(bottom, met, 3);
            if (big) for (int i = 0; i < 3; i++) {
                BlockPos q = bottom.offset(r.nextInt(3) - 1, 0, r.nextInt(3) - 1);
                if (natural(level, q) || level.getBlockState(q).isAir()) level.setBlock(q, met, 3);
            }
        }
        BlockPos drop = bottom == null ? at : bottom.above();
        if (big && r.nextInt(2) == 0) dropItem(level, drop, new ItemStack(ModMoon.STAR_CRYSTAL.get()));
        dropItem(level, drop, new ItemStack(ModMoon.STAR_FRAGMENT.get(), 1 + r.nextInt(big ? 4 : 2)));

        // 星くず・彗星の騎士
        if (big) {
            if (r.nextInt(100) < 40) MoonSpawner.spawn(level, "comet_knight", drop.getX() + 0.5, drop.getY(), drop.getZ() + 0.5, r);
        } else if (r.nextInt(100) < 30) {
            int n = 1 + r.nextInt(2);
            for (int i = 0; i < n; i++) MoonSpawner.spawn(level, "stardust", drop.getX() + 0.5, drop.getY() + 2, drop.getZ() + 0.5, r);
        }
    }

    private static void dropItem(ServerLevel level, BlockPos at, ItemStack stack) {
        ItemEntity it = new ItemEntity(level, at.getX() + 0.5, at.getY() + 0.3, at.getZ() + 0.5, stack);
        it.setDeltaMovement(0, 0.25, 0);
        level.addFreshEntity(it);
    }

    /** くぼみの底（下へ向かって最初の固いブロック。その1つ上ではなく、そのブロック自身を返す） */
    private static BlockPos floor(ServerLevel level, BlockPos at) {
        BlockPos.MutableBlockPos m = at.mutable().move(0, 2, 0);
        for (int i = 0; i < 10; i++, m.move(0, -1, 0)) {
            if (!level.getBlockState(m).isAir()) return natural(level, m) ? m.immutable() : null;
        }
        return null;
    }

    /** 流れ星が壊していい「自然のブロック」か */
    static boolean natural(ServerLevel level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        if (s.isAir() || s.hasBlockEntity()) return false;
        if (com.chigusa.jsncraft.moon.city.MoonCityProtect.inCity(level, pos)) return false;   // 月の都は壊さない
        if (s.getDestroySpeed(level, pos) < 0) return false;                 // 岩盤など
        if (NATURAL.isEmpty()) {
            for (var b : List.of(ModMoon.REGOLITH, ModMoon.DARK_REGOLITH, ModMoon.ROCK, ModMoon.BASALT, ModMoon.METEORITE,
                    ModMoon.CRESCENT_ROCK, ModMoon.GEPPAKU_ORE, ModMoon.FULL_MOON_VEIN, ModMoon.SILENCE_ORE, ModMoon.MOONLIGHT_STONE,
                    ModMoon.WILD_GRASS, ModMoon.MOON_MUSHROOM, ModMoon.STAR_MUSHROOM, ModMoon.BAMBOO_SHOOT)) NATURAL.add(b.get());
        }
        return NATURAL.contains(s.getBlock());
    }

    private static final Set<net.minecraft.world.level.block.Block> NATURAL = new java.util.HashSet<>();

    private MeteorShower() {}
}
