package com.chigusa.jsncraft.farming;

import com.chigusa.jsncraft.job.JobLevels;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;

import java.util.List;

/**
 * 巨大化の肥料：実りきった同じ作物が3×3にそろっているところで使うと、すぐに巨大作物になる（農家だけ）。
 * 豊穣の土でなくてもよい。3×3のどの作物に使ってもOK。
 */
public class GiantFertilizerItem extends Item {
    public GiantFertilizerItem(Properties p) {
        super(p);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        if (!(ctx.getLevel() instanceof ServerLevel level) || !(ctx.getPlayer() instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
        if (JobLevels.farmer(p) < 0) {
            p.displayClientMessage(Component.literal("巨大化の肥料を使えるのは、農家（耕し手・守り手）だけ").withStyle(ChatFormatting.RED), true);
            return InteractionResult.FAIL;
        }
        BlockPos at = ctx.getClickedPos();
        if (GiantKind.of(level.getBlockState(at).getBlock()) == null) at = at.above();
        if (GiantKind.of(level.getBlockState(at).getBlock()) == null) {
            p.displayClientMessage(Component.literal("巨大にできる作物に使ってね").withStyle(ChatFormatting.RED), true);
            return InteractionResult.FAIL;
        }
        // 押したところを真ん中に、だめならまわりを真ん中にしてためす
        for (int dx = 0; dx <= 2; dx++) {
            for (int dz = 0; dz <= 2; dz++) {
                int ox = dx == 0 ? 0 : dx == 1 ? -1 : 1, oz = dz == 0 ? 0 : dz == 1 ? -1 : 1;
                if (GiantCropBlock.tryForm(level, at.offset(ox, 0, oz), false)) {
                    if (!p.getAbilities().instabuild) ctx.getItemInHand().shrink(1);
                    p.displayClientMessage(Component.literal("巨大になった！").withStyle(ChatFormatting.GOLD), true);
                    return InteractionResult.CONSUME;
                }
            }
        }
        p.displayClientMessage(Component.literal("実りきった同じ作物を、3×3にそろえてね").withStyle(ChatFormatting.RED), true);
        return InteractionResult.FAIL;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.literal("実りきった同じ作物が3×3にそろっているところで使うと、すぐ巨大作物になる").withStyle(ChatFormatting.GRAY));
        tip.add(Component.literal("豊穣の土でなくてもOK。農家（耕し手・守り手）だけ使える").withStyle(ChatFormatting.DARK_GRAY));
        tip.add(Component.literal("小麦・ニンジン・じゃがいも・ビーツ・米・トマト・キャベツ・玉ねぎ").withStyle(ChatFormatting.DARK_GRAY));
    }
}
