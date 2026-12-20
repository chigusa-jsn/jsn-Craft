package com.chigusa.jsncraft.weapon.evo;

import com.chigusa.jsncraft.combat.Affinity;
import com.chigusa.jsncraft.magic.MageSpells.Elem;
import com.chigusa.jsncraft.weapon.KatanaItem;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** 分岐ツリーの刀。属性があれば、弱点の計算と、当てたときの効果に使う */
public class EvoKatanaItem extends KatanaItem implements Affinity.Elemental, EvoItem {
    private final EvoTree.Node node;

    public EvoKatanaItem(EvoTree.Node n) {
        super(new Spec(n.tier(), n.id(), n.name(), n.uses(), n.damage(), n.speed(), n.skill(), n.rarity(), n.tier() >= 4));
        this.node = n;
    }

    @Override
    public EvoTree.Node node() {
        return node;
    }

    @Override
    public Elem element(ItemStack stack) {
        return node.elem();
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
        lines.add(EvoItem.head("剣士の刀", node));
        lines.add(Component.literal("持つとスキルのダメージ +" + Math.round(node.skill() * 100) + "%").withStyle(ChatFormatting.BLUE));
        if (node.crit() > 0) lines.add(Component.literal("会心率 +" + Math.round(node.crit() * 100) + "%").withStyle(ChatFormatting.BLUE));
        EvoItem.tail(node, lines, EvoEffects.describe(node));
    }
}
