package com.chigusa.jsncraft.moon.city;

import com.chigusa.jsncraft.moon.ModMoon;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * かぐや姫の祭壇（大きな月の都の北の庭）。月の光珠を捧げると、かぐや姫（jsnboss:kaguya）が降りてくる。
 * かぐや姫がまだ入っていない間は、捧げられない。
 */
public class MoonAltarBlock extends Block {
    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 12, 15);
    public static final ResourceLocation BOSS = ResourceLocation.fromNamespaceAndPath("jsnboss", "kaguya");

    public MoonAltarBlock(Properties p) {
        super(p);
    }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource r) {
        if (r.nextInt(2) == 0) level.addParticle(ParticleTypes.END_ROD, pos.getX() + 0.5 + (r.nextDouble() - 0.5) * 0.6,
                pos.getY() + 0.9, pos.getZ() + 0.5 + (r.nextDouble() - 0.5) * 0.6, 0, 0.03, 0);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(ModMoon.MOON_LIGHT_ORB.get())) {
            if (!level.isClientSide) player.displayClientMessage(Component.literal("月の光珠を捧げると、何かが降りてくるらしい…").withStyle(ChatFormatting.GRAY), true);
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (level.isClientSide) return ItemInteractionResult.SUCCESS;
        ServerLevel sl = (ServerLevel) level;
        var type = BuiltInRegistries.ENTITY_TYPE.getOptional(BOSS);
        if (type.isEmpty()) {
            player.displayClientMessage(Component.literal("祭壇はまだ静まりかえっている…（準備中）").withStyle(ChatFormatting.GRAY), true);
            return ItemInteractionResult.SUCCESS;
        }
        if (!sl.getEntities(type.get(), player.getBoundingBox().inflate(64), Entity::isAlive).isEmpty()) {
            player.displayClientMessage(Component.literal("かぐや姫はもう降りてきている").withStyle(ChatFormatting.GRAY), true);
            return ItemInteractionResult.SUCCESS;
        }
        Entity boss = type.get().create(sl);
        if (boss == null) return ItemInteractionResult.SUCCESS;
        stack.consume(1, player);
        boss.moveTo(pos.getX() + 0.5, pos.getY() + 8, pos.getZ() + 6.5, 180F, 0F);
        boss.getPersistentData().putLong("jsn_altar", pos.asLong());
        sl.addFreshEntity(boss);
        sl.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 80, 0.5, 3, 0.5, 0.05);
        sl.playSound(null, pos, SoundEvents.BEACON_POWER_SELECT, SoundSource.HOSTILE, 2.0F, 0.6F);
        return ItemInteractionResult.SUCCESS;
    }
}
