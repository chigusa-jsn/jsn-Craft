package com.chigusa.jsncraft.weapon.evo;

import com.chigusa.jsncraft.combat.Affinity;
import com.chigusa.jsncraft.magic.MageSpells.Elem;
import com.chigusa.jsncraft.secret.SecretSyncPayload;
import com.chigusa.jsncraft.secret.Secrets;
import com.chigusa.jsncraft.weapon.JobSwordItem;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * ネクロマンサー（かくし職業）の大鎌。重くて遅いが、持つとスキルのダメージと最大マナが上がる。
 * 解放していない人の画面では「？？？の大鎌」としか見えず、振っても弱く、進化台でも進化できない。
 */
public class EvoScytheItem extends JobSwordItem implements Affinity.Elemental, EvoItem {
    private final EvoTree.Node node;

    public EvoScytheItem(EvoTree.Node n) {
        super(spec(n));
        this.node = n;
    }

    public static Spec spec(EvoTree.Node n) {
        int t = n.tier();
        int dmg = new int[]{0, 7, 8, 9, 10, 11, 12, 13}[t];
        if (n.gou()) dmg += 1;
        if (n.kind() == EvoTree.Kind.MU && t >= 5) dmg -= 1;
        if (n.kind() == EvoTree.Kind.KIWAMI) dmg += 1;
        float speed = 1.1F + 0.02F * (t - 1) + (n.kind() == EvoTree.Kind.START ? 0F : n.gou() ? -0.1F : 0.25F);
        return new Spec(t, n.id(), n.name(), n.uses(), dmg, speed, n.skill() + 0.03, n.rarity(), t >= 4);
    }

    /** 持ったときの最大マナ（しもべを呼ぶのにマナを使うので） */
    public static int mana(EvoTree.Node n) {
        return 10 + 5 * n.tier();
    }

    @Override
    public EvoTree.Node node() {
        return node;
    }

    @Override
    public Elem element(ItemStack stack) {
        return node.elem();
    }

    /** いま見ている画面の人が、ネクロマンサーを解放していないか（クライアントでだけ「？？？」にする） */
    private static boolean hiddenHere() {
        if (!net.neoforged.fml.util.thread.EffectiveSide.get().isClient()) return false;
        return !SecretSyncPayload.client.contains(Secrets.NECROMANCER.toString());
    }

    @Override
    public Component getName(ItemStack stack) {
        if (hiddenHere()) return Component.literal("？？？の大鎌");
        return super.getName(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
        if (hiddenHere()) {
            lines.add(Component.literal("…何かの声が聞こえる気がする").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC));
            return;
        }
        lines.add(EvoItem.head("ネクロマンサーの大鎌", node));
        lines.add(Component.literal("持つとスキルのダメージ +" + Math.round(spec().skill() * 100) + "%・最大マナ +" + mana(node)).withStyle(ChatFormatting.BLUE));
        if (node.crit() > 0) lines.add(Component.literal("会心率 +" + Math.round(node.crit() * 100) + "%").withStyle(ChatFormatting.BLUE));
        if (node.kind() == EvoTree.Kind.START) {
            lines.add(Component.literal("進化台で次の大鎌へ（魔紋と強化はそのまま）").withStyle(ChatFormatting.DARK_GRAY));
            return;
        }
        EvoItem.tail(node, lines, EvoEffects.describe(node));
    }
}
