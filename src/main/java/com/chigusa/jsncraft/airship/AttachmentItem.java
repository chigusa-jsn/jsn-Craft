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
        java.util.List<String> w = new java.util.ArrayList<>();
        if (kind.airship) w.add("飛空艇");
        if (kind.submarine) w.add("潜水艦");
        if (kind.ship) w.add("船");
        String where = w.size() == 1 ? w.get(0) + "だけ" : String.join("・", w);
        tip.add(Component.literal("使える乗り物：" + where).withStyle(ChatFormatting.DARK_AQUA));
        tip.add(Component.literal("乗り物の画面（しゃがんで右クリック）のアタッチメント枠に入れる").withStyle(ChatFormatting.DARK_GRAY));
    }
}
