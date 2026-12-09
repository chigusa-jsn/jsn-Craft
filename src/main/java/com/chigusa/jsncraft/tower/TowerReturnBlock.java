package com.chigusa.jsncraft.tower;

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
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** 塔の屋上の「帰還の魔法陣」。絵は 3×3、まん中のブロックのまわり 1 マスに立つと塔の入口へ戻る */
@EventBusSubscriber(modid = JsnCraft.MODID)
public class TowerReturnBlock extends Block {
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 1, 16);
    private static final String COOL = "jsn_tower_return";

    public TowerReturnBlock(Properties p) {
        super(p);
    }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource r) {
        for (int i = 0; i < 2; i++) {
            double a = r.nextDouble() * Math.PI * 2, d = r.nextDouble() * 1.4;
            level.addParticle(ParticleTypes.ENCHANT, pos.getX() + 0.5 + Math.cos(a) * d, pos.getY() + 0.1,
                    pos.getZ() + 0.5 + Math.sin(a) * d, 0, 0.6 + r.nextDouble() * 0.4, 0);
        }
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer sp) || sp.tickCount % 10 != 0 || sp.isSpectator()) return;
        if (sp.level().getGameTime() < sp.getPersistentData().getLong(COOL)) return;
        ServerLevel level = sp.serverLevel();
        BlockPos feet = sp.blockPosition();
        BlockPos circle = null;
        for (int dx = -1; dx <= 1 && circle == null; dx++)
            for (int dz = -1; dz <= 1; dz++) {
                BlockPos p = feet.offset(dx, 0, dz);
                if (level.getBlockState(p).is(ModTowers.RETURN.get())) { circle = p; break; }
            }
        if (circle == null) return;
        StructureStart start = level.structureManager().getStructureWithPieceAt(circle, TowerProtect.TOWERS);
        if (!start.isValid()) return;
        TowerPiece tower = null;
        for (StructurePiece p : start.getPieces()) if (p instanceof TowerPiece t) { tower = t; break; }
        if (tower == null) return;

        BlockPos o = tower.origin();
        int rad = tower.radius();
        // 入口の外（南）に足場があればそこ、なければ入口の内側
        BlockPos out = new BlockPos(o.getX(), o.getY() + 1, o.getZ() + rad + 1);
        boolean outsideOk = level.getBlockState(out).getCollisionShape(level, out).isEmpty()
                && level.getBlockState(out.above()).getCollisionShape(level, out.above()).isEmpty()
                && !level.getBlockState(out.below()).getCollisionShape(level, out.below()).isEmpty()
                && level.getFluidState(out).isEmpty();
        BlockPos to = outsideOk ? out : new BlockPos(o.getX(), o.getY() + 1, o.getZ() + rad - 1);

        level.sendParticles(ParticleTypes.REVERSE_PORTAL, sp.getX(), sp.getY() + 1, sp.getZ(), 40, 0.4, 0.8, 0.4, 0.05);
        level.playSound(null, sp.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.8F, 1.2F);
        sp.teleportTo(level, to.getX() + 0.5, to.getY(), to.getZ() + 0.5, 0F, 0F);   // 南（塔の外）向き
        sp.resetFallDistance();
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, sp.getX(), sp.getY() + 1, sp.getZ(), 40, 0.4, 0.8, 0.4, 0.05);
        level.playSound(null, sp.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.8F, 1.2F);
        sp.getPersistentData().putLong(COOL, level.getGameTime() + 40);
        sp.displayClientMessage(Component.literal("塔の入口に戻った").withStyle(ChatFormatting.AQUA), true);
    }
}
