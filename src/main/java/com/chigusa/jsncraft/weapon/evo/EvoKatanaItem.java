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
public class EvoKatanaItem extends KatanaItem implements Affinity.Elemental {
    private final EvoTree.Node node;

    public EvoKatanaItem(EvoTree.Node n) {
        super(new Spec(n.tier(), n.id(), n.name(), n.uses(), n.damage(), n.speed(), n.skill(), n.rarity(), n.tier() >= 4));
        this.node = n;
    }

    public EvoTree.Node node() {
        return node;
    }

    @Override
    public Elem element(ItemStack stack) {
        return node.elem();
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
        String kind = switch (node.kind()) {
            case MU -> "無";
            case KIWAMI -> "極";
            case ELEM -> Affinity.name(node.elem());
            default -> "";
        };
        String head = "剣士の刀（" + node.tier() + "段目" + (node.style().isEmpty() ? "" : "・" + node.style()) + (kind.isEmpty() ? "" : "・" + kind) + "）";
        lines.add(Component.literal(head).withStyle(ChatFormatting.DARK_AQUA));
        lines.add(Component.literal("持つとスキルのダメージ +" + Math.round(node.skill() * 100) + "%").withStyle(ChatFormatting.BLUE));
        if (node.crit() > 0) lines.add(Component.literal("会心率 +" + Math.round(node.crit() * 100) + "%").withStyle(ChatFormatting.BLUE));
        String eff = EvoEffects.describe(node);
        if (eff != null) lines.add(Component.literal(eff).withStyle(ChatFormatting.GOLD));
        if (node.tier() < 7) lines.add(Component.literal("進化台で次の刀へ（魔紋と強化はそのまま）").withStyle(ChatFormatting.DARK_GRAY));
    }
}
