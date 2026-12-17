package com.chigusa.jsncraft.moon;

import com.chigusa.jsncraft.JsnCraft;
import com.chigusa.jsncraft.cooking.ModCooking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/**
 * 月の結界灯：まわり半径6マスを安全地帯にする（どのディメンションでも）。
 * ・敵がわかない ・入ってきた敵は外へ押し出す ・中にいる人は敵からダメージを受けない
 * レゴリスワームのように足元へワープしてくる敵もいるので、壁ではなく「結界」で守る。
 * ボスのような強い敵（最大HP 500 より上）や、ボスの体の一部には効かない。
 */
@EventBusSubscriber(modid = JsnCraft.MODID)
public final class MoonWard {
    public static final int RADIUS = 6;
    private static final float BOSS_HP = 500F;

    public static final DeferredBlock<WardBlock> BLOCK = ModMoon.BLOCKS.register("moon_ward", () -> new WardBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).strength(2F, 6F).sound(SoundType.STONE)
                    .requiresCorrectToolForDrops().noOcclusion().lightLevel(s -> 15)));
    public static final DeferredItem<net.minecraft.world.item.BlockItem> ITEM = registerItem();
    public static final Supplier<BlockEntityType<WardBE>> BE = ModCooking.BLOCK_ENTITIES.register("moon_ward",
            () -> BlockEntityType.Builder.of(WardBE::new, BLOCK.get()).build(null));

    private static DeferredItem<net.minecraft.world.item.BlockItem> registerItem() {
        DeferredItem<net.minecraft.world.item.BlockItem> i = com.chigusa.jsncraft.npc.ModEntities.ITEMS.register("moon_ward",
                () -> new net.minecraft.world.item.BlockItem(BLOCK.get(), new net.minecraft.world.item.Item.Properties()) {
                    @Override
                    public void appendHoverText(net.minecraft.world.item.ItemStack s, TooltipContext c, java.util.List<net.minecraft.network.chat.Component> t, net.minecraft.world.item.TooltipFlag f) {
                        t.add(net.minecraft.network.chat.Component.literal("置くと、まわり" + RADIUS + "マスが安全地帯になる").withStyle(net.minecraft.ChatFormatting.AQUA));
                        t.add(net.minecraft.network.chat.Component.literal("・敵がわかない／入ってきた敵を押し出す").withStyle(net.minecraft.ChatFormatting.GRAY));
                        t.add(net.minecraft.network.chat.Component.literal("・中にいる人は敵からダメージを受けない").withStyle(net.minecraft.ChatFormatting.GRAY));
                        t.add(net.minecraft.network.chat.Component.literal("・ボスには効かない／ダンジョンの中では使えない").withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
                    }
                });
        ModMoon.ITEMS.add(i);
        return i;
    }

    public static void init() {}

    // ---------------------------------------------------------------- 置いてある結界灯の一覧

    private static final Map<ResourceKey<Level>, Set<BlockPos>> WARDS = new HashMap<>();

    static void add(Level level, BlockPos pos) {
        WARDS.computeIfAbsent(level.dimension(), k -> new HashSet<>()).add(pos.immutable());
    }

    static void remove(Level level, BlockPos pos) {
        Set<BlockPos> s = WARDS.get(level.dimension());
        if (s != null) s.remove(pos);
    }

    /** ダンジョン（パーティダンジョンの部屋）の中では結界は張れない */
    public static boolean blocked(Level level) {
        return level.dimension().location().getNamespace().equals("partydungeon");
    }

    /** この場所は結界の中か */
    public static boolean inside(Level level, Vec3 at) {
        if (level.isClientSide || blocked(level)) return false;
        Set<BlockPos> s = WARDS.get(level.dimension());
        if (s == null || s.isEmpty()) return false;
        for (BlockPos w : s) if (within(w, at, 0)) return true;
        return false;
    }

    private static boolean within(BlockPos w, Vec3 at, double extra) {
        double dx = at.x - (w.getX() + 0.5), dz = at.z - (w.getZ() + 0.5), dy = at.y - w.getY();
        double r = RADIUS + 0.5 + extra;
        return dx * dx + dz * dz <= r * r && dy > -RADIUS - 1 && dy < RADIUS + 2;
    }

    private static boolean weak(Entity e) {
        return e instanceof Enemy && e instanceof LivingEntity l && l.getMaxHealth() <= BOSS_HP
                && !net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath().endsWith("_part");
    }

    // ---------------------------------------------------------------- イベント

    /** 中にいる人は、敵からのダメージを受けない（遠くから撃たれた矢なども） */
    @SubscribeEvent
    public static void onDamage(LivingIncomingDamageEvent e) {
        if (!(e.getEntity() instanceof Player p)) return;
        Entity src = e.getSource().getEntity();
        if (src == null || !weak(src)) return;
        if (inside(p.level(), p.position())) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void onKnockback(LivingKnockBackEvent e) {
        if (e.getEntity() instanceof Player p && inside(p.level(), p.position())) {
            LivingEntity last = p.getLastHurtByMob();
            if (last != null && weak(last)) e.setCanceled(true);
        }
    }

    /** 結界の中には敵がわかない（あとから出てきたもの。保存から読み込んだものは別） */
    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent e) {
        if (e.loadedFromDisk() || !(e.getEntity() instanceof Mob m) || !weak(m)) return;
        if (inside(e.getLevel(), m.position())) e.setCanceled(true);
    }

    // ---------------------------------------------------------------- ブロック

    public static class WardBlock extends Block implements EntityBlock {
        private static final VoxelShape SHAPE = Block.box(3, 0, 3, 13, 16, 13);

        public WardBlock(Properties p) {
            super(p);
        }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter g, BlockPos p, CollisionContext c) {
            return SHAPE;
        }

        @Override
        public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext ctx) {
            if (blocked(ctx.getLevel())) {
                if (ctx.getPlayer() != null && !ctx.getLevel().isClientSide)
                    ctx.getPlayer().displayClientMessage(net.minecraft.network.chat.Component.literal("§cダンジョンの中では結界は張れない"), true);
                return null;
            }
            return super.getStateForPlacement(ctx);
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new WardBE(pos, state);
        }

        @Override
        @SuppressWarnings("unchecked")
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState s, BlockEntityType<T> type) {
            return level.isClientSide || type != BE.get() ? null : (l, p, st, be) -> ((WardBE) be).serverTick((ServerLevel) l);
        }

        @Override
        public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity by, net.minecraft.world.item.ItemStack stack) {
            if (by instanceof Player p && !level.isClientSide) {
                p.displayClientMessage(net.minecraft.network.chat.Component.literal("§b結界が張られた（まわり" + RADIUS + "マス）"), true);
            }
        }
    }

    public static class WardBE extends BlockEntity {
        private int t;

        public WardBE(BlockPos pos, BlockState state) {
            super(BE.get(), pos, state);
        }

        @Override
        public void onLoad() {
            super.onLoad();
            if (level != null && !level.isClientSide) add(level, worldPosition);
        }

        @Override
        public void setRemoved() {
            if (level != null && !level.isClientSide) remove(level, worldPosition);
            super.setRemoved();
        }

        @Override
        public void onChunkUnloaded() {
            if (level != null && !level.isClientSide) remove(level, worldPosition);
            super.onChunkUnloaded();
        }

        void serverTick(ServerLevel level) {
            if (blocked(level)) return;
            if (++t % 2 != 0) return;
            Vec3 c = Vec3.atBottomCenterOf(worldPosition);
            AABB box = new AABB(worldPosition).inflate(RADIUS + 2, RADIUS + 2, RADIUS + 2);
            for (Mob m : level.getEntitiesOfClass(Mob.class, box, MoonWard::weak)) {
                // 狙っている相手が結界の中なら、あきらめさせる
                if (m.getTarget() != null && inside(level, m.getTarget().position())) m.setTarget(null);
                if (!within(worldPosition, m.position(), 0.3)) continue;
                Vec3 d = new Vec3(m.getX() - c.x, 0, m.getZ() - c.z);
                if (d.lengthSqr() < 1.0E-4) d = new Vec3(1, 0, 0);
                d = d.normalize();
                double dist = Math.sqrt((m.getX() - c.x) * (m.getX() - c.x) + (m.getZ() - c.z) * (m.getZ() - c.z));
                if (dist < RADIUS - 1.5) {
                    // 足元から出てきたものなど、深く入りこんだ敵は結界のふちまで飛ばす
                    Vec3 to = c.add(d.scale(RADIUS + 1.5));
                    BlockPos stand = MoonSpawner.stand(level, (int) Math.floor(to.x), (int) Math.floor(m.getY()) + 3, (int) Math.floor(to.z), 8);
                    if (stand != null) m.teleportTo(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5);
                    else m.setDeltaMovement(d.x * 1.2, 0.5, d.z * 1.2);
                    level.sendParticles(ParticleTypes.END_ROD, m.getX(), m.getY() + 1, m.getZ(), 8, 0.3, 0.5, 0.3, 0.02);
                } else {
                    m.setDeltaMovement(d.x * 0.7, 0.25, d.z * 0.7);
                }
                m.hurtMarked = true;
            }
            // 結界のふちを、ときどき光らせる
            if (t % 40 == 0) {
                for (int i = 0; i < 24; i++) {
                    double a = Math.PI * 2 * i / 24;
                    level.sendParticles(ParticleTypes.END_ROD, c.x + Math.cos(a) * (RADIUS + 0.5), c.y + 0.3, c.z + Math.sin(a) * (RADIUS + 0.5), 1, 0, 0.1, 0, 0);
                }
            }
        }
    }

    private MoonWard() {}
}
