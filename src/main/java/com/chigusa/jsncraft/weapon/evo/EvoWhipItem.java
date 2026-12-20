package com.chigusa.jsncraft.weapon.evo;

import com.chigusa.jsncraft.combat.Affinity;
import com.chigusa.jsncraft.magic.MageSpells.Elem;
import com.chigusa.jsncraft.weapon.WhipItem;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** 分岐ツリーの鞭（獣使い）。剛は重い鎖鞭、迅は遠くまで届く長鞭 */
public class EvoWhipItem extends WhipItem implements Affinity.Elemental, EvoItem {
    private final EvoTree.Node node;

    public EvoWhipItem(EvoTree.Node n) {
        super(spec(n));
        this.node = n;
    }

    public static Spec spec(EvoTree.Node n) {
        int t = n.tier();
        float dmg = new float[]{0, 3F, 4F, 5F, 6F, 6.75F, 7.5F, 9F}[t];
        float speed = new float[]{0, 1.6F, 1.6F, 1.7F, 1.7F, 1.75F, 1.8F, 1.9F}[t];
        double reach = new double[]{0, 1.5, 1.75, 2.0, 2.25, 2.4, 2.5, 3.0}[t];
        if (n.gou()) { dmg += 1F; reach -= 0.25; } else { dmg -= 0.5F; reach += 0.75; }
        if (n.kind() == EvoTree.Kind.MU && t >= 5) dmg -= 0.5F;
        if (n.kind() == EvoTree.Kind.KIWAMI) { dmg += 1F; reach += 0.25; }
        return new Spec(t, n.id(), n.name(), n.uses(), dmg, speed, reach, n.skill(), n.rarity(), t >= 4);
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
        lines.add(EvoItem.head("獣使いの鞭", node));
        lines.add(Component.literal("持つとスキルと相棒のダメージ +" + Math.round(sp.skill() * 100) + "%").withStyle(ChatFormatting.BLUE));
        lines.add(Component.literal("攻撃が " + sp.reach() + " ブロック遠くまで届く").withStyle(ChatFormatting.BLUE));
        lines.add(Component.literal("伸びた鞭の線の上の敵に、まとめて当たる・叩いた敵を相棒たちが狙う").withStyle(ChatFormatting.BLUE));
        if (node.crit() > 0) lines.add(Component.literal("会心率 +" + Math.round(node.crit() * 100) + "%").withStyle(ChatFormatting.BLUE));
        EvoItem.tail(node, lines, EvoEffects.describe(node));
    }
}
