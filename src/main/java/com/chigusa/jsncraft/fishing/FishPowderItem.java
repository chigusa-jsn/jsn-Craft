package com.chigusa.jsncraft.fishing;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;

import java.util.List;

/** 魚粉：料理の隠し味。作物に使うと骨粉と同じように育つ（肥料） */
public class FishPowderItem extends Item {
    public FishPowderItem(Properties p) {
        super(p);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        var level = ctx.getLevel();
        var pos = ctx.getClickedPos();
        if (BoneMealItem.growCrop(ctx.getItemInHand(), level, pos)) {
            if (!level.isClientSide) level.levelEvent(1505, pos, 15);
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return InteractionResult.PASS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.literal("料理の隠し味になる").withStyle(ChatFormatting.GRAY));
        tip.add(Component.literal("作物に使うと肥料になる（骨粉と同じ）").withStyle(ChatFormatting.DARK_GRAY));
    }
}
