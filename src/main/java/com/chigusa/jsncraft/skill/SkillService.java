package com.chigusa.jsncraft.skill;

import com.chigusa.jsncraft.data.ModAttachments;
import com.chigusa.jsncraft.data.PlayerJobData;
import com.chigusa.jsncraft.job.JobDefinition;
import com.chigusa.jsncraft.job.JobManager;
import com.chigusa.jsncraft.job.JobService;
import com.chigusa.jsncraft.job.SkillBoardService;
import com.chigusa.jsncraft.network.SkillPayloads;
import com.chigusa.jsncraft.network.SkillPayloads.SkillView;
import com.chigusa.jsncraft.stat.ResourceService;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * スキルの習得・スキルバー・発動。
 * 覚えているスキル＝今の職業と、そこに至るまでに通ってきた職業のスキルのうち、レベルが足りているもの。
 */
public final class SkillService {

    public static PlayerSkillData data(ServerPlayer player) {
        return player.getData(ModAttachments.SKILLS);
    }

    /** 職業ごとのスキル一覧（覚えていないものも含む）。キーはスキルID、値は職業ID。 */
    private static Map<ResourceLocation, ResourceLocation> allJobSkills(ServerPlayer player) {
        Map<ResourceLocation, ResourceLocation> out = new LinkedHashMap<>();
        PlayerJobData jobs = JobService.data(player);
        for (ResourceLocation jobId : SkillBoardService.allActiveBoards(jobs)) {
            JobDefinition def = JobManager.INSTANCE.get(jobId);
            if (def == null) continue;
            for (JobDefinition.SkillUnlock u : def.skills()) out.putIfAbsent(u.skill(), jobId);
        }
        return out;
    }

    public static boolean knows(ServerPlayer player, ResourceLocation skill) {
        PlayerJobData jobs = JobService.data(player);
        for (ResourceLocation jobId : SkillBoardService.allActiveBoards(jobs)) {
            JobDefinition def = JobManager.INSTANCE.get(jobId);
            if (def == null) continue;
            for (JobDefinition.SkillUnlock u : def.skills()) {
                if (u.skill().equals(skill) && jobs.level(jobId) >= u.level()) return true;
            }
        }
        return false;
    }

    /** 覚えているパッシブのうち、この効果のもの（なければ null）。 */
    @Nullable
    public static SkillDefinition passive(ServerPlayer player, String effect) {
        PlayerJobData jobs = JobService.data(player);
        for (ResourceLocation jobId : SkillBoardService.allActiveBoards(jobs)) {
            JobDefinition def = JobManager.INSTANCE.get(jobId);
            if (def == null) continue;
            for (JobDefinition.SkillUnlock u : def.skills()) {
                if (jobs.level(jobId) < u.level()) continue;
                SkillDefinition s = SkillManager.INSTANCE.get(u.skill());
                if (s != null && !s.isActive() && s.effect().equals(effect)) return effective(player, u.skill(), s);
            }
        }
        // ボードのパネルで覚えたパッシブ
        for (ResourceLocation id : SkillBoardService.grantedSkills(player)) {
            SkillDefinition s = SkillManager.INSTANCE.get(id);
            if (s != null && !s.isActive() && s.effect().equals(effect)) return effective(player, id, s);
        }
        return null;
    }

    /** 覚えているパッシブのうち、この効果のものを全部（スキルID → 中身） */
    public static java.util.List<java.util.Map.Entry<ResourceLocation, SkillDefinition>> passives(ServerPlayer player, String effect) {
        java.util.List<java.util.Map.Entry<ResourceLocation, SkillDefinition>> out = new java.util.ArrayList<>();
        PlayerJobData jobs = JobService.data(player);
        for (ResourceLocation jobId : SkillBoardService.allActiveBoards(jobs)) {
            JobDefinition def = JobManager.INSTANCE.get(jobId);
            if (def == null) continue;
            for (JobDefinition.SkillUnlock u : def.skills()) {
                if (jobs.level(jobId) < u.level()) continue;
                SkillDefinition s = SkillManager.INSTANCE.get(u.skill());
                if (s != null && !s.isActive() && s.effect().equals(effect)) out.add(java.util.Map.entry(u.skill(), s));
            }
        }
        return out;
    }

    /**
     * ボードの「技の強化」パネルと、クールタイム短縮・消費ST軽減を反映したスキルの中身。
     * 元の設定は変えずに、強化済みのコピーを返す。
     */
    /** 技が自分でアクションバーに結果を出したしるし（その tick の時刻） */
    public static final String SAID_KEY = "jsn_skill_said";

    public static SkillDefinition effective(ServerPlayer player, ResourceLocation id, SkillDefinition s) {
        Map<String, Double> m = SkillBoardService.skillMods(player, id);
        double cdr = player.getAttributeValue(com.chigusa.jsncraft.stat.ModAttributes.COOLDOWN_REDUCTION);
        double scr = player.getAttributeValue(com.chigusa.jsncraft.stat.ModAttributes.STAMINA_COST_REDUCTION);
        float stamina = (float) Math.max(0, (s.stamina() + m.getOrDefault("stamina", 0.0)) * (1 - Math.min(0.5, scr)));
        float cooldown = (float) Math.max(0, (s.cooldown() + m.getOrDefault("cooldown", 0.0)) * (1 - Math.min(0.5, cdr)));
        return new SkillDefinition(s.name(), s.description(), s.icon(), s.type(), s.effect(),
                stamina, s.mana(), cooldown,
                s.power() * (1 + m.getOrDefault("power_pct", 0.0)) + m.getOrDefault("power", 0.0),
                s.bonus(),
                s.radius() + m.getOrDefault("radius", 0.0),
                s.duration() + m.getOrDefault("duration", 0.0),
                s.chance() + m.getOrDefault("chance", 0.0),
                s.target(),
                (int) Math.round(s.amplifier() + m.getOrDefault("amplifier", 0.0)),
                (float) (Math.max(0, s.castTime() + m.getOrDefault("cast_time", 0.0))
                        * (1 - Math.min(0.6, player.getAttributeValue(com.chigusa.jsncraft.stat.ModAttributes.CAST_SPEED)))));
    }

    // ---------------- 発動 ----------------

    /** スキルバーのページ数：どの職業も3ページ（5枠×3。Gキーで切り替え） */
    public static int pages(ServerPlayer player) {
        return 3;
    }

    public static int usableSlots(ServerPlayer player) {
        return pages(player) * PlayerSkillData.PAGE;
    }

    public static void cast(ServerPlayer player, int slot) {
        cast(player, slot, null);
    }

    /** aim：クライアントでねらった場所・相手（なければ null。いつもどおり目線の先） */
    public static void cast(ServerPlayer player, int slot, com.chigusa.jsncraft.magic.MageSpells.Aim aim) {
        if (player.isDeadOrDying() || player.isSpectator() || com.chigusa.jsncraft.down.Downed.isDowned(player)) return;
        PlayerSkillData d = data(player);
        if (slot < 0 || slot >= usableSlots(player)) return;
        ResourceLocation id = ResourceLocation.tryParse(d.slots.get(slot));
        SkillDefinition base = SkillManager.INSTANCE.get(id);
        SkillDefinition skill = base == null ? null : effective(player, id, base);
        if (skill == null) {
            player.displayClientMessage(Component.literal((slot % PlayerSkillData.PAGE + 1) + "番にはスキルがセットされていません（Kキー →「スキル」）")
                    .withStyle(ChatFormatting.GRAY), true);
            return;
        }
        if (!skill.isActive()) return;
        if (!knows(player, id)) {
            player.displayClientMessage(Component.literal("今の職業ではそのスキルは使えません").withStyle(ChatFormatting.RED), true);
            return;
        }
        long now = player.level().getGameTime();
        if (d.casting != null) {
            player.displayClientMessage(Component.literal("ため中…").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        long ready = d.readyAt.getOrDefault(id.toString(), 0L);
        if (now < ready) {
            player.displayClientMessage(Component.literal("クールタイム あと " + String.format("%.1f", (ready - now) / 20.0) + " 秒")
                    .withStyle(ChatFormatting.GRAY), true);
            return;
        }
        String needs = needsWeapon(id, player);
        if (needs != null) {
            fail(player, needs);
            return;
        }
        ResourceService.topUp(player, (float) skill.mana(), (float) skill.stamina());
        var res = ResourceService.get(player);
        if (res.stamina < skill.stamina()) {
            fail(player, "スタミナが足りません");
            return;
        }
        if (res.mana < skill.mana()) {
            fail(player, "マナが足りません");
            return;
        }
        if (skill.castTime() > 0 && !instantCast(player)) {
            // ため：コストと待ち時間は先に払って、時間がたったら技が出る
            startCast(player, d, id, skill, now);
            d.castAim = aim;   // ねらいは、ため始めの場所に固定
            d.castMana = (float) skill.mana();
            d.castStamina = (float) skill.stamina();
        } else {
            com.chigusa.jsncraft.magic.MageSpells.AIM.set(aim);
            boolean ok;
            try {
                ok = SkillEffects.activate(player, skill);
            } finally {
                com.chigusa.jsncraft.magic.MageSpells.AIM.remove();
            }
            if (!ok) return; // 使えない場面（対象がいないなど）
            com.chigusa.jsncraft.anim.PlayerAnims.skill(player, skill);
        }

        wearWeapon(player, skill);
        ResourceService.tryUseStamina(player, skill.stamina());
        ResourceService.tryUseMana(player, skill.mana());
        d.readyAt.put(id.toString(), now + Math.round(skill.cooldown() * 20));
        com.chigusa.jsncraft.bingo.Bingo.event(player, "skill");
        // 技が自分で結果を出した（ポーカーの役など）ときは、技の名前で上書きしない
        if (player.getPersistentData().getLong(SAID_KEY) != player.level().getGameTime())
            player.displayClientMessage(Component.empty().append(skill.name().copy()).withStyle(ChatFormatting.AQUA), true);
        sync(player);
    }

    /** 魔導士の魔法は杖、精霊の術師の魔法は魔導書、癒し手の魔法は聖杖が必要。足りなければその知らせ（足りていれば null） */
    public static String needsWeapon(ResourceLocation id, ServerPlayer player) {
        String path = id == null ? "" : id.getPath();
        var item = player.getMainHandItem().getItem();
        boolean staff = item instanceof com.chigusa.jsncraft.weapon.StaffItem s && s.isPlainStaff();
        boolean book = item instanceof com.chigusa.jsncraft.weapon.StaffItem s2 && s2.isGrimoire();
        boolean holy = item instanceof com.chigusa.jsncraft.weapon.StaffItem s3 && s3.isHolyStaff();
        if ((path.startsWith("mage/") || path.startsWith("archmage/")) && !staff) return "魔法は杖を持っていないと使えません";
        if ((path.startsWith("elementalist/") || path.startsWith("spirit_lord/")) && !book) return "精霊の魔法は魔導書を持っていないと使えません";
        if ((path.startsWith("healer/") || path.startsWith("saint/")) && !holy) return "癒しの魔法は聖杖を持っていないと使えません";
        if ((path.startsWith("axeman/") || path.startsWith("berserker/")) && !(item instanceof net.minecraft.world.item.AxeItem))
            return "斧の技は斧を持っていないと使えません";
        if ((path.startsWith("sword/") || path.startsWith("sword_saint/")) && !(item instanceof net.minecraft.world.item.SwordItem))
            return "剣の技は刀か剣を持っていないと使えません";
        if ((path.startsWith("archer/") || path.startsWith("bow_saint/")) && !(item instanceof net.minecraft.world.item.ProjectileWeaponItem))
            return "弓の技は弓かクロスボウを持っていないと使えません";
        if ((path.startsWith("shield_knight/") || path.startsWith("guardian_knight/"))
                && !(item instanceof net.minecraft.world.item.ShieldItem) && !(player.getOffhandItem().getItem() instanceof net.minecraft.world.item.ShieldItem))
            return "盾の技は盾を持っていないと使えません";
        if ((path.startsWith("lancer/") || path.startsWith("sea_lancer/"))
                && !(item instanceof com.chigusa.jsncraft.weapon.JobSpearItem) && !(item instanceof net.minecraft.world.item.TridentItem))
            return "槍の技は槍かトライデントを持っていないと使えません";
        if ((path.startsWith("brawler/") || path.startsWith("fist_god/")) && !com.chigusa.jsncraft.combat.FistEvents.bareHand(player))
            return "拳の技は素手のときだけ使えます";
        if ((path.startsWith("assassin/") || path.startsWith("reaper/")) && !(item instanceof com.chigusa.jsncraft.weapon.DaggerItem))
            return "暗殺の技は短剣を持っていないと使えません";
        if ((path.startsWith("beast_tamer/") || path.startsWith("beast_king/")) && !(item instanceof com.chigusa.jsncraft.weapon.WhipItem))
            return "獣使いの技は鞭を持っていないと使えません";
        if ((path.startsWith("gambler/") || path.startsWith("high_roller/")) && !(item instanceof com.chigusa.jsncraft.weapon.CardDeckItem))
            return "ギャンブラーの技は勝負札を持っていないと使えません";
        return null;
    }

    /** 詠唱破棄（ボードのパッシブ）：ためずにすぐ出る */
    private static boolean instantCast(ServerPlayer player) {
        SkillDefinition s = passive(player, "mage_instant_cast");
        if (s == null || player.getRandom().nextDouble() >= s.chance()) return false;
        player.displayClientMessage(Component.literal("詠唱破棄！").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD), true);
        return true;
    }

    private static final ResourceLocation CAST_SLOW = com.chigusa.jsncraft.JsnCraft.id("casting_slow");

    private static void startCast(ServerPlayer player, PlayerSkillData d, ResourceLocation id, SkillDefinition skill, long now) {
        int ticks = Math.max(1, Math.round(skill.castTime() * 20));
        d.casting = id.toString();
        d.castEnd = now + ticks;
        var speed = player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.removeModifier(CAST_SLOW);
            speed.addTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(CAST_SLOW, -0.3,
                    net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
        com.chigusa.jsncraft.vfx.Vfx.castCircles(player.serverLevel(), player.position(), com.chigusa.jsncraft.vfx.Circle.forSkill(id),
                ticks, com.chigusa.jsncraft.vfx.Vfx.layers(ticks));
        player.level().playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.5F, 1.8F);
        PacketDistributor.sendToPlayer(player, new com.chigusa.jsncraft.network.CastBarPayload(skill.name(), ticks));
        com.chigusa.jsncraft.anim.PlayerAnims.charge(player, skill);
    }

    /** ため中の人を見て、時間になったら技を出す（毎tick） */
    public static void tickCasts(net.minecraft.server.MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            PlayerSkillData d = data(player);
            if (d.casting == null) continue;
            if (!player.isAlive() || player.level().getGameTime() >= d.castEnd) {
                String id = d.casting;
                d.casting = null;
                var speed = player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
                if (speed != null) speed.removeModifier(CAST_SLOW);
                SkillDefinition skill = SkillManager.INSTANCE.get(ResourceLocation.tryParse(id));
                if (skill != null && player.isAlive()) {
                    ResourceLocation rid = ResourceLocation.tryParse(id);
                    SkillDefinition eff = effective(player, rid, skill);
                    com.chigusa.jsncraft.vfx.Vfx.releaseCircles(player.serverLevel(), player.position(), com.chigusa.jsncraft.vfx.Circle.forSkill(rid),
                            com.chigusa.jsncraft.vfx.Vfx.layers(Math.max(1, Math.round(eff.castTime() * 20))));
                    com.chigusa.jsncraft.magic.MageSpells.AIM.set(d.castAim);
                    try {
                        if (SkillEffects.activate(player, eff)) com.chigusa.jsncraft.anim.PlayerAnims.skill(player, eff);
                    } finally {
                        com.chigusa.jsncraft.magic.MageSpells.AIM.remove();
                        d.castAim = null;
                    }
                }
            }
        }
    }

    /**
     * ため中に大きなダメージ（最大HPの2割以上）を受けたら、ためが止まる。
     * 使ったマナとスタミナは返して、クールタイムは3秒だけにする。
     */
    public static void interrupt(ServerPlayer player, float damage) {
        PlayerSkillData d = data(player);
        if (d.casting == null || damage < player.getMaxHealth() * 0.2F) return;
        String id = d.casting;
        d.casting = null;
        d.castAim = null;
        var speed = player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
        if (speed != null) speed.removeModifier(CAST_SLOW);
        var r = ResourceService.get(player);
        ResourceService.set(player, Math.min(ResourceService.maxMana(player), r.mana + d.castMana),
                Math.min(ResourceService.maxStamina(player), r.stamina + d.castStamina));
        d.readyAt.put(id, player.level().getGameTime() + 60);
        PacketDistributor.sendToPlayer(player, new com.chigusa.jsncraft.network.CastBarPayload(Component.empty(), -1));
        player.displayClientMessage(Component.literal("詠唱を止められた！（マナは戻った）").withStyle(ChatFormatting.RED), true);
        player.level().playSound(null, player.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 0.7F, 1.3F);
        sync(player);
    }

    /** スキルを使うと、手に持っている武器の耐久も減る（クールタイムが長い大技ほど多く：1〜3） */
    private static void wearWeapon(ServerPlayer player, SkillDefinition skill) {
        net.minecraft.world.item.ItemStack w = player.getMainHandItem();
        if (!com.chigusa.jsncraft.smithing.Durability.isGear(w) || !com.chigusa.jsncraft.smithing.SmithData.kinds(w).contains("W")) return;
        if (com.chigusa.jsncraft.smithing.Durability.broken(w)) return;
        int n = skill.cooldown() < 6 ? 1 : skill.cooldown() < 15 ? 2 : 3;
        w.hurtAndBreak(n, player, net.minecraft.world.entity.EquipmentSlot.MAINHAND);
    }

    private static void fail(ServerPlayer player, String msg) {
        player.displayClientMessage(Component.literal(msg).withStyle(ChatFormatting.RED), true);
        player.level().playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.PLAYERS, 0.5F, 0.6F);
    }

    // ---------------- スキルバー ----------------

    public static void assign(ServerPlayer player, int slot, String skill) {
        if (slot < 0 || slot >= usableSlots(player)) return;
        PlayerSkillData d = data(player);
        if (!skill.isEmpty()) {
            ResourceLocation id = ResourceLocation.tryParse(skill);
            SkillDefinition def = SkillManager.INSTANCE.get(id);
            if (def == null || !def.isActive() || !knows(player, id)) return;
            // 同じスキルが別の枠にあったら外す（入れ替え）
            int old = d.slots.indexOf(skill);
            if (old >= 0) d.slots.set(old, d.slots.get(slot));
        }
        d.slots.set(slot, skill);
        sync(player);
    }

    /** 新しく覚えたアクティブスキルを、空いている枠に自動でセットする。 */
    public static void autoFill(ServerPlayer player) {
        PlayerSkillData d = data(player);
        for (ResourceLocation id : allJobSkills(player).keySet()) {
            SkillDefinition def = SkillManager.INSTANCE.get(id);
            if (def == null || !def.isActive() || !knows(player, id) || d.slots.contains(id.toString())) continue;
            int free = d.slots.indexOf("");
            if (free < 0 || free >= usableSlots(player)) return;
            d.slots.set(free, id.toString());
        }
    }

    /** 職業レベルが上がったとき：新しく覚えたスキルを知らせる。 */
    public static void onLevelUp(ServerPlayer player, ResourceLocation jobId, int oldLevel, int newLevel) {
        com.chigusa.jsncraft.bingo.Bingo.event(player, "joblevel", newLevel - oldLevel);
        JobDefinition def = JobManager.INSTANCE.get(jobId);
        if (def == null) return;
        boolean any = false;
        for (JobDefinition.SkillUnlock u : def.skills()) {
            if (u.level() > oldLevel && u.level() <= newLevel) {
                SkillDefinition s = SkillManager.INSTANCE.get(u.skill());
                if (s == null) continue;
                any = true;
                player.sendSystemMessage(Component.literal("✦ 新しいスキル「").withStyle(ChatFormatting.LIGHT_PURPLE)
                        .append(s.name().copy())
                        .append(Component.literal("」を覚えました！" + (s.isActive() ? "（Rでスキルモード）" : "（常に効果あり）"))
                                .withStyle(ChatFormatting.LIGHT_PURPLE)));
            }
        }
        if (any) {
            player.level().playSound(null, player.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.8F, 1.2F);
            // 枠へは自動でセットしない（空けておいた枠が勝手に埋まるため）。スキル画面から自分でセットする
        }
        sync(player);
    }

    // ---------------- 画面に送る ----------------

    private static String combatJobPath(ServerPlayer player) {
        var job = com.chigusa.jsncraft.job.JobService.data(player).getJob(com.chigusa.jsncraft.job.JobType.COMBAT);
        return job == null ? "" : job.getPath();
    }

    public static void sync(ServerPlayer player) {
        PlayerSkillData d = data(player);
        PlayerJobData jobs = JobService.data(player);
        List<SkillView> views = new ArrayList<>();
        for (ResourceLocation jobId : SkillBoardService.allActiveBoards(jobs)) {
            JobDefinition def = JobManager.INSTANCE.get(jobId);
            if (def == null) continue;
            for (JobDefinition.SkillUnlock u : def.skills()) {
                SkillDefinition s = SkillManager.INSTANCE.get(u.skill());
                if (s == null) continue;
                SkillDefinition e = effective(player, u.skill(), s); // ボードの強化を反映した値を見せる
                Component shownName = s.name();
                Component shownDesc = s.description();
                if (jobs.level(jobId) >= u.level()) {
                    Component evo = SkillBoardService.evolvedName(player, u.skill(), s.name());
                    if (evo != null) shownName = evo.copy();
                    if (!SkillBoardService.skillMods(player, u.skill()).isEmpty())
                        shownName = shownName.copy().append(Component.literal(" ✦").withStyle(ChatFormatting.GOLD));   // ボードで強化中のしるし
                    shownDesc = effectiveText(s, e, SkillBoardService.skillMods(player, u.skill()));
                }
                views.add(new SkillView(u.skill().toString(), shownName, shownDesc, s.icon(), s.isActive(), u.level(),
                        def.name(), jobs.level(jobId) >= u.level(), e.stamina(), e.mana(), e.cooldown(),
                        s.effect(), (float) e.radius(), e.castTime()));
            }
        }
        long now = player.level().getGameTime();
        // 使えるページの枠だけ送る（クライアントは枠の数からページ数を知る）
        List<String> slots = new ArrayList<>(d.slots.subList(0, Math.min(d.slots.size(), usableSlots(player))));
        List<Float> left = new ArrayList<>();
        for (String id : slots) left.add(Math.max(0, d.readyAt.getOrDefault(id, 0L) - now) / 20F);
        PacketDistributor.sendToPlayer(player, new SkillPayloads.State(views, slots, left, combatJobPath(player)));
    }

    /** 説明文の数字を、ボードで強化した後の値に書きかえる（時間・N×N の範囲・半径） */
    private static Component effectiveText(SkillDefinition base, SkillDefinition eff, Map<String, Double> mods) {
        String d = base.description().getString();
        if (mods.isEmpty()) return base.description();
        if (eff.duration() != base.duration() && base.duration() > 0)
            d = d.replace(num(base.duration()) + "秒", num(eff.duration()) + "秒");
        if (eff.amplifier() != base.amplifier() && base.amplifier() > 0) {
            int a = base.amplifier() * 2 + 1, b = eff.amplifier() * 2 + 1;
            d = d.replace(a + "×" + a, b + "×" + b);
            d = d.replace(base.amplifier() + "ずつ", eff.amplifier() + "ずつ");   // 例：マナを15ずつ → 25ずつ
        }
        if (eff.radius() != base.radius() && base.radius() > 0)
            d = d.replace("半径" + num(base.radius()), "半径" + num(eff.radius()));
        MutableComponent out = Component.literal(d);
        // ボードでかかっている強化を全部並べる
        StringBuilder sb = new StringBuilder("\n✦ボード強化：");
        boolean first = true;
        for (var m : mods.entrySet()) {
            if (m.getValue() == 0) continue;
            sb.append(first ? "" : "・").append(SkillBoardService.modText(m.getKey(), m.getValue()));
            first = false;
        }
        if (!first) out.append(Component.literal(sb.toString()).withStyle(ChatFormatting.GOLD));
        return out;
    }

    private static String num(double v) {
        return v == Math.rint(v) ? String.valueOf((long) v) : String.valueOf(Math.round(v * 10) / 10.0);
    }

    private SkillService() {}
}
