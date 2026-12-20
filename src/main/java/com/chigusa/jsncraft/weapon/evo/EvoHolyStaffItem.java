package com.chigusa.jsncraft.weapon.evo;

import com.chigusa.jsncraft.weapon.HolyStaffItem;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** 分岐ツリーの聖杖（EvoMagic を見る） */
public class EvoHolyStaffItem extends HolyStaffItem implements EvoMagic {
    private final EvoTree.Node node;

    public EvoHolyStaffItem(EvoTree.Node n) {
        super(EvoMagic.tier(n));
        this.node = n;
    }

    @Override
    public EvoTree.Node node() {
        return node;
    }

    @Override
    public int cooldown() {
        return EvoMagic.cooldown(node);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
        EvoMagic.lines(node, tier(), "癒し手の聖杖", "聖光弾", lines);
    }
}
