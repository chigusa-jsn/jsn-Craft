package com.chigusa.jsncraft.necro;

import com.chigusa.jsncraft.beast.PetCommon;
import com.chigusa.jsncraft.down.Graves;
import com.chigusa.jsncraft.magic.MageSpells;
import com.chigusa.jsncraft.party.PartyManager;
import com.chigusa.jsncraft.secret.SecretData;
import com.chigusa.jsncraft.secret.Secrets;
import com.chigusa.jsncraft.skill.SkillDefinition;
import com.chigusa.jsncraft.skill.SkillEffects;
import com.chigusa.jsncraft.vfx.Circle;
import com.chigusa.jsncraft.vfx.Vfx;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * ネクロマンサーの技（effect が necro_ ではじまるもの）。
 * しもべを呼んで戦わせ、自分は大鎌と呪いで支える。敵を倒すと「魂」がたまり（魂の器）、魂を使って呼んだしもべは強い。
 */
public final class NecroSkills {

    public static final String LICH_UNTIL = "jsn_necro_lich_until", DOOM = "jsn_necro_doom";

    public static boolean cast(ServerPlayer p, SkillDefinition s) {
        return switch (s.effect()) {
            case "necro_skeleton" -> summon(p, s, "necro_skeleton");
            case "necro_archer" -> summon(p, s, "necro_archer");
            case "necro_wraith" -> summon(p, s, "necro_wraith");
            case "necro_knight" -> summon(p, s, "necro_knight");
            case "necro_bone_dragon" -> summon(p, s, "necro_dragon");
            case "necro_reap" -> reap(p, s);
            case "necro_drain" -> drain(p, s);
            case "necro_corpse_blast" -> corpseBlast(p, s);
            case "necro_curse_fog" -> curseFog(p, s);
            case "necro_grave_mark" -> graveMark(p, s);
            case "necro_living_dead" -> livingDead(p, s);
            case "necro_march" -> march(p, s);
            case "necro_grave_revive" -> graveRevive(p, s);
            case "necro_hell_gate" -> hellGate(p, s);
            case "necro_death_sentence" -> deathSentence(p, s);
            case "necro_lich" -> lich(p, s);
            default -> false;
        };
    }

    static float atk(ServerPlayer p) {
        return (float) p.getAttributeValue(Attributes.ATTACK_DAMAGE);
    }

    public static boolean lich(ServerPlayer p) {
        return p.getPersistentData().getLong(LICH_UNTIL) > p.level().getGameTime();
    }

    // ================= しもべを呼ぶ =================

    /** しもべの元の強さ（体力, 攻撃） */
    private static double[] base(String kind) {
        return switch (kind) {
            case "necro_archer" -> new double[]{16, 4};
            case "necro_wraith" -> new double[]{14, 5};
            case "necro_knight" -> new double[]{60, 9};
            case "necro_dragon" -> new double[]{90, 8};
            case "necro_horde" -> new double[]{12, 3};
            default -> new double[]{20, 4};
        };
    }

    static Mob create(ServerLevel level, String kind) {
        return switch (kind) {
            case "necro_wraith" -> ModNecro.WRAITH.get().create(level);
            case "necro_knight" -> ModNecro.KNIGHT.get().create(level);
            case "necro_dragon" -> ModNecro.DRAGON.get().create(level);
            default -> ModNecro.SKELETON.get().create(level);
        };
    }

    private static void equip(Mob m, String kind) {
        switch (kind) {
            case "necro_archer" -> m.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
            case "necro_knight" -> {
                m.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.NETHERITE_SWORD));
                m.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
                var sc = m.getAttribute(Attributes.SCALE);
                if (sc != null) sc.setBaseValue(1.25);
            }
            case "necro_skeleton" -> m.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
            case "necro_horde" -> m.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.STONE_SWORD));
            default -> { }
        }
        for (EquipmentSlot sl : EquipmentSlot.values()) m.setDropChance(sl, 0F);
    }

    /** しもべを1体出す（場所・主人・強さ・寿命） */
    static Mob spawn(ServerPlayer p, String kind, Vec3 at, double mult, int lifeTicks) {
        ServerLevel level = p.serverLevel();
        Mob m = create(level, kind);
        if (m == null) return null;
        if (!level.noCollision(m, m.getType().getDimensions().makeBoundingBox(at))) at = p.position().add(0, kind.equals("necro_dragon") || kind.equals("necro_wraith") ? 1.6 : 0.1, 0);
        m.moveTo(at.x, at.y, at.z, p.getYRot(), 0);
        PetCommon.setOwner(m, p, kind);
        equip(m, kind);
        double[] b = base(kind);
        NecroMinions.applyStats(m, p, b[0], b[1], mult);
        m.getPersistentData().putLong(NecroMinions.UNTIL, level.getGameTime() + lifeTicks);
        level.addFreshEntity(m);
        level.sendParticles(ParticleTypes.SOUL, at.x, at.y + 0.6, at.z, 12, 0.3, 0.5, 0.3, 0.02);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y + 0.2, at.z, 8, 0.3, 0.1, 0.3, 0.01);
        return m;
    }

    private static boolean summon(ServerPlayer p, SkillDefinition s, String kind) {
        ServerLevel level = p.serverLevel();
        int n = Math.max(1, s.amplifier());
        NecroMinions.makeRoom(p, NecroMinions.slots(kind) * n);
        double mult = NecroMinions.soulMult(p) * Math.max(0.1, s.power());
        int life = (int) Math.round(Math.max(10, s.duration()) * 20);
        boolean flying = kind.equals("necro_wraith") || kind.equals("necro_dragon");
        Vfx.magicCircle(level, p.position().add(0, 0.05, 0), 2.4F, 30, Circle.DARK);
        for (int i = 0; i < n; i++) spawn(p, kind, NecroMinions.spot(p, i, n, flying), mult, life);
        switch (kind) {
            case "necro_wraith" -> level.playSound(null, p.blockPosition(), SoundEvents.VEX_AMBIENT, SoundSource.PLAYERS, 1.2F, 0.6F);
            case "necro_knight" -> level.playSound(null, p.blockPosition(), SoundEvents.WITHER_SKELETON_AMBIENT, SoundSource.PLAYERS, 1.4F, 0.6F);
            case "necro_dragon" -> {
                level.playSound(null, p.blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 1.0F, 0.6F);
                p.displayClientMessage(Component.literal("右クリックで骨竜の背中に乗れる（スニークで降りる）").withStyle(ChatFormatting.DARK_PURPLE), false);
            }
            default -> level.playSound(null, p.blockPosition(), SoundEvents.SKELETON_AMBIENT, SoundSource.PLAYERS, 1.2F, 0.7F);
        }
        level.playSound(null, p.blockPosition(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1.0F, 0.7F);
        return true;
    }

    // ================= 魂刈り：大鎌で前を大きく薙ぐ =================

    private static boolean reap(ServerPlayer p, SkillDefinition s) {
        ServerLevel level = p.serverLevel();
        Vec3 look = p.getLookAngle().multiply(1, 0, 1);
        look = look.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : look.normalize();
        float dmg = atk(p) * (float) s.power();
        int kills = 0;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(s.radius(), 1.0, s.radius()),
                e -> SkillEffects.isEnemy(p, e))) {
            Vec3 to = e.position().subtract(p.position()).multiply(1, 0, 1);
            if (to.lengthSqr() > 0.01 && to.normalize().dot(look) < 0) continue;   // 前の半分
            if (to.length() > s.radius()) continue;
            SkillEffects.hit(p, e, dmg);
            e.addEffect(new MobEffectInstance(MobEffects.WITHER, 60, 0));
            if (!e.isAlive()) kills++;
        }
        // 三日月の刃のあと
        Vec3 right = new Vec3(-look.z, 0, look.x);
        for (int i = -8; i <= 8; i++) {
            double a = i / 8.0 * Math.PI / 2;
            Vec3 d = look.scale(Math.cos(a)).add(right.scale(Math.sin(a)));
            Vec3 q = p.position().add(0, 1.0, 0).add(d.scale(s.radius() * 0.85));
            level.sendParticles(NecroMinions.VIOLET, q.x, q.y, q.z, 1, 0, 0, 0, 0);
            if (i % 3 == 0) level.sendParticles(ParticleTypes.SOUL, q.x, q.y, q.z, 1, 0, 0.05, 0, 0.01);
        }
        level.sendParticles(ParticleTypes.SWEEP_ATTACK, p.getX() + look.x * 2, p.getY() + 1, p.getZ() + look.z * 2, 3, 0.8, 0.1, 0.8, 0);
        level.playSound(null, p.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.2F, 0.6F);
        level.playSound(null, p.blockPosition(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 0.8F, 1.2F);
        if (kills > 0) NecroMinions.addSouls(p, kills);   // 刈り取った魂は多めに（倒したときの1つに＋1）
        return true;
    }

    // ================= 生命吸収 =================

    private static boolean drain(ServerPlayer p, SkillDefinition s) {
        LivingEntity t = MageSpells.lookTarget(p, s.radius());
        if (t == null) {
            p.displayClientMessage(Component.literal("ねらう敵がいない").withStyle(ChatFormatting.GRAY), true);
            return false;
        }
        ServerLevel level = p.serverLevel();
        float before = t.getHealth();
        SkillEffects.hit(p, t, atk(p) * (float) s.power());
        float dealt = Math.max(0, before - Math.max(0, t.getHealth()));
        float heal = Math.max(1, dealt * 0.5F);
        p.heal(heal);
        for (Mob m : NecroMinions.minions(p)) if (m.distanceTo(p) < 16) m.heal(heal);
        Vec3 from = t.getBoundingBox().getCenter(), to = p.position().add(0, 1.1, 0);
        int n = (int) Math.max(6, from.distanceTo(to) * 3);
        for (int i = 0; i <= n; i++) {
            Vec3 q = from.lerp(to, i / (double) n).add(0, Math.sin(i / (double) n * Math.PI) * 0.6, 0);
            level.sendParticles(i % 2 == 0 ? NecroMinions.VIOLET : NecroMinions.SOUL, q.x, q.y, q.z, 1, 0, 0, 0, 0);
        }
        level.sendParticles(ParticleTypes.DAMAGE_INDICATOR, from.x, from.y, from.z, 4, 0.2, 0.2, 0.2, 0.1);
        level.playSound(null, t.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 1.0F, 1.3F);
        return true;
    }

    // ================= 屍爆：しもべ1体を爆ぜさせる =================

    private static boolean corpseBlast(ServerPlayer p, SkillDefinition s) {
        Vec3 c = MageSpells.groundTarget(p, 20);
        Mob pick = null;
        double best = 12 * 12;
        for (Mob m : NecroMinions.minions(p)) {
            if (PetCommon.kind(m).equals("necro_dragon")) continue;
            double d = m.distanceToSqr(c);
            if (d < best) {
                best = d;
                pick = m;
            }
        }
        if (pick == null) {
            p.displayClientMessage(Component.literal("近くに爆ぜさせるしもべがいない").withStyle(ChatFormatting.GRAY), true);
            return false;
        }
        ServerLevel level = p.serverLevel();
        Vec3 at = pick.position().add(0, 0.6, 0);
        float dmg = atk(p) * (float) s.power();
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, pick.getBoundingBox().inflate(s.radius()), e -> SkillEffects.isEnemy(p, e))) {
            if (e.position().distanceTo(at) > s.radius() + 1) continue;
            SkillEffects.hit(p, e, dmg);
            Vec3 k = e.position().subtract(at).normalize();
            e.knockback(0.8, -k.x, -k.z);
        }
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, at.x, at.y, at.z, 40, s.radius() * 0.3, 0.5, s.radius() * 0.3, 0.08);
        level.sendParticles(ParticleTypes.SOUL, at.x, at.y, at.z, 20, 1, 0.6, 1, 0.05);
        level.playSound(null, BlockPos.containing(at), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.2F, 0.8F);
        level.playSound(null, BlockPos.containing(at), SoundEvents.SKELETON_DEATH, SoundSource.PLAYERS, 1.0F, 0.6F);
        pick.discard();
        return true;
    }

    // ================= 呪いの霧 =================

    private static boolean curseFog(ServerPlayer p, SkillDefinition s) {
        ServerLevel level = p.serverLevel();
        Vec3 c = MageSpells.groundTarget(p, 20);
        double r = s.radius();
        int secs = (int) Math.max(2, Math.round(s.duration()));
        float dmg = atk(p) * (float) s.power();
        Vfx.magicCircle(level, c.add(0, 0.05, 0), (float) r, secs * 20, Circle.DARK);
        level.playSound(null, BlockPos.containing(c), SoundEvents.WITHER_AMBIENT, SoundSource.PLAYERS, 0.6F, 1.4F);
        for (int i = 0; i < secs; i++) {
            SkillEffects.later(p, i * 20, () -> {
                if (!p.isAlive() || p.level() != level) return;
                for (int k = 0; k < 24; k++) {
                    double a = level.random.nextDouble() * Math.PI * 2, rr = Math.sqrt(level.random.nextDouble()) * r;
                    level.sendParticles(k % 3 == 0 ? NecroMinions.SOUL : NecroMinions.VIOLET, c.x + Math.cos(a) * rr, c.y + 0.3 + level.random.nextDouble() * 1.2, c.z + Math.sin(a) * rr, 1, 0, 0.02, 0, 0);
                }
                level.sendParticles(ParticleTypes.LARGE_SMOKE, c.x, c.y + 0.4, c.z, 6, r * 0.4, 0.2, r * 0.4, 0.005);
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(c, c).inflate(r, 2.5, r), e -> SkillEffects.isEnemy(p, e))) {
                    if (e.position().distanceTo(c) > r + 0.5) continue;
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1));
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 0));
                    SkillEffects.hit(p, e, dmg);
                }
            });
        }
        return true;
    }

    // ================= 墓標・リビングデッド =================

    private static String key(Level level, BlockPos pos) {
        return level.dimension().location() + "|" + pos.getX() + "|" + pos.getY() + "|" + pos.getZ();
    }

    /** 墓標の場所 */
    public record Mark(ResourceKey<Level> dim, BlockPos pos) {
        static Mark parse(String s) {
            String[] a = s.split("\\|");
            if (a.length < 4) return null;
            ResourceLocation d = ResourceLocation.tryParse(a[0]);
            if (d == null) return null;
            try {
                return new Mark(ResourceKey.create(Registries.DIMENSION, d), new BlockPos(Integer.parseInt(a[1]), Integer.parseInt(a[2]), Integer.parseInt(a[3])));
            } catch (NumberFormatException e) {
                return null;
            }
        }
    }

    public static List<Mark> marks(ServerPlayer p) {
        List<Mark> out = new ArrayList<>();
        for (String g : Secrets.data(p).graves) {
            Mark m = Mark.parse(g);
            if (m != null) out.add(m);
        }
        return out;
    }

    private static boolean graveMark(ServerPlayer p, SkillDefinition s) {
        SecretData d = Secrets.data(p);
        int max = Math.max(1, s.amplifier());
        BlockPos pos = p.blockPosition();
        d.graves.remove(key(p.level(), pos));
        d.graves.add(key(p.level(), pos));
        while (d.graves.size() > max) d.graves.remove(0);
        ServerLevel level = p.serverLevel();
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, p.getX(), p.getY() + 0.2, p.getZ(), 30, 0.4, 0.1, 0.4, 0.02);
        level.sendParticles(ParticleTypes.SCULK_SOUL, p.getX(), p.getY() + 1, p.getZ(), 10, 0.3, 0.6, 0.3, 0.02);
        level.playSound(null, pos, SoundEvents.SCULK_SHRIEKER_SHRIEK, SoundSource.PLAYERS, 0.5F, 1.4F);
        p.displayClientMessage(Component.literal("✝ 墓標を立てた（" + d.graves.size() + "/" + max + "）　リビングデッドでここへ戻れる")
                .withStyle(ChatFormatting.DARK_PURPLE), true);
        return true;
    }

    /** 行き先の一覧：墓標と、死んだときのお墓 */
    private record Dest(ResourceKey<Level> dim, BlockPos pos, String label) {}

    private static List<Dest> destinations(ServerPlayer p) {
        List<Dest> out = new ArrayList<>();
        int i = 1;
        for (Mark m : marks(p)) out.add(new Dest(m.dim(), m.pos(), "墓標" + (i++)));
        Graves.Spot g = Graves.latest(p);
        if (g != null) out.add(new Dest(g.dim(), g.pos().above(), "死んだときのお墓"));
        return out;
    }

    private static String where(Dest d) {
        String dim = d.dim() == Level.OVERWORLD ? "地上" : d.dim() == Level.NETHER ? "ネザー" : d.dim() == Level.END ? "エンド" : d.dim().location().getPath();
        return d.label() + "（" + dim + " " + d.pos().getX() + ", " + d.pos().getY() + ", " + d.pos().getZ() + "）";
    }

    private static boolean livingDead(ServerPlayer p, SkillDefinition s) {
        List<Dest> list = destinations(p);
        if (list.isEmpty()) {
            p.displayClientMessage(Component.literal("戻る墓がない（墓標を立てよう）").withStyle(ChatFormatting.GRAY), true);
            return false;
        }
        SecretData d = Secrets.data(p);
        if (p.isShiftKeyDown()) {   // しゃがんで使うと、行き先をえらぶ
            d.gravePick = (d.gravePick + 1) % list.size();
            p.displayClientMessage(Component.literal("行き先：" + where(list.get(d.gravePick))).withStyle(ChatFormatting.DARK_PURPLE), true);
            p.playNotifySound(SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.6F, 0.8F);
            return false;
        }
        Dest to = list.get(Math.floorMod(d.gravePick, list.size()));
        ServerLevel dest = p.server.getLevel(to.dim());
        if (dest == null) return false;
        ServerLevel here = p.serverLevel();
        // 地面に沈む
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 25, 4, false, false));
        here.sendParticles(ParticleTypes.SOUL, p.getX(), p.getY() + 0.3, p.getZ(), 30, 0.5, 0.2, 0.5, 0.02);
        here.sendParticles(ParticleTypes.ASH, p.getX(), p.getY() + 0.5, p.getZ(), 40, 0.5, 0.5, 0.5, 0.02);
        here.playSound(null, p.blockPosition(), SoundEvents.ROOTED_DIRT_BREAK, SoundSource.PLAYERS, 1.2F, 0.6F);
        here.playSound(null, p.blockPosition(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1.0F, 0.6F);
        SkillEffects.later(p, 20, () -> {
            if (!p.isAlive()) return;
            BlockPos at = to.pos();
            p.teleportTo(dest, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, p.getYRot(), p.getXRot());
            p.resetFallDistance();
            dest.sendParticles(ParticleTypes.SOUL, at.getX() + 0.5, at.getY() + 0.3, at.getZ() + 0.5, 30, 0.5, 0.3, 0.5, 0.04);
            dest.sendParticles(ParticleTypes.SCULK_SOUL, at.getX() + 0.5, at.getY() + 0.6, at.getZ() + 0.5, 12, 0.4, 0.6, 0.4, 0.02);
            dest.playSound(null, at, SoundEvents.ZOMBIE_AMBIENT, SoundSource.PLAYERS, 0.8F, 0.6F);
            dest.playSound(null, at, SoundEvents.ROOTED_DIRT_BREAK, SoundSource.PLAYERS, 1.2F, 0.8F);
            p.displayClientMessage(Component.literal("✝ " + to.label() + "から這い出た").withStyle(ChatFormatting.DARK_PURPLE), true);
            // しもべもついてくる（同じ世界なら呼び寄せる。ちがう世界へは連れていけないので土に還る）
            for (Mob m : NecroMinions.minionsIn(here, p.getUUID())) {
                if (dest == here) m.moveTo(at.getX() + 0.5 + level0(m), at.getY(), at.getZ() + 0.5 + level0(m), m.getYRot(), m.getXRot());
                else NecroMinions.crumble(m);
            }
        });
        return true;
    }

    private static double level0(Mob m) {
        return m.getRandom().nextDouble() * 2 - 1;
    }

    // ================= 死者の行進 =================

    private static boolean march(ServerPlayer p, SkillDefinition s) {
        List<Mob> list = NecroMinions.minions(p);
        if (list.isEmpty()) {
            p.displayClientMessage(Component.literal("しもべがいない").withStyle(ChatFormatting.GRAY), true);
            return false;
        }
        LivingEntity t = MageSpells.lookTarget(p, Math.max(16, s.radius()));
        int ticks = (int) Math.round(s.duration() * 20);
        if (t != null) PetCommon.focus(p, t, ticks + 60);
        ServerLevel level = p.serverLevel();
        for (Mob m : list) {
            if (t != null) m.setTarget(t);
            m.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, ticks, 1));
            m.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, ticks, Math.max(0, s.amplifier() - 1)));
            m.getPersistentData().putDouble(com.chigusa.jsncraft.beast.BeastSkills.CHARGE, s.power());   // 最初の一撃が強い
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, m.getX(), m.getY() + 0.3, m.getZ(), 8, 0.3, 0.2, 0.3, 0.02);
        }
        if (t != null) Vfx.ring(level, t.position().add(0, 0.1, 0), 1.6F, 20, Vfx.RED);
        level.playSound(null, p.blockPosition(), SoundEvents.RAID_HORN.value(), SoundSource.PLAYERS, 0.6F, 0.6F);
        p.displayClientMessage(Component.literal("進め、死者たちよ！").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD), true);
        return true;
    }

    // ================= 墓蘇生：死んだ仲間を、どこにいても墓からよみがえらせる =================

    private record Offer(UUID caster, long until) {}

    private static final Map<UUID, Offer> OFFERS = new ConcurrentHashMap<>();

    private static boolean graveRevive(ServerPlayer p, SkillDefinition s) {
        var party = PartyManager.partyOf(p);
        List<ServerPlayer> targets = new ArrayList<>();
        long now = System.currentTimeMillis();
        for (ServerPlayer o : p.server.getPlayerList().getPlayers()) {
            if (o == p || o.isDeadOrDying()) continue;
            if (party != null && !party.members.contains(o.getUUID())) continue;
            Graves.Spot g = Graves.latest(o);
            if (g == null || now - g.time() > Graves.SOUL_RETURN_MS) continue;
            targets.add(o);
        }
        if (targets.isEmpty()) {
            p.displayClientMessage(Component.literal("よみがえらせられる仲間がいない（死んでから5分以内・復活の画面から戻った人）")
                    .withStyle(ChatFormatting.GRAY), true);
            return false;
        }
        for (ServerPlayer o : targets) {
            OFFERS.put(o.getUUID(), new Offer(p.getUUID(), now + 60_000));
            o.sendSystemMessage(Component.literal("✝ " + p.getName().getString() + " が、あなたの魂を墓へ呼び戻そうとしている。").withStyle(ChatFormatting.DARK_PURPLE)
                    .append(Component.literal(" [よみがえる]").withStyle(st -> st.withColor(ChatFormatting.LIGHT_PURPLE).withBold(true)
                            .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/jsnnecro accept"))
                            .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT,
                                    Component.literal("押すと、死んだ場所のお墓へ移動して、HP50%で起き上がる（持ち物も戻る）"))))));
            o.playNotifySound(SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1.0F, 0.6F);
        }
        ServerLevel level = p.serverLevel();
        Vfx.magicCircle(level, p.position().add(0, 0.05, 0), 3F, 40, Circle.DARK);
        level.sendParticles(ParticleTypes.SCULK_SOUL, p.getX(), p.getY() + 1, p.getZ(), 30, 0.6, 0.8, 0.6, 0.03);
        level.playSound(null, p.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.8F, 0.6F);
        p.displayClientMessage(Component.literal("✝ " + targets.size() + "人に、よみがえりの呼びかけを送った").withStyle(ChatFormatting.DARK_PURPLE), true);
        return true;
    }

    /** 呼ばれた人が「よみがえる」を押した */
    public static void accept(ServerPlayer o) {
        Offer of = OFFERS.remove(o.getUUID());
        if (of == null || of.until() < System.currentTimeMillis()) {
            o.displayClientMessage(Component.literal("呼びかけはもう消えてしまった").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        Graves.Spot g = Graves.latest(o);
        if (g == null) {
            o.displayClientMessage(Component.literal("お墓が見つからない").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        ServerLevel level = o.server.getLevel(g.dim());
        if (level == null) return;
        level.getChunkAt(g.pos());   // 遠くても墓のあたりを読み込む
        if (!(level.getBlockEntity(g.pos()) instanceof com.chigusa.jsncraft.down.GraveBlockEntity be)) {
            o.displayClientMessage(Component.literal("お墓はもうなくなっていた").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        ServerPlayer caster = o.server.getPlayerList().getPlayer(of.caster());
        Component err = Graves.soulReturn(caster != null ? caster : o, be);
        if (err != null) o.displayClientMessage(err.copy().withStyle(ChatFormatting.GRAY), true);
        else if (caster != null) caster.displayClientMessage(Component.literal("✝ " + o.getName().getString() + " が墓からよみがえった").withStyle(ChatFormatting.LIGHT_PURPLE), true);
    }

    // ================= ★冥府の門 =================

    private static boolean hellGate(ServerPlayer p, SkillDefinition s) {
        ServerLevel level = p.serverLevel();
        Vec3 c = MageSpells.groundTarget(p, 20);
        int secs = (int) Math.max(3, Math.round(s.duration()));
        int perSec = Math.max(1, s.amplifier());
        float r = (float) s.radius();
        Vfx.magicCircle(level, c.add(0, 0.05, 0), r, secs * 20 + 20, Circle.DARK);
        level.playSound(null, BlockPos.containing(c), SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 0.8F, 0.5F);
        p.displayClientMessage(Component.literal("冥府の門が開く…").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD), true);
        for (int i = 0; i < secs; i++) {
            SkillEffects.later(p, 10 + i * 20, () -> {
                if (!p.isAlive() || p.level() != level) return;
                level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, c.x, c.y + 0.2, c.z, 30, r * 0.4, 0.1, r * 0.4, 0.03);
                level.sendParticles(ParticleTypes.REVERSE_PORTAL, c.x, c.y + 0.5, c.z, 20, r * 0.3, 0.3, r * 0.3, 0.05);
                long horde = NecroMinions.minions(p).stream().filter(m -> PetCommon.kind(m).equals("necro_horde")).count();
                for (int k = 0; k < perSec && horde + k < 10; k++) {
                    double a = level.random.nextDouble() * Math.PI * 2, rr = level.random.nextDouble() * r * 0.7;
                    Mob m = spawn(p, "necro_horde", c.add(Math.cos(a) * rr, 0.1, Math.sin(a) * rr), Math.max(0.1, s.power()), 240);
                    if (m != null) level.playSound(null, m.blockPosition(), SoundEvents.SKELETON_AMBIENT, SoundSource.PLAYERS, 0.7F, 0.6F);
                }
            });
        }
        return true;
    }

    // ================= ★死の宣告 =================

    private static boolean deathSentence(ServerPlayer p, SkillDefinition s) {
        LivingEntity t = MageSpells.lookTarget(p, Math.max(16, s.radius()));
        if (t == null) {
            p.displayClientMessage(Component.literal("ねらう敵がいない").withStyle(ChatFormatting.GRAY), true);
            return false;
        }
        ServerLevel level = p.serverLevel();
        int secs = (int) Math.max(3, Math.round(s.duration()));
        float dmg = atk(p) * (float) s.power();
        t.getPersistentData().putLong(DOOM, level.getGameTime() + secs * 20L);
        t.addEffect(new MobEffectInstance(MobEffects.GLOWING, secs * 20, 0));
        level.playSound(null, t.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 1.5F, 0.5F);
        p.displayClientMessage(Component.literal("死の宣告…あと" + secs + "秒").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD), true);
        for (int i = 1; i <= secs; i++) {
            int left = secs - i;
            SkillEffects.later(p, i * 20, () -> {
                if (!t.isAlive() || t.level() != level) return;
                Vec3 top = t.position().add(0, t.getBbHeight() + 0.6, 0);
                if (left > 0) {
                    level.sendParticles(ParticleTypes.SOUL, top.x, top.y, top.z, 4, 0.15, 0.1, 0.15, 0.01);
                    level.sendParticles(NecroMinions.VIOLET, top.x, top.y, top.z, 6, 0.2, 0.2, 0.2, 0);
                    if (left <= 3) level.playSound(null, t.blockPosition(), SoundEvents.NOTE_BLOCK_BASEDRUM.value(), SoundSource.PLAYERS, 1.5F, 0.5F);
                    return;
                }
                t.getPersistentData().remove(DOOM);
                SkillEffects.hit(p, t, dmg);
                Vec3 c = t.getBoundingBox().getCenter();
                level.sendParticles(ParticleTypes.SCULK_SOUL, c.x, c.y, c.z, 40, 0.5, 0.8, 0.5, 0.08);
                level.sendParticles(ParticleTypes.EXPLOSION, c.x, c.y, c.z, 2, 0.3, 0.3, 0.3, 0);
                level.playSound(null, t.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1.0F, 0.7F);
            });
        }
        return true;
    }

    // ================= ★不死王の覚醒 =================

    private static boolean lich(ServerPlayer p, SkillDefinition s) {
        int ticks = (int) Math.round(Math.max(5, s.duration()) * 20);
        p.getPersistentData().putLong(LICH_UNTIL, p.level().getGameTime() + ticks);
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, ticks, 0));
        ServerLevel level = p.serverLevel();
        Vfx.magicCircle(level, p.position().add(0, 0.05, 0), 4F, 40, Circle.DARK);
        level.sendParticles(ParticleTypes.SCULK_SOUL, p.getX(), p.getY() + 1, p.getZ(), 60, 0.8, 1.2, 0.8, 0.06);
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, p.getX(), p.getY() + 0.2, p.getZ(), 60, 2, 0.1, 2, 0.03);
        level.playSound(null, p.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 0.7F, 0.8F);
        p.displayClientMessage(Component.literal("不死王の覚醒！ しもべの上限が倍・魂が減らない").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD), false);
        return true;
    }

    private NecroSkills() {}
}
