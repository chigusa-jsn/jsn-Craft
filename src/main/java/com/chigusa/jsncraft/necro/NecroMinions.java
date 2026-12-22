package com.chigusa.jsncraft.necro;

import com.chigusa.jsncraft.beast.PetCommon;
import com.chigusa.jsncraft.job.JobService;
import com.chigusa.jsncraft.job.JobType;
import com.chigusa.jsncraft.secret.Secrets;
import com.chigusa.jsncraft.skill.SkillDefinition;
import com.chigusa.jsncraft.skill.SkillService;
import com.chigusa.jsncraft.stat.ModAttributes;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.Comparator;
import java.util.List;

/**
 * ネクロマンサーのしもべに共通のしくみ。主人の印は獣使いの相棒と同じ（PetCommon の jsn_pet_owner）なので、
 * 「主人・ほかのプレイヤー・相棒には当たらない」「倒した手柄は主人のもの」はそのまま効く。
 * 種類（kind）は necro_skeleton / necro_archer / necro_wraith / necro_knight / necro_dragon / necro_horde。
 * しもべは保存されない（ログアウト・時間切れ・ネクロマンサーをやめると土に還る）。
 */
public final class NecroMinions {

    public static final String UNTIL = "jsn_necro_until", REVIVED = "jsn_necro_revived", SOULED = "jsn_necro_souled";
    public static final DustParticleOptions SOUL = new DustParticleOptions(new Vector3f(0.45F, 0.95F, 0.85F), 1.1F);
    public static final DustParticleOptions VIOLET = new DustParticleOptions(new Vector3f(0.55F, 0.25F, 0.85F), 1.3F);
    public static final int SOUL_MAX = 10;

    /** ネクロマンサーの腕（ネクロマンサーに就いているときのレベル。ほかの職業なら 0） */
    public static int level(ServerPlayer p) {
        ResourceLocation c = JobService.data(p).getJob(JobType.COMBAT);
        if (c == null || !c.equals(Secrets.NECROMANCER)) return 0;
        return JobService.data(p).level(c);
    }

    public static boolean isMinion(Entity e) {
        return PetCommon.isPet(e) && PetCommon.kind(e).startsWith("necro_");
    }

    /** そのしもべが場所をいくつ使うか（冥府の門の群れは数えない） */
    public static int slots(String kind) {
        return switch (kind) {
            case "necro_knight" -> 2;
            case "necro_dragon" -> 3;
            case "necro_horde" -> 0;
            default -> 1;
        };
    }

    /** しもべの上限（不死王の覚醒中は倍） */
    public static int cap(ServerPlayer p) {
        return NecroSkills.lich(p) ? 12 : 6;
    }

    public static List<Mob> minions(ServerPlayer p) {
        return PetCommon.petsOf(p, "").stream().filter(NecroMinions::isMinion).toList();
    }

    /** その世界にいる、その人のしもべ（主人がもう別の世界にいても探せる） */
    public static List<Mob> minionsIn(ServerLevel level, java.util.UUID owner) {
        List<Mob> out = new java.util.ArrayList<>();
        for (Entity e : level.getAllEntities())
            if (e instanceof Mob m && m.isAlive() && isMinion(m) && owner.equals(PetCommon.ownerId(m))) out.add(m);
        return out;
    }

    public static int used(ServerPlayer p) {
        int n = 0;
        for (Mob m : minions(p)) n += slots(PetCommon.kind(m));
        return n;
    }

    /** need 個ぶんの場所をあける（古いしもべから土に還す） */
    public static void makeRoom(ServerPlayer p, int need) {
        List<Mob> list = minions(p).stream().filter(m -> slots(PetCommon.kind(m)) > 0)
                .sorted(Comparator.comparingInt((Mob m) -> -m.tickCount)).toList();
        int used = used(p);
        for (Mob m : list) {
            if (used + need <= cap(p)) break;
            used -= slots(PetCommon.kind(m));
            crumble(m);
        }
    }

    /** 時間切れか */
    public static boolean expired(Entity e) {
        long until = e.getPersistentData().getLong(UNTIL);
        return until > 0 && e.level().getGameTime() > until;
    }

    /** 呼び出したときの強さ：ネクロマンサーの腕・主人の体力（最大2倍まで）・スキルと魔法のダメージ・魂の分 */
    public static void applyStats(Mob m, ServerPlayer p, double baseHp, double baseDmg, double mult) {
        int lv = level(p);
        double hp = baseHp * (1 + 0.03 * lv) * Math.min(2.0, Math.max(1.0, p.getMaxHealth() / 20.0)) * mult;
        double dmg = baseDmg * (1 + 0.025 * lv) * (1 + p.getAttributeValue(ModAttributes.SKILL_DAMAGE) + p.getAttributeValue(ModAttributes.MAGIC_POWER)) * mult;
        var h = m.getAttribute(Attributes.MAX_HEALTH);
        if (h != null) h.setBaseValue(hp);
        var d = m.getAttribute(Attributes.ATTACK_DAMAGE);
        if (d != null) d.setBaseValue(dmg);
        m.setHealth(m.getMaxHealth());
    }

    /** 毎秒：主人がいない・時間切れ・ネクロマンサーをやめた → 土に還る。ときどき魂の光 */
    public static void tick(Mob m) {
        if (m.level().isClientSide || m.tickCount % 20 != 0 || !isMinion(m)) return;
        ServerPlayer o = PetCommon.owner(m);
        if (o == null || level(o) <= 0 || !o.isAlive() || expired(m)) {
            crumble(m);
            return;
        }
        if (m.getRandom().nextInt(3) == 0)
            ((ServerLevel) m.level()).sendParticles(SOUL, m.getX(), m.getY() + m.getBbHeight() * 0.7, m.getZ(), 2, 0.2, 0.3, 0.2, 0);
    }

    /** 土に還る（骨と魂の粒） */
    public static void crumble(Entity m) {
        if (m.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.SOUL, m.getX(), m.getY() + 0.6, m.getZ(), 8, 0.3, 0.5, 0.3, 0.02);
            level.sendParticles(ParticleTypes.ASH, m.getX(), m.getY() + 0.5, m.getZ(), 20, 0.3, 0.6, 0.3, 0.02);
        }
        m.discard();
    }

    // ---------------- 魂 ----------------

    public static int souls(ServerPlayer p) {
        return Secrets.data(p).souls;
    }

    /** 魂をためる（魂の器を覚えているときだけ） */
    public static void addSouls(ServerPlayer p, int n) {
        if (SkillService.passive(p, "necro_soul_vessel") == null) return;
        var d = Secrets.data(p);
        int before = d.souls;
        d.souls = Math.min(SOUL_MAX, d.souls + n);
        if (d.souls != before) showSouls(p);
    }

    /** 魂を使う。使えたら true（不死王の覚醒中は減らない） */
    public static boolean useSouls(ServerPlayer p, int n) {
        var d = Secrets.data(p);
        if (d.souls < n) return false;
        if (!NecroSkills.lich(p)) d.souls -= n;
        showSouls(p);
        return true;
    }

    public static void showSouls(ServerPlayer p) {
        int n = souls(p);
        StringBuilder b = new StringBuilder("魂 ");
        for (int i = 0; i < SOUL_MAX; i++) b.append(i < n ? "●" : "○");
        p.displayClientMessage(Component.literal(b.toString()).withStyle(ChatFormatting.DARK_AQUA), true);
    }

    /** 魂を使って呼ぶときの強さ（魂の器：魂を2つ使うと +30%） */
    public static double soulMult(ServerPlayer p) {
        SkillDefinition v = SkillService.passive(p, "necro_soul_vessel");
        if (v == null || !useSouls(p, 2)) return 1.0;
        p.serverLevel().sendParticles(ParticleTypes.SOUL, p.getX(), p.getY() + 1.2, p.getZ(), 10, 0.4, 0.4, 0.4, 0.03);
        return 1.0 + v.power();
    }

    /** 主人のそばで呼び出す位置 */
    public static Vec3 spot(ServerPlayer p, int i, int n, boolean flying) {
        double ang = Math.PI * 2 * i / Math.max(1, n) + p.getRandom().nextDouble() * 0.5;
        return p.position().add(Math.cos(ang) * 1.8, flying ? 1.4 : 0.1, Math.sin(ang) * 1.8);
    }

    /** しもべが狙う敵を、主人の敵に限る */
    public static boolean enemyOf(ServerPlayer owner, LivingEntity e) {
        return PetCommon.hostileTo(owner, e);
    }

    private NecroMinions() {}
}
