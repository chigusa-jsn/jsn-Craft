package com.chigusa.jsncraft.airship;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** 飛空艇・潜水艦のアタッチメント。しゃがんで右クリックの画面の「アタッチメント」の枠に入れる */
public class AttachmentItem extends Item {
    private final VehicleAttachment kind;

    public AttachmentItem(VehicleAttachment kind, Properties p) {
        super(p);
        this.kind = kind;
    }

    public VehicleAttachment kind() {
        return kind;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.literal(kind.desc).withStyle(ChatFormatting.GRAY));
        String where = kind.airship && kind.submarine ? "飛空艇・潜水艦" : kind.airship ? "飛空艇だけ" : "潜水艦だけ";
        tip.add(Component.literal("使える乗り物：" + where).withStyle(ChatFormatting.DARK_AQUA));
        tip.add(Component.literal("乗り物の画面（しゃがんで右クリック）のアタッチメント枠に入れる").withStyle(ChatFormatting.DARK_GRAY));
    }
}
