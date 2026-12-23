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

    /** 鎖鎌（迅の道）か */
    public static boolean chain(EvoTree.Node n) {
        return n.kind() != EvoTree.Kind.START && !n.gou();
    }

    /** 届く距離の上のせ：大鎌 +0.5、鎖鎌 +1.5 */
    public static double reach(EvoTree.Node n) {
        return chain(n) ? 1.5 : 0.5;
    }

    /** 分銅の届く距離（ブロック） */
    public static double throwRange(EvoTree.Node n) {
        return 9 + n.tier();
    }

    /**
     * 鎖鎌の右クリック：分銅を投げる。当たった敵を手もとへ引きよせる（攻撃力の半分のダメージ）。
     * 重い敵（ボスなど）は動かないので、かわりに自分が敵のそばへ飛びこむ。3秒に1回。解放していない人は使えない。
     */
    @Override
    public net.minecraft.world.InteractionResultHolder<ItemStack> use(net.minecraft.world.level.Level level, net.minecraft.world.entity.player.Player player,
                                                                       net.minecraft.world.InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!chain(node)) return super.use(level, player, hand);
        if (level.isClientSide) return net.minecraft.world.InteractionResultHolder.success(stack);
        if (!(player instanceof net.minecraft.server.level.ServerPlayer sp)) return net.minecraft.world.InteractionResultHolder.pass(stack);
        if (!Secrets.unlocked(sp, Secrets.NECROMANCER)) {
            sp.displayClientMessage(Component.literal("…鎖が重くて、うまく投げられない").withStyle(ChatFormatting.GRAY), true);
            return net.minecraft.world.InteractionResultHolder.fail(stack);
        }
        net.minecraft.server.level.ServerLevel sl = sp.serverLevel();
        double range = throwRange(node);
        net.minecraft.world.entity.LivingEntity t = com.chigusa.jsncraft.magic.MageSpells.lookTarget(sp, range);
        net.minecraft.world.phys.Vec3 from = sp.getEyePosition().add(0, -0.3, 0);
        net.minecraft.world.phys.Vec3 to = t != null ? t.getBoundingBox().getCenter() : from.add(sp.getLookAngle().scale(range));
        // 鎖のあと
        int n = (int) Math.max(4, from.distanceTo(to) * 2.5);
        var dust = new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(0.62F, 0.62F, 0.7F), 0.7F);
        for (int i = 0; i <= n; i++) {
            var q = from.lerp(to, i / (double) n);
            sl.sendParticles(dust, q.x, q.y, q.z, 1, 0, 0, 0, 0);
        }
        sl.playSound(null, sp.blockPosition(), net.minecraft.sounds.SoundEvents.CHAIN_PLACE, net.minecraft.sounds.SoundSource.PLAYERS, 1.2F, 0.7F);
        sp.getCooldowns().addCooldown(this, t != null ? 60 : 20);
        if (t == null) return net.minecraft.world.InteractionResultHolder.consume(stack);
        float dmg = (float) sp.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE) * 0.5F;
        com.chigusa.jsncraft.skill.SkillEffects.hit(sp, t, dmg);
        boolean heavy = t.getMaxHealth() >= 150 || t.getBbWidth() > 2.0F
                || t.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE) >= 0.8;
        net.minecraft.world.phys.Vec3 d = sp.position().subtract(t.position());
        double dist = Math.max(1, d.length());
        if (heavy) {   // 自分が飛びこむ
            net.minecraft.world.phys.Vec3 v = d.normalize().scale(-Math.min(2.2, 0.35 + dist * 0.14)).add(0, 0.35, 0);
            sp.setDeltaMovement(v);
            sp.hurtMarked = true;
            sp.resetFallDistance();
        } else if (t.isAlive()) {   // 手もとへ引きよせる（1.5ブロック手前で止まるくらい）
            net.minecraft.world.phys.Vec3 v = d.normalize().scale(Math.min(2.0, 0.25 + (dist - 1.5) * 0.17)).add(0, 0.3, 0);
            t.setDeltaMovement(v);
            t.hurtMarked = true;
        }
        sl.playSound(null, t.blockPosition(), net.minecraft.sounds.SoundEvents.CHAIN_HIT, net.minecraft.sounds.SoundSource.PLAYERS, 1.2F, 0.8F);
        sl.sendParticles(net.minecraft.core.particles.ParticleTypes.CRIT, to.x, to.y, to.z, 8, 0.2, 0.2, 0.2, 0.2);
        return net.minecraft.world.InteractionResultHolder.consume(stack);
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
        if (chain(node)) {
            lines.add(Component.literal("届く距離 +1.5（鎖でのびる）").withStyle(ChatFormatting.BLUE));
            lines.add(Component.literal("右クリック：分銅を投げて敵を引きよせる（" + (int) throwRange(node) + "ブロック・3秒に1回）").withStyle(ChatFormatting.GOLD));
            lines.add(Component.literal("　重い敵には、自分が飛びこむ").withStyle(ChatFormatting.DARK_GRAY));
        } else if (node.kind() != EvoTree.Kind.START) {
            lines.add(Component.literal("届く距離 +0.5（長い柄）").withStyle(ChatFormatting.BLUE));
        }
        if (node.kind() == EvoTree.Kind.START) {
            lines.add(Component.literal("進化台で次の大鎌へ（魔紋と強化はそのまま）").withStyle(ChatFormatting.DARK_GRAY));
            return;
        }
        EvoItem.tail(node, lines, EvoEffects.describe(node));
    }
}
