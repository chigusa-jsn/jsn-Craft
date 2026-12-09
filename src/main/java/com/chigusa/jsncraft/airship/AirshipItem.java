package com.chigusa.jsncraft.airship;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import java.util.List;

/** 仕舞った飛空艇。地面に向けて使うと、そこに出てくる（中の荷物・燃料・色はそのまま）。 */
public class AirshipItem extends Item {
    private final int tier;
    /** 0 飛空艇 / 1 潜水艦 / 2 船 */
    private final int kind;
    private final boolean sub, ship;

    public AirshipItem(int tier, Properties props) {
        this(tier, 0, props);
    }

    public AirshipItem(int tier, int kind, Properties props) {
        super(props);
        this.tier = tier;
        this.kind = kind;
        this.sub = kind == 1;
        this.ship = kind == 2;
    }

    public int kind() {
        return kind;
    }

    public int tier() {
        return tier;
    }

    public boolean submarine() {
        return sub;
    }

    /** 潜水艦：水の面に向けて使うと、水の中に出てくる */
    @Override
    public net.minecraft.world.InteractionResultHolder<ItemStack> use(Level level, Player player, net.minecraft.world.InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (kind == 0) return net.minecraft.world.InteractionResultHolder.pass(stack);
        net.minecraft.world.phys.BlockHitResult hit = getPlayerPOVHitResult(level, player, net.minecraft.world.level.ClipContext.Fluid.SOURCE_ONLY);
        if (hit.getType() != net.minecraft.world.phys.HitResult.Type.BLOCK || !level.getFluidState(hit.getBlockPos()).is(net.minecraft.tags.FluidTags.WATER))
            return net.minecraft.world.InteractionResultHolder.pass(stack);
        if (!(level instanceof ServerLevel sl)) return net.minecraft.world.InteractionResultHolder.success(stack);
        return spawn(sl, player, stack, sub ? hit.getBlockPos().below() : hit.getBlockPos()) ? net.minecraft.world.InteractionResultHolder.consume(stack)
                : net.minecraft.world.InteractionResultHolder.fail(stack);
    }

    private boolean spawn(ServerLevel sl, @org.jetbrains.annotations.Nullable Player player, ItemStack stack, BlockPos pos) {
        Airship v = (sub ? ModAirships.SUBMARINE : this.ship ? ModAirships.SHIP : ModAirships.AIRSHIP).get().create(sl);
        if (v == null) return false;
        v.loadFrom(stack, player);
        v.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, player != null ? player.getYRot() : 0, 0);
        if (!sl.noCollision(v, v.getBoundingBox())) {
            if (player != null) player.displayClientMessage(Component.literal("ここは狭くて出せない（広い所で使おう）").withStyle(ChatFormatting.RED), true);
            return false;
        }
        sl.addFreshEntity(v);
        sl.playSound(null, pos, kind != 0 ? SoundEvents.PLAYER_SPLASH : SoundEvents.BUNDLE_DROP_CONTENTS, SoundSource.NEUTRAL, 1.0F, 0.8F);
        sl.sendParticles(sub ? net.minecraft.core.particles.ParticleTypes.BUBBLE_COLUMN_UP : this.ship ? net.minecraft.core.particles.ParticleTypes.SPLASH : net.minecraft.core.particles.ParticleTypes.CLOUD,
                pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 30, 1.0, 0.8, 1.0, 0.05);
        stack.shrink(1);
        return true;
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        Player player = ctx.getPlayer();
        BlockPos pos = ctx.getClickedPos().relative(ctx.getClickedFace());
        if (!(level instanceof ServerLevel sl)) return InteractionResult.SUCCESS;
        return spawn(sl, player, ctx.getItemInHand(), pos) ? InteractionResult.CONSUME : InteractionResult.FAIL;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
        int seats = Airship.seatsOf(tier).size();
        tip.add(Component.literal(seats + "人乗り・荷物 " + 9 * tier + " 枠・アタッチメント " + tier + " 枠").withStyle(ChatFormatting.GRAY));
        CompoundTag t = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getCompound("jsn_airship");
        int fuel = t.getInt("fuel");
        int sec = fuel / 20;
        tip.add(Component.literal(String.format("燃料 %d:%02d", sec / 60, sec % 60)).withStyle(fuel > 0 ? ChatFormatting.GOLD : ChatFormatting.DARK_GRAY));
        boolean cargo = false;
        for (var e : t.getList("Items", 10)) {
            int slot = ((CompoundTag) e).getByte("Slot") & 255;
            if (slot >= 1 && slot < Airship.ATTACH_START) cargo = true;
        }
        if (cargo) tip.add(Component.literal("荷物が入っている").withStyle(ChatFormatting.AQUA));
        int att = 0;
        for (var e : t.getList("Items", 10)) if ((((CompoundTag) e).getByte("Slot") & 255) >= Airship.ATTACH_START) att++;
        if (att > 0) tip.add(Component.literal("アタッチメント " + att + " 個付き").withStyle(ChatFormatting.LIGHT_PURPLE));
        tip.add(Component.literal(sub ? "水に向けて使うと出てくる（水の中を進む）" : ship ? "水に向けて使うと出てくる（水の上を進む・W/S で速度レバー）" : "地面に向けて使うと出てくる").withStyle(ChatFormatting.DARK_AQUA));
        tip.add(Component.literal("乗る：右クリック／荷物・燃料・アタッチメント・仕舞う：しゃがんで右クリック").withStyle(ChatFormatting.DARK_GRAY));
        tip.add(Component.literal(sub ? "染料で塔の色、木材で船体の色が変わる" : ship ? "染料で帆、木材で船体の色が変わる" : "染料で気球、木材で船体の色が変わる").withStyle(ChatFormatting.DARK_GRAY));
        if (tier < 3) tip.add(Component.literal("鍛冶師が鍛冶台で大きくできる").withStyle(ChatFormatting.DARK_GRAY));
    }
}
