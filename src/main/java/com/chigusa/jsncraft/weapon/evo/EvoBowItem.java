package com.chigusa.jsncraft.weapon.evo;

import com.chigusa.jsncraft.combat.Affinity;
import com.chigusa.jsncraft.magic.MageSpells.Elem;
import com.chigusa.jsncraft.weapon.JobBowItem;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** 分岐ツリーの長弓（射手）。剛は矢が強い大弓、迅は矢が速い短弓。矢が当たると属性の効果が出る */
public class EvoBowItem extends JobBowItem implements Affinity.Elemental, EvoItem {
    private final EvoTree.Node node;

    public EvoBowItem(EvoTree.Node n) {
        super(spec(n));
        this.node = n;
    }

    public static Spec spec(EvoTree.Node n) {
        int t = n.tier();
        double dmg = new double[]{0, 1.0, 1.1, 1.25, 1.4, 1.5, 1.6, 1.85}[t];
        float speed = new float[]{0, 1.0F, 1.05F, 1.1F, 1.15F, 1.18F, 1.2F, 1.25F}[t];
        if (n.gou()) dmg += 0.15; else speed += 0.15F;
        if (n.kind() == EvoTree.Kind.MU && t >= 5) dmg -= 0.05;
        if (n.kind() == EvoTree.Kind.KIWAMI) dmg += 0.1;
        int uses = new int[]{0, 400, 600, 1000, 1800, 2100, 2400, 3200}[t];
        return new Spec(t, n.id(), n.name(), uses, Math.round(dmg * 100) / 100.0, Math.round(speed * 100) / 100F, n.skill(), n.rarity(), t >= 4);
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
        Spec sp = spec();
        lines.add(EvoItem.head("射手の長弓", node));
        lines.add(Component.literal("矢のダメージ ×" + sp.damage() + "・矢の速さ ×" + sp.speed()).withStyle(ChatFormatting.BLUE));
        lines.add(Component.literal("持つとスキルのダメージ +" + Math.round(sp.skill() * 100) + "%").withStyle(ChatFormatting.BLUE));
        if (node.crit() > 0) lines.add(Component.literal("会心率 +" + Math.round(node.crit() * 100) + "%").withStyle(ChatFormatting.BLUE));
        String eff = EvoEffects.describe(node);
        EvoItem.tail(node, lines, eff == null ? null : eff + "（矢が当たったとき）");
    }
}
