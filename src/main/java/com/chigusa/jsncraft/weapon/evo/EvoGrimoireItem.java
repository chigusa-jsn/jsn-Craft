package com.chigusa.jsncraft.weapon.evo;

import com.chigusa.jsncraft.weapon.GrimoireItem;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** 分岐ツリーの術師の魔導書（EvoMagic を見る） */
public class EvoGrimoireItem extends GrimoireItem implements EvoMagic {
    private final EvoTree.Node node;

    public EvoGrimoireItem(EvoTree.Node n) {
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
        EvoMagic.lines(node, tier(), "精霊の術師の魔導書", "精霊弾", lines);
    }
}
