package com.chigusa.jsncraft.weapon.evo;

import com.chigusa.jsncraft.combat.Affinity;
import com.chigusa.jsncraft.magic.MageSpells.Elem;
import com.chigusa.jsncraft.weapon.JobSwordItem;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** 分岐ツリーの騎士剣（盾騎士）。剛は重い両手剣、迅は軽い細剣 */
public class EvoSwordItem extends JobSwordItem implements Affinity.Elemental, EvoItem {
    private final EvoTree.Node node;

    public EvoSwordItem(EvoTree.Node n) {
        super(spec(n));
        this.node = n;
    }

    public static Spec spec(EvoTree.Node n) {
        int t = n.tier();
        int dmg = new int[]{0, 6, 7, 8, 9, 10, 11, 12}[t];
        if (n.gou()) dmg += 1;
        if (n.kind() == EvoTree.Kind.MU && t >= 5) dmg -= 1;
        if (n.kind() == EvoTree.Kind.KIWAMI) dmg += 1;
        float speed = 1.6F + 0.025F * (t - 1) + (n.gou() ? -0.2F : 0.3F);
        return new Spec(t, n.id(), n.name(), n.uses(), dmg, speed, n.skill(), n.rarity(), t >= 4);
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
        lines.add(EvoItem.head("盾騎士の剣", node));
        lines.add(Component.literal("持つとスキルのダメージ +" + Math.round(node.skill() * 100) + "%").withStyle(ChatFormatting.BLUE));
        if (node.crit() > 0) lines.add(Component.literal("会心率 +" + Math.round(node.crit() * 100) + "%").withStyle(ChatFormatting.BLUE));
        EvoItem.tail(node, lines, EvoEffects.describe(node));
    }
}
