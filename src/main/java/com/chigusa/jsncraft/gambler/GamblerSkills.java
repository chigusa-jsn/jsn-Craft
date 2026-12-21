package com.chigusa.jsncraft.gambler;

import com.chigusa.jsncraft.casino.VideoPoker;
import com.chigusa.jsncraft.magic.MageSpells;
import com.chigusa.jsncraft.skill.SkillDefinition;
import com.chigusa.jsncraft.skill.SkillEffects;
import com.chigusa.jsncraft.vfx.Vfx;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.List;

/**
 * ギャンブラー（賽振りの博徒・天運の大勝負師）の技。勝負札（カード）を持って使う。
 * どの技も「運」で強さがゆれる。結果は画面の上に出す。
 */
public final class GamblerSkills {

    static final DustParticleOptions GOLD = new DustParticleOptions(new Vector3f(1.0F, 0.82F, 0.25F), 1.3F),
            RED = new DustParticleOptions(new Vector3f(0.95F, 0.15F, 0.2F), 1.2F),
            BLACK = new DustParticleOptions(new Vector3f(0.12F, 0.1F, 0.15F), 1.2F),
            WHITE = new DustParticleOptions(new Vector3f(1.0F, 1.0F, 1.0F), 1.0F);
    /** 一時的な効果の名前（persistentData） */
    public static final String COIN_UNTIL = "jsn_gamble_coin", ALLIN_UNTIL = "jsn_gamble_allin", ALLIN_POW = "jsn_gamble_allin_pow",
            DOUBLE_UNTIL = "jsn_gamble_double", HOUSE_UNTIL = "jsn_gamble_house", HOUSE_POW = "jsn_gamble_house_pow";

    /** 技ごとのカジノチップの代金（スマホのチップから先に払う。足りなければ持ち物のチップ） */
    public static final java.util.Map<String, Integer> CHIP_COST = java.util.Map.ofEntries(
            java.util.Map.entry("gamble_card_throw", 1), java.util.Map.entry("gamble_lucky_punch", 2),
            java.util.Map.entry("gamble_coin_toss", 3), java.util.Map.entry("gamble_dice_shot", 3),
            java.util.Map.entry("gamble_double_up", 5), java.util.Map.entry("gamble_chip_guard", 5),
            java.util.Map.entry("gamble_roulette", 10), java.util.Map.entry("gamble_poker_hand", 10),
            java.util.Map.entry("gamble_all_in", 10), java.util.Map.entry("gamble_slot_burst", 15),
            java.util.Map.entry("gamble_fate_dice", 15), java.util.Map.entry("gamble_house_rules", 20),
            java.util.Map.entry("gamble_jackpot_rain", 25), java.util.Map.entry("gamble_royal_flush", 50),
            java.util.Map.entry("gamble_seven_heaven", 100), java.util.Map.entry("gamble_dash", 0));

    public static boolean cast(ServerPlayer p, SkillDefinition s) {
        int cost = CHIP_COST.getOrDefault(s.effect(), 0);
        if (cost > 0 && !p.isCreative()) {
            if (!com.chigusa.jsncraft.casino.Chips.take(p, cost)) {
                p.displayClientMessage(Component.literal("§cカジノチップが " + cost + " 枚いるよ（スマホか持ち物に）"), true);
                return false;
            }
        }
        boolean ok = castInner(p, s);
        if (!ok && cost > 0 && !p.isCreative()) refund(p, cost);   // 使えなかったら返す
        return ok;
    }

    private static void refund(ServerPlayer p, long n) {
        var bank = com.chigusa.jsncraft.casino.ChipBank.get(p.server);
        bank.set(p.getUUID(), bank.balance(p.getUUID()) + n);
    }

    /** かけたチップが戻ってくる（スマホへ） */
    static void cashback(ServerPlayer p, String effect, double rate) {
        if (p.isCreative()) return;
        long back = Math.round(CHIP_COST.getOrDefault(effect, 0) * rate);
        if (back <= 0) return;
        refund(p, back);
        p.displayClientMessage(Component.literal("§6チップ +" + back + " 枚 戻ってきた"), false);
    }

    private static boolean castInner(ServerPlayer p, SkillDefinition s) {
        return switch (s.effect()) {
            case "gamble_card_throw" -> cardThrow(p, s);
            case "gamble_coin_toss" -> coinToss(p, s);
            case "gamble_dice_shot" -> diceShot(p, s);
            case "gamble_chip_guard" -> chipGuard(p, s);
            case "gamble_roulette" -> roulette(p, s);
            case "gamble_double_up" -> doubleUp(p, s);
            case "gamble_poker_hand" -> pokerHand(p, s, false);
            case "gamble_all_in" -> allIn(p, s);
            case "gamble_slot_burst" -> slotBurst(p, s);
            case "gamble_jackpot_rain" -> jackpotRain(p, s);
            case "gamble_fate_dice" -> fateDice(p, s);
            case "gamble_house_rules" -> houseRules(p, s);
            case "gamble_royal_flush" -> pokerHand(p, s, true);
            case "gamble_seven_heaven" -> sevenHeaven(p, s);
            case "gamble_lucky_punch" -> luckyPunch(p, s);
            case "gamble_dash" -> dash(p, s);
            default -> false;
        };
    }

    /** 画面の上の演出を本人に送る */
    public static void fx(ServerPlayer p, int kind, int... v) {
        java.util.List<Integer> list = new java.util.ArrayList<>();
        for (int x : v) list.add(x);
        net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(p, new com.chigusa.jsncraft.network.GamblerFxPayload(kind, list));
    }

    /** 技の名前でアクションバーを上書きしない（結果はあとで出す） */
    static void markSaid(ServerPlayer p) {
        p.getPersistentData().putLong(com.chigusa.jsncraft.skill.SkillService.SAID_KEY, p.level().getGameTime());
    }

    static float atk(ServerPlayer p) {
        return (float) p.getAttributeValue(Attributes.ATTACK_DAMAGE);
    }

    static void say(ServerPlayer p, String msg) {
        p.displayClientMessage(Component.literal(msg), true);
        p.getPersistentData().putLong(com.chigusa.jsncraft.skill.SkillService.SAID_KEY, p.level().getGameTime());
    }

    static List<LivingEntity> enemiesAround(ServerPlayer p, Vec3 c, double r) {
        return p.level().getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(r), e -> SkillEffects.isEnemy(p, e) && e.position().distanceTo(c) <= r);
    }

    static void burst(ServerLevel level, Vec3 c, DustParticleOptions dust, int n, double spread) {
        level.sendParticles(dust, c.x, c.y, c.z, n, spread, spread * 0.6, spread, 0.02);
    }

    // ================= カード投げ：扇形に3枚 =================
    private static boolean cardThrow(ServerPlayer p, SkillDefinition s) {
        ServerLevel level = p.serverLevel();
        Vec3 look = p.getLookAngle();
        int n = 3 + Math.max(0, s.amplifier());
        float dmg = atk(p) * (float) s.power();
        for (int i = 0; i < n; i++) {
            double yaw = Math.toRadians((i - (n - 1) / 2.0) * 9);
            Vec3 dir = new Vec3(look.x * Math.cos(yaw) - look.z * Math.sin(yaw), look.y, look.x * Math.sin(yaw) + look.z * Math.cos(yaw)).normalize();
            DustParticleOptions col = i % 2 == 0 ? RED : BLACK;
            MageSpells.shoot(p, p.getEyePosition().add(dir.scale(0.6)).add(0, -0.15, 0), dir.scale(1.4), (int) (s.radius() / 1.4) + 1, 0, 0.05, col,
                    e -> {
                        SkillEffects.hit(p, e, dmg);
                        level.sendParticles(ParticleTypes.CRIT, e.getX(), e.getY(0.6), e.getZ(), 6, 0.2, 0.2, 0.2, 0.2);
                    }, end -> {});
        }
        level.playSound(null, p.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0F, 1.8F);
        level.playSound(null, p.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.6F, 1.7F);
        return true;
    }

    // ================= コイントス：表なら攻撃アップ、裏なら回復 =================
    private static boolean coinToss(ServerPlayer p, SkillDefinition s) {
        ServerLevel level = p.serverLevel();
        boolean heads = luckyRoll(p, 0.5);
        fx(p, com.chigusa.jsncraft.network.GamblerFxPayload.COIN, heads ? 1 : 0);
        Vec3 c = p.position().add(0, 2.2, 0);
        burst(level, c, GOLD, 16, 0.2);
        level.playSound(null, p.blockPosition(), SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 1.0F, 2.0F);
        if (heads) {
            p.getPersistentData().putLong(COIN_UNTIL, level.getGameTime() + Math.round(s.duration() * 20));
            p.getPersistentData().putDouble(COIN_UNTIL + "_pow", s.power());
            say(p, "§6§l表！ §fしばらく攻撃 +" + Math.round(s.power() * 100) + "%");
            level.playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6F, 1.6F);
        } else {
            p.heal((float) s.bonus());
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, (int) (s.duration() * 20), 1));
            say(p, "§b§l裏！ §f体力 +" + (int) s.bonus() + "・足が速くなる");
            level.sendParticles(ParticleTypes.HEART, p.getX(), p.getY(1.2), p.getZ(), 4, 0.4, 0.3, 0.4, 0);
        }
        return true;
    }

    // ================= 緊急ダッシュ：スタミナを大量に使って、一瞬で前へ駆け抜ける（その間は無敵） =================
    public static final String DASH_UNTIL = "jsn_gamble_dash";

    public static boolean dash(ServerPlayer p, SkillDefinition s) {
        Vec3 look = p.getLookAngle().multiply(1, 0, 1);
        if (look.lengthSqr() < 1e-4) look = Vec3.directionFromRotation(0, p.getYRot());
        Vec3 dir = look.normalize();
        double speed = 1.6 + s.power() * 0.4;
        p.setDeltaMovement(dir.x * speed, Math.max(0.15, p.getDeltaMovement().y), dir.z * speed);
        p.hurtMarked = true;
        p.getPersistentData().putLong(DASH_UNTIL, p.level().getGameTime() + Math.max(6, Math.round(s.duration() * 20)));
        p.fallDistance = 0;
        ServerLevel level = p.serverLevel();
        level.sendParticles(ParticleTypes.CLOUD, p.getX(), p.getY() + 0.3, p.getZ(), 12, 0.3, 0.1, 0.3, 0.05);
        level.playSound(null, p.blockPosition(), SoundEvents.BREEZE_JUMP, SoundSource.PLAYERS, 1.0F, 1.3F);
        return true;
    }

    /** 緊急ダッシュの最中か（ダメージを受けない） */
    public static boolean dashing(net.minecraft.world.entity.player.Player p) {
        return p.getPersistentData().getLong(DASH_UNTIL) > p.level().getGameTime();
    }

    /** 運のよさ（幸運）で少し当たりやすくなる */
    static boolean luckyRoll(ServerPlayer p, double base) {
        double luck = p.getAttributeValue(Attributes.LUCK);
        // 運1につき +1.5%（前は +3%）。どんなに運が高くても 60% まで
        return p.getRandom().nextDouble() < Math.min(0.6, base + luck * 0.015);
    }

    static int die(ServerPlayer p) {
        int a = 1 + p.getRandom().nextInt(6);
        // 幸運が高いと、ふり直して良いほうをとることがある
        if (p.getRandom().nextDouble() < p.getAttributeValue(Attributes.LUCK) * 0.04) a = Math.max(a, 1 + p.getRandom().nextInt(6));
        return a;
    }

    // ================= ダイス撃ち：出た目でダメージ。6なら動けなくする =================
    private static boolean diceShot(ServerPlayer p, SkillDefinition s) {
        LivingEntity t = MageSpells.lookTarget(p, s.radius());
        if (t == null) return false;
        ServerLevel level = p.serverLevel();
        int d = die(p);
        Vec3 from = p.getEyePosition(), to = t.getBoundingBox().getCenter();
        for (int i = 0; i <= 10; i++) {
            Vec3 q = from.lerp(to, i / 10.0).add(0, Math.sin(i / 10.0 * Math.PI) * 0.5, 0);
            level.sendParticles(WHITE, q.x, q.y, q.z, 1, 0, 0, 0, 0);
        }
        SkillEffects.hit(p, t, atk(p) * (float) s.power() * d);
        level.sendParticles(d == 6 ? GOLD : WHITE, to.x, to.y, to.z, 6 + d * 3, 0.3, 0.3, 0.3, 0.05);
        level.playSound(null, t.blockPosition(), SoundEvents.BAMBOO_WOOD_HIT, SoundSource.PLAYERS, 1.0F, 1.0F + d * 0.1F);
        if (d == 6) {
            t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 6));
            t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 50, 1));
            level.playSound(null, t.blockPosition(), SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1.0F, 1.2F);
        }
        say(p, (d == 6 ? "§6§l" : d == 1 ? "§7" : "§f") + "⚀ " + d + " の目！" + (d == 6 ? " 敵が動けない！" : ""));
        return true;
    }

    // ================= チップの盾：ふった数だけ守りのハート =================
    private static boolean chipGuard(ServerPlayer p, SkillDefinition s) {
        int a = die(p), b = die(p);
        int hearts = a + b;
        p.removeEffect(MobEffects.ABSORPTION);
        p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, (int) (s.duration() * 20), Math.max(0, hearts / 2 - 1 + s.amplifier())));
        ServerLevel level = p.serverLevel();
        for (int i = 0; i < 12; i++) {
            double ang = i * Math.PI / 6;
            level.sendParticles(i % 3 == 0 ? RED : i % 3 == 1 ? GOLD : WHITE, p.getX() + Math.cos(ang) * 0.9, p.getY(0.6), p.getZ() + Math.sin(ang) * 0.9, 2, 0.05, 0.3, 0.05, 0);
        }
        level.playSound(null, p.blockPosition(), SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 1.0F, 1.4F);
        say(p, "§e⚂ " + a + "＋" + b + " ＝ " + hearts + "  §fチップの盾！");
        return true;
    }

    // ================= ルーレット：6つの結果からひとつ =================
    private static boolean roulette(ServerPlayer p, SkillDefinition s) {
        ServerLevel level = p.serverLevel();
        RandomSource r = p.getRandom();
        int n = r.nextInt(37);
        if (n != 0 && luckyRoll(p, 0.0) && r.nextInt(8) == 0) n = 0;
        Vec3 c = p.position();
        double rad = s.radius();
        float dmg = atk(p) * (float) s.power();
        Vfx.ring(level, c, (float) rad, 14, n == 0 ? Vfx.GOLD : isRed(n) ? 0xFF3030 : 0x303030);
        level.playSound(null, p.blockPosition(), SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.PLAYERS, 1.0F, 2.0F);
        if (n == 0) {
            say(p, "§a§l0 ！ 大当たり！ §fまわりに大ダメージ");
            cashback(p, "gamble_roulette", 5.0);
            for (LivingEntity e : enemiesAround(p, c, rad)) SkillEffects.hit(p, e, dmg * 3);
            burst(level, c.add(0, 1, 0), GOLD, 60, rad * 0.5);
            level.playSound(null, p.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0F, 1.2F);
        } else if (isRed(n)) {
            say(p, "§c§l赤の " + n + "！ §fまわりを燃やす");
            for (LivingEntity e : enemiesAround(p, c, rad)) {
                SkillEffects.hit(p, e, dmg);
                e.igniteForSeconds(4);
            }
            burst(level, c.add(0, 1, 0), RED, 40, rad * 0.5);
            level.sendParticles(ParticleTypes.FLAME, c.x, c.y + 0.5, c.z, 30, rad * 0.4, 0.3, rad * 0.4, 0.02);
        } else {
            say(p, "§8§l黒の " + n + "！ §fまわりを弱らせる");
            for (LivingEntity e : enemiesAround(p, c, rad)) {
                SkillEffects.hit(p, e, dmg);
                e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 1));
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 1));
            }
            burst(level, c.add(0, 1, 0), BLACK, 40, rad * 0.5);
        }
        if (n != 0 && isRed(n)) cashback(p, "gamble_roulette", 0.3);   // 赤なら少し戻る
        if (n != 0 && n % 2 == 0) {
            p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 100, 0));
            p.displayClientMessage(Component.literal("§f偶数ボーナス：少し力が出る"), false);
        } else if (n % 2 == 1) {
            p.heal(3);
        }
        return true;
    }

    static boolean isRed(int n) {
        return com.chigusa.jsncraft.casino.Roulette.isRed(n);
    }

    // ================= ダブルアップ：次の一撃が 2倍か、半分か =================
    private static boolean doubleUp(ServerPlayer p, SkillDefinition s) {
        p.getPersistentData().putLong(DOUBLE_UNTIL, p.level().getGameTime() + Math.round(s.duration() * 20));
        p.getPersistentData().putDouble(DOUBLE_UNTIL + "_chance", Math.min(0.7, s.chance()));
        burst(p.serverLevel(), p.position().add(0, 1.2, 0), GOLD, 20, 0.4);
        p.level().playSound(null, p.blockPosition(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 1.0F, 1.5F);
        say(p, "§e§lダブルアップ！ §f次の一撃は…？");
        return true;
    }

    // ================= ポーカーハンド：5枚引いて、役で強さが決まる =================
    private static final double[] HAND_POWER = {0.5, 1.0, 1.5, 2.0, 2.5, 3.0, 3.5, 5.0, 7.0, 10.0};

    private static boolean pokerHand(ServerPlayer p, SkillDefinition s, boolean royal) {
        LivingEntity t = MageSpells.lookTarget(p, s.radius() + 8);
        Vec3 c = t != null ? t.position() : p.position().add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(4));
        ServerLevel level = p.serverLevel();
        RandomSource r = p.getRandom();
        int[] hand = new int[5];
        int rank;
        if (royal) {
            int suit = r.nextInt(4);
            hand = new int[]{suit * 13, suit * 13 + 9, suit * 13 + 10, suit * 13 + 11, suit * 13 + 12};
            rank = 9;
        } else {
            java.util.List<Integer> deck = new java.util.ArrayList<>();
            for (int i = 0; i < 52; i++) deck.add(i);
            java.util.Collections.shuffle(deck, new java.util.Random(r.nextLong()));
            for (int i = 0; i < 5; i++) hand[i] = deck.get(i);
            rank = VideoPoker.rank(hand);
            // 幸運：1回だけ引き直しのチャンス
            if (rank < 2 && luckyRoll(p, 0.15)) {
                for (int i = 0; i < 5; i++) hand[i] = deck.get(5 + i);
                rank = Math.max(rank, VideoPoker.rank(hand));
            }
        }
        float dmg = atk(p) * (float) (s.power() * HAND_POWER[rank]);
        double rad = s.radius() * (rank >= 7 ? 1.5 : 1);
        // 画面の上でカードが1枚ずつめくれて、役が出たら当たる
        fx(p, com.chigusa.jsncraft.network.GamblerFxPayload.POKER, hand[0], hand[1], hand[2], hand[3], hand[4], rank);
        markSaid(p);
        int[] fh = hand;
        int fr = rank;
        SkillEffects.later(p, 16, () -> {
        if (!p.isAlive() || p.isRemoved()) return;
        int[] hand2 = fh;
        int rank2 = fr;
        for (LivingEntity e : enemiesAround(p, c, rad)) SkillEffects.hit(p, e, dmg);
        // 見た目：カードが5枚まわる
        for (int i = 0; i < 5; i++) {
            double a = i * Math.PI * 2 / 5;
            Vec3 q = c.add(Math.cos(a) * 1.5, 1.5, Math.sin(a) * 1.5);
            level.sendParticles(hand2[i] / 13 == 1 || hand2[i] / 13 == 2 ? RED : BLACK, q.x, q.y, q.z, 8, 0.1, 0.2, 0.05, 0);
            level.sendParticles(WHITE, q.x, q.y, q.z, 4, 0.12, 0.2, 0.05, 0);
        }
        if (rank2 >= 4) {
            Vfx.magicCircle(level, c, (float) rad, 20, Vfx.GOLD);
            level.sendParticles(ParticleTypes.FIREWORK, c.x, c.y + 1, c.z, 40 + rank2 * 10, rad * 0.4, 1, rad * 0.4, 0.1);
        }
        level.playSound(null, BlockPosOf(c), rank2 >= 7 ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE : SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0F, 1.2F);
        if (rank2 >= 2) level.playSound(null, BlockPosOf(c), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.4F + rank2 * 0.05F, 1.4F);
        p.displayClientMessage(Component.literal(handText(hand2) + "  §6§l" + VideoPoker.NAMES[rank2] + (rank2 == 0 ? "" : "！")), true);
        });
        return true;
    }

    static net.minecraft.core.BlockPos BlockPosOf(Vec3 v) {
        return net.minecraft.core.BlockPos.containing(v);
    }

    static String handText(int[] hand) {
        String[] R = {"A", "2", "3", "4", "5", "6", "7", "8", "9", "10", "J", "Q", "K"}, S = {"♠", "♥", "♦", "♣"};
        StringBuilder sb = new StringBuilder();
        for (int c : hand) sb.append(c / 13 == 1 || c / 13 == 2 ? "§c" : "§f").append(S[c / 13]).append(R[c % 13]).append(" ");
        return sb.toString().trim();
    }

    // ================= オールイン：体力を賭けて、しばらく大きく強くなる =================
    private static boolean allIn(ServerPlayer p, SkillDefinition s) {
        float cost = p.getHealth() * (float) s.chance();
        if (p.getHealth() - cost < 1) cost = Math.max(0, p.getHealth() - 1);
        p.setHealth(p.getHealth() - cost);
        p.getPersistentData().putLong(ALLIN_UNTIL, p.level().getGameTime() + Math.round(s.duration() * 20));
        p.getPersistentData().putDouble(ALLIN_POW, s.power());
        ServerLevel level = p.serverLevel();
        burst(level, p.position().add(0, 1, 0), RED, 40, 0.6);
        level.sendParticles(ParticleTypes.ANGRY_VILLAGER, p.getX(), p.getY(1.8), p.getZ(), 3, 0.3, 0.1, 0.3, 0);
        level.playSound(null, p.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 0.3F, 1.8F);
        say(p, "§c§lオールイン！ §f" + Math.round(s.duration()) + "秒、ダメージ +" + Math.round(s.power() * 100) + "%");
        return true;
    }

    // ================= スロットバースト：3つそろえば大爆発 =================
    private static final String[] SLOT = {"§c7", "§bダイヤ", "§aエメ", "§6金", "§dベリー"};

    private static boolean slotBurst(ServerPlayer p, SkillDefinition s) {
        RandomSource r = p.getRandom();
        int a = r.nextInt(5), b = r.nextInt(5), c = r.nextInt(5);
        if (a != b && luckyRoll(p, 0.1)) b = a;
        if (b != c && a == b && luckyRoll(p, 0.1)) c = a;
        double mult = a == b && b == c ? (a == 0 ? 7 : 4) : a == b || b == c || a == c ? 2 : 1;
        LivingEntity t = MageSpells.lookTarget(p, 16);
        Vec3 at0 = t != null ? t.position() : p.position();
        ServerLevel level = p.serverLevel();
        double rad = s.radius() * (mult >= 4 ? 1.5 : 1);
        // 画面の上でリールが回って、止まったら爆発（リーチなら少しじらす）
        fx(p, com.chigusa.jsncraft.network.GamblerFxPayload.SLOT, a, b, c);
        markSaid(p);
        int fa = a, fb = b, fc = c;
        SkillEffects.later(p, a == b ? 26 : 14, () -> {
        if (!p.isAlive() || p.isRemoved()) return;
        Vec3 at = t != null && t.isAlive() ? t.position() : at0;
        for (LivingEntity e : enemiesAround(p, at, rad)) SkillEffects.hit(p, e, atk(p) * (float) (s.power() * mult));
        level.sendParticles(mult >= 4 ? ParticleTypes.EXPLOSION_EMITTER : ParticleTypes.EXPLOSION, at.x, at.y + 0.5, at.z, mult >= 4 ? 1 : 3, rad * 0.3, 0.2, rad * 0.3, 0);
        burst(level, at.add(0, 1, 0), GOLD, (int) (20 * mult), rad * 0.4);
        level.playSound(null, BlockPosOf(at), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.7F, 1.2F);
        if (mult >= 4) level.playSound(null, p.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0F, 1.0F);
        p.displayClientMessage(Component.literal("§f[ " + SLOT[fa] + " §f| " + SLOT[fb] + " §f| " + SLOT[fc] + " §f]  " + (mult >= 7 ? "§c§l777！！" : mult >= 4 ? "§6§lそろった！" : mult >= 2 ? "§eおしい！" : "§7…")), true);
        cashback(p, "gamble_slot_burst", mult >= 7 ? 5.0 : mult >= 4 ? 2.0 : mult >= 2 ? 0.5 : 0);
        });
        return true;
    }

    // ================= ジャックポット：金貨の雨 =================
    private static boolean jackpotRain(ServerPlayer p, SkillDefinition s) {
        LivingEntity t = MageSpells.lookTarget(p, 20);
        Vec3 at = t != null ? t.position() : p.position().add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(5));
        ServerLevel level = p.serverLevel();
        float dmg = atk(p) * (float) s.power();
        int times = (int) Math.max(1, s.duration() * 4);
        say(p, "§6§l★ ジャックポット！ ★");
        fx(p, com.chigusa.jsncraft.network.GamblerFxPayload.JACKPOT);
        level.playSound(null, BlockPosOf(at), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0F, 1.4F);
        MageSpells.repeat(p, 5, times, k -> {
            level.sendParticles(GOLD, at.x, at.y + 5, at.z, 40, s.radius() * 0.5, 0.5, s.radius() * 0.5, 0);
            level.sendParticles(ParticleTypes.WAX_ON, at.x, at.y + 3, at.z, 20, s.radius() * 0.5, 1.5, s.radius() * 0.5, 0);
            for (LivingEntity e : enemiesAround(p, at, s.radius())) SkillEffects.hit(p, e, dmg);
            level.playSound(null, BlockPosOf(at), SoundEvents.CHAIN_HIT, SoundSource.PLAYERS, 0.7F, 1.6F + (k % 3) * 0.1F);
        });
        return true;
    }

    // ================= 運命の賽：2つ振って合計。ゾロ目ならもう一回 =================
    private static boolean fateDice(ServerPlayer p, SkillDefinition s) {
        LivingEntity t = MageSpells.lookTarget(p, s.radius());
        if (t == null) return false;
        ServerLevel level = p.serverLevel();
        StringBuilder text = new StringBuilder("§d運命の賽：");
        int total = 0;
        java.util.List<Integer> rolls = new java.util.ArrayList<>();
        for (int round = 0; round < 4; round++) {
            int a = die(p), b = die(p);
            rolls.add(a);
            rolls.add(b);
            total += a + b;
            text.append("§f[").append(a).append("・").append(b).append("] ");
            if (a != b) break;
            text.append("§6ゾロ目！ ");
        }
        int sum = total;
        fx(p, com.chigusa.jsncraft.network.GamblerFxPayload.DICE, rolls.stream().mapToInt(Integer::intValue).toArray());
        MageSpells.repeat(p, 4, 3, k -> {
            if (!t.isAlive()) return;
            SkillEffects.hit(p, t, atk(p) * (float) s.power() * sum / 3F);
            Vec3 c = t.getBoundingBox().getCenter();
            level.sendParticles(WHITE, c.x, c.y, c.z, 10, 0.3, 0.3, 0.3, 0.05);
            level.sendParticles(ParticleTypes.CRIT, c.x, c.y, c.z, 10, 0.3, 0.3, 0.3, 0.3);
            level.playSound(null, t.blockPosition(), SoundEvents.BAMBOO_WOOD_HIT, SoundSource.PLAYERS, 1.0F, 0.8F + k * 0.2F);
        });
        say(p, text.append("§e合計 ").append(sum).toString());
        return true;
    }

    // ================= 胴元の掟：まわりの敵は弱く、もろくなる =================
    private static boolean houseRules(ServerPlayer p, SkillDefinition s) {
        p.getPersistentData().putLong(HOUSE_UNTIL, p.level().getGameTime() + Math.round(s.duration() * 20));
        p.getPersistentData().putDouble(HOUSE_POW, s.power());
        p.getPersistentData().putDouble(HOUSE_POW + "_r", s.radius());
        ServerLevel level = p.serverLevel();
        Vfx.magicCircle(level, p.position(), (float) s.radius(), (int) (s.duration() * 20), Vfx.GOLD);
        level.playSound(null, p.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.8F, 1.6F);
        say(p, "§6§l胴元の掟 §f… この場はわたしの賭場だ");
        return true;
    }

    // ================= 奥義 セブンス・ヘヴン：7本の光の柱 =================
    private static boolean sevenHeaven(ServerPlayer p, SkillDefinition s) {
        ServerLevel level = p.serverLevel();
        Vec3 c = p.position();
        float dmg = atk(p) * (float) s.power();
        say(p, "§6§l7 7 7  セブンス・ヘヴン！");
        fx(p, com.chigusa.jsncraft.network.GamblerFxPayload.SEVEN);
        level.playSound(null, p.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0F, 0.8F);
        MageSpells.repeat(p, 4, 7, k -> {
            double a = k * Math.PI * 2 / 7;
            Vec3 q = c.add(Math.cos(a) * s.radius() * 0.6, 0, Math.sin(a) * s.radius() * 0.6);
            for (int y = 0; y < 10; y++) level.sendParticles(y % 2 == 0 ? GOLD : WHITE, q.x, q.y + y * 0.5, q.z, 4, 0.15, 0.2, 0.15, 0);
            level.sendParticles(ParticleTypes.END_ROD, q.x, q.y + 2, q.z, 12, 0.2, 2, 0.2, 0.02);
            for (LivingEntity e : enemiesAround(p, q, 3.0)) SkillEffects.hit(p, e, dmg);
            level.playSound(null, BlockPosOf(q), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 1.0F, 0.6F + k * 0.15F);
            if (k == 6) {
                for (LivingEntity e : enemiesAround(p, c, s.radius())) SkillEffects.hit(p, e, dmg * 2);
                level.sendParticles(ParticleTypes.FIREWORK, c.x, c.y + 2, c.z, 120, s.radius() * 0.4, 1.5, s.radius() * 0.4, 0.15);
            }
        });
        return true;
    }

    // ================= ラッキーパンチ：1%で一撃必殺 =================
    private static boolean luckyPunch(ServerPlayer p, SkillDefinition s) {
        LivingEntity t = MageSpells.lookTarget(p, s.radius());
        if (t == null) return false;
        ServerLevel level = p.serverLevel();
        // 運（幸運）1 につき +0.2%、最大 5%
        double chance = Math.min(0.05, s.chance() + p.getAttributeValue(Attributes.LUCK) * 0.002);
        Vec3 c = t.getBoundingBox().getCenter();
        if (p.getRandom().nextDouble() < chance) {
            boolean boss = t.getType().is(net.neoforged.neoforge.common.Tags.EntityTypes.BOSSES) || t.getMaxHealth() > 200;
            level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, c.x, c.y, c.z, 80, 0.5, 0.8, 0.5, 0.5);
            level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, c.x, c.y, c.z, 1, 0, 0, 0, 0);
            burst(level, c, GOLD, 60, 0.8);
            level.playSound(null, t.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0F, 1.0F);
            level.playSound(null, t.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.0F, 0.8F);
            String name = t.getName().getString();
            if (boss) {
                // ボスは即死しない：のこり体力の4分の1をけずる
                SkillEffects.hit(p, t, Math.max(atk(p) * 5, t.getHealth() * 0.25F));
                say(p, "§6§lラッキーパンチ！ §fボスには効きにくい…でも大ダメージ！");
            } else {
                t.invulnerableTime = 0;
                t.hurt(p.damageSources().playerAttack(p), Float.MAX_VALUE);
                if (t.isAlive()) t.kill();
                say(p, "§c§l★ ラッキーパンチ！！ 一撃必殺！ ★");
                p.server.getPlayerList().broadcastSystemMessage(Component.literal("§6" + p.getName().getString() + " のラッキーパンチ！ " + name + " を一撃でたおした！"), false);
            }
        } else {
            SkillEffects.hit(p, t, atk(p) * (float) s.power());
            level.sendParticles(ParticleTypes.CRIT, c.x, c.y, c.z, 10, 0.3, 0.3, 0.3, 0.2);
            level.playSound(null, t.blockPosition(), SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.PLAYERS, 1.0F, 1.2F);
            say(p, "§7ラッキーパンチ… §8（一撃必殺 " + String.format("%.1f", chance * 100) + "%）");
        }
        return true;
    }

    private GamblerSkills() {}
}
