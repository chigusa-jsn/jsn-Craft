package com.chigusa.jsncraft.moon.city;

import com.chigusa.jsncraft.JsnCraft;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** 月の都の「帰還の魔法陣」。絵は 3×3、まん中のまわり1マスに3秒立つと地球へ帰る（ベッドがあればベッド、なければ初期スポーン） */
@EventBusSubscriber(modid = JsnCraft.MODID)
public class MoonReturnBlock extends Block {
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 1, 16);
    private static final String STAND = "jsn_moon_return";

    public MoonReturnBlock(Properties p) {
        super(p);
    }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource r) {
        for (int i = 0; i < 3; i++) {
            double a = r.nextDouble() * Math.PI * 2, d = r.nextDouble() * 1.4;
            level.addParticle(i == 0 ? ParticleTypes.END_ROD : ParticleTypes.ENCHANT, pos.getX() + 0.5 + Math.cos(a) * d, pos.getY() + 0.1,
                    pos.getZ() + 0.5 + Math.sin(a) * d, 0, 0.05 + r.nextDouble() * 0.1, 0);
        }
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer sp) || sp.tickCount % 10 != 0 || sp.isSpectator()) return;
        ServerLevel level = sp.serverLevel();
        BlockPos feet = sp.blockPosition();
        boolean on = false;
        for (int dx = -1; dx <= 1 && !on; dx++)
            for (int dz = -1; dz <= 1; dz++)
                if (level.getBlockState(feet.offset(dx, 0, dz)).is(ModMoonCity.RETURN.get())) { on = true; break; }
        var tag = sp.getPersistentData();
        if (!on) { tag.remove(STAND); return; }
        int n = tag.getInt(STAND) + 1;
        tag.putInt(STAND, n);
        if (n < 6) {
            sp.displayClientMessage(Component.literal("地球へ帰る… " + "●".repeat(n) + "○".repeat(6 - n)).withStyle(ChatFormatting.YELLOW), true);
            level.sendParticles(ParticleTypes.END_ROD, sp.getX(), sp.getY() + 0.2, sp.getZ(), 6, 0.5, 0.1, 0.5, 0.05);
            return;
        }
        tag.remove(STAND);
        ServerLevel earth = sp.server.overworld();
        double ty;
        BlockPos to;
        if (sp.getRespawnDimension() == net.minecraft.world.level.Level.OVERWORLD && sp.getRespawnPosition() != null) {
            to = sp.getRespawnPosition();                                   // ベッドの上
            earth.getChunk(to.getX() >> 4, to.getZ() >> 4);
            ty = to.getY() + 0.6;
        } else {
            BlockPos sp0 = earth.getSharedSpawnPos();
            earth.getChunk(sp0.getX() >> 4, sp0.getZ() >> 4);
            to = sp0;
            ty = earth.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, sp0.getX(), sp0.getZ());
        }
        level.sendParticles(ParticleTypes.END_ROD, sp.getX(), sp.getY() + 1, sp.getZ(), 60, 0.4, 1.0, 0.4, 0.1);
        level.playSound(null, sp.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.0F, 1.4F);
        sp.teleportTo(earth, to.getX() + 0.5, ty, to.getZ() + 0.5, sp.getYRot(), 0F);
        sp.resetFallDistance();
        earth.playSound(null, sp.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0F, 1.4F);
        sp.displayClientMessage(Component.literal("🌍 地球に帰ってきた").withStyle(ChatFormatting.AQUA), true);
    }
}
