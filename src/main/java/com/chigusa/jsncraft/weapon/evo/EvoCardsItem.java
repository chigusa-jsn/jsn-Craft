package com.chigusa.jsncraft.weapon.evo;

import com.chigusa.jsncraft.combat.Affinity;
import com.chigusa.jsncraft.magic.MageSpells.Elem;
import com.chigusa.jsncraft.weapon.CardDeckItem;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** 分岐ツリーの勝負札（ギャンブラー）。剛は花札（ダメージ）、迅はかるた（速さと運） */
public class EvoCardsItem extends CardDeckItem implements Affinity.Elemental, EvoItem {
    private final EvoTree.Node node;

    public EvoCardsItem(EvoTree.Node n) {
        super(spec(n));
        this.node = n;
    }

    public static Spec spec(EvoTree.Node n) {
        int t = n.tier();
        float dmg = new float[]{0, 2.5F, 3.5F, 4.5F, 5.5F, 6.25F, 7F, 8.5F}[t];
        float speed = new float[]{0, 2.0F, 2.0F, 2.1F, 2.1F, 2.15F, 2.2F, 2.3F}[t];
        double luck = new double[]{0, 1, 1.5, 2, 2.5, 2.75, 3, 4}[t];
        if (n.gou()) dmg += 1F; else { speed += 0.2F; luck += 1; }
        if (n.kind() == EvoTree.Kind.MU && t >= 5) dmg -= 0.5F;
        if (n.kind() == EvoTree.Kind.KIWAMI) { dmg += 1F; luck += 0.5; }
        return new Spec(t, n.id(), n.name(), n.uses(), dmg, speed, luck, n.skill(), n.rarity(), t >= 4);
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
        lines.add(EvoItem.head("ギャンブラーの勝負札", node));
        lines.add(Component.literal("持つとスキルのダメージ +" + Math.round(sp.skill() * 100) + "%").withStyle(ChatFormatting.BLUE));
        lines.add(Component.literal("持つと運（幸運） +" + sp.luck() + "：ギャンブラーの技が当たりやすくなる").withStyle(ChatFormatting.BLUE));
        if (node.crit() > 0) lines.add(Component.literal("会心率 +" + Math.round(node.crit() * 100) + "%").withStyle(ChatFormatting.BLUE));
        EvoItem.tail(node, lines, EvoEffects.describe(node));
    }
}
