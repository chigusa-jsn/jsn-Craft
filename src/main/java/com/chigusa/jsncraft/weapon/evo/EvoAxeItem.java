package com.chigusa.jsncraft.weapon.evo;

import com.chigusa.jsncraft.combat.Affinity;
import com.chigusa.jsncraft.magic.MageSpells.Elem;
import com.chigusa.jsncraft.weapon.JobAxeItem;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** 分岐ツリーの大斧（斧使い）。剛は重い戦斧、迅は軽い手斧 */
public class EvoAxeItem extends JobAxeItem implements Affinity.Elemental, EvoItem {
    private final EvoTree.Node node;

    public EvoAxeItem(EvoTree.Node n) {
        super(spec(n));
        this.node = n;
    }

    public static Spec spec(EvoTree.Node n) {
        int t = n.tier();
        float dmg = new float[]{0, 9.5F, 10F, 10.5F, 11.5F, 12.5F, 13.5F, 15F}[t];
        float dig = new float[]{0, 4F, 6F, 8F, 9F, 9.5F, 10F, 11F}[t];
        float speed = new float[]{0, 0.85F, 0.9F, 1.0F, 1.0F, 1.05F, 1.05F, 1.1F}[t];
        if (n.gou()) { dmg += 1.5F; speed -= 0.1F; } else { dmg -= 1F; speed += 0.25F; }
        if (n.kind() == EvoTree.Kind.MU && t >= 5) dmg -= 1F;
        if (n.kind() == EvoTree.Kind.KIWAMI) dmg += 1.5F;
        return new Spec(t, n.id(), n.name(), n.uses(), dig, dmg, speed, n.skill(), n.rarity(), t >= 4);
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
        lines.add(EvoItem.head("斧使いの大斧", node));
        lines.add(Component.literal("持つとスキルのダメージ +" + Math.round(node.skill() * 100) + "%").withStyle(ChatFormatting.BLUE));
        if (node.crit() > 0) lines.add(Component.literal("会心率 +" + Math.round(node.crit() * 100) + "%").withStyle(ChatFormatting.BLUE));
        EvoItem.tail(node, lines, EvoEffects.describe(node));
    }
}
