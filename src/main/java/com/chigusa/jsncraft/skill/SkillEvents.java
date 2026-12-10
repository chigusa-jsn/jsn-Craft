package com.chigusa.jsncraft.skill;

import com.chigusa.jsncraft.JsnCraft;
import com.chigusa.jsncraft.job.JobService;
import com.chigusa.jsncraft.quest.QuestService;
import com.chigusa.jsncraft.stat.ResourceService;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** パッシブスキルの効果と、スキルまわりの細かい処理。 */
@EventBusSubscriber(modid = JsnCraft.MODID)
public final class SkillEvents {

    /** 一刀伐採で一度に倒せる原木の数 */
    private static final int MAX_LOGS = 96;

    @SubscribeEvent
    public static void onReload(AddReloadListenerEvent event) {
        event.addListener(SkillManager.INSTANCE);
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        SkillEffects.tickBuffs(event.getServer());
        SkillService.tickCasts(event.getServer());
        if (event.getServer().getTickCount() % 40 == 0) tickAuras(event.getServer());
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            SkillService.sync(p);
        }
    }

    /** オーラ：近くのパーティーの仲間（と自分）に、ポーション効果をかけ続ける（2秒ごと） */
    private static void tickAuras(net.minecraft.server.MinecraftServer server) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            SkillDefinition aura = SkillService.passive(p, "aura");
            if (aura == null || !p.isAlive()) continue;
            ResourceLocation id = ResourceLocation.tryParse(aura.target());
            var effect = id == null ? java.util.Optional.<net.minecraft.core.Holder.Reference<net.minecraft.world.effect.MobEffect>>empty()
                    : BuiltInRegistries.MOB_EFFECT.getHolder(id);
            if (effect.isEmpty()) continue;
            var party = com.chigusa.jsncraft.party.PartyManager.partyOf(p);
            for (ServerPlayer other : p.serverLevel().players()) {
                boolean ally = other == p || (party != null && party.members.contains(other.getUUID()));
                if (!ally || other.distanceTo(p) > aura.radius()) continue;
                other.addEffect(new net.minecraft.world.effect.MobEffectInstance(effect.get(), 60, Math.max(0, aura.amplifier()), true, false, true));
            }
            com.chigusa.jsncraft.vfx.Vfx.ring(p.serverLevel(), p.position(), (float) aura.radius() * 0.6F, 16, com.chigusa.jsncraft.vfx.Vfx.GOLD);
        }
    }

    // ---------------- 戦闘のパッシブ ----------------

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onDamage(LivingIncomingDamageEvent event) {
        // 受け流し：かまえている間の近接攻撃を無効にして反撃
        if (event.getEntity() instanceof ServerPlayer victim
                && event.getSource().getDirectEntity() instanceof LivingEntity attacker && attacker != victim) {
            PlayerSkillData pd = SkillService.data(victim);
            if (victim.level().getGameTime() <= pd.parryUntil) {
                event.setCanceled(true);
                SkillEffects.counter(victim, attacker);
                return;
            }
        }

        // 見切り：近接攻撃をたまにかわす
        if (event.getEntity() instanceof ServerPlayer victim
                && event.getSource().getDirectEntity() instanceof LivingEntity attacker && attacker != victim) {
            SkillDefinition dodge = SkillService.passive(victim, "dodge");
            if (dodge != null && victim.getRandom().nextDouble() < dodge.chance()) {
                event.setCanceled(true);
                victim.serverLevel().sendParticles(ParticleTypes.CLOUD, victim.getX(), victim.getY() + 1, victim.getZ(), 12, 0.4, 0.5, 0.4, 0.04);
                victim.serverLevel().sendParticles(ParticleTypes.ENCHANTED_HIT, victim.getX(), victim.getY() + 1.2, victim.getZ(), 10, 0.4, 0.5, 0.4, 0.2);
                victim.level().playSound(null, victim.blockPosition(), SoundEvents.PLAYER_ATTACK_NODAMAGE, SoundSource.PLAYERS, 1.2F, 1.4F);
                victim.level().playSound(null, victim.blockPosition(), SoundEvents.ARROW_HIT_PLAYER, SoundSource.PLAYERS, 0.6F, 1.8F);
                victim.displayClientMessage(net.minecraft.network.chat.Component.literal("✦ 見切り！ ✦")
                        .withStyle(net.minecraft.ChatFormatting.AQUA, net.minecraft.ChatFormatting.BOLD), true);
                return;
            }
        }

        // 自分の近接攻撃が強くなる系
        if (event.getSource().getEntity() instanceof ServerPlayer player && event.getSource().getDirectEntity() == player) {
            float amount = event.getAmount();
            // HP満タンで攻撃アップ（chance を書けば「HPが○%以上」に緩められる）
            SkillDefinition full = SkillService.passive(player, "full_hp_bonus");
            double fullLine = full != null && full.chance() > 0 ? full.chance() : 1.0;
            if (full != null && player.getHealth() >= player.getMaxHealth() * fullLine - 0.01) amount *= (float) (1 + full.power());
            // 背水の陣：HPが少ないほど強い
            SkillDefinition last = SkillService.passive(player, "last_stand");
            if (last != null && player.getHealth() <= player.getMaxHealth() * last.chance()) {
                amount *= (float) (1 + last.power());
                com.chigusa.jsncraft.vfx.Vfx.sparks(player.serverLevel(), event.getEntity().getBoundingBox().getCenter(), 6);
            }
            // 連撃：○回目ごとの一撃が強い
            SkillDefinition combo = SkillService.passive(player, "combo");
            if (combo != null) {
                PlayerSkillData cd = SkillService.data(player);
                cd.comboCount++;
                int every = Math.max(2, combo.amplifier() > 0 ? combo.amplifier() : 3);
                if (cd.comboCount % every == 0) {
                    amount *= (float) (1 + combo.power());
                    HitFlags.CRIT.set(true);
                    com.chigusa.jsncraft.vfx.Vfx.slash(player.serverLevel(), event.getEntity().getBoundingBox().getCenter(), 1.4F,
                            com.chigusa.jsncraft.vfx.Vfx.WHITE, 120);
                }
            }
            // 踏み込み直後の一撃
            PlayerSkillData d = SkillService.data(player);
            if (d.empowered > 0 && player.level().getGameTime() <= d.empoweredUntil) {
                amount *= (float) (1 + d.empowered);
                player.crit(event.getEntity());
                d.empowered = 0;
                HitFlags.CRIT.set(true);
                com.chigusa.jsncraft.vfx.Vfx.sparks(player.serverLevel(), event.getEntity().getBoundingBox().getCenter(), 16);
                com.chigusa.jsncraft.vfx.Vfx.slash(player.serverLevel(), event.getEntity().getBoundingBox().getCenter(), 1.6F,
                        com.chigusa.jsncraft.vfx.Vfx.GOLD, 30);
            }
            event.setAmount(amount);

            // ここから先は、ふつうの近接攻撃のときだけ（スキルの攻撃で連鎖しないように）
            if (!HitFlags.SKILL.get()) onMeleeExtras(player, event.getEntity(), amount);
        }

        // 光の盾（バリア）：殴られたとき、たまに吸収ハートを得る
        if (event.getEntity() instanceof ServerPlayer victim && event.getAmount() > 0) {
            SkillDefinition barrier = SkillService.passive(victim, "barrier");
            if (barrier != null && victim.getRandom().nextDouble() < barrier.chance()) {
                float max = (float) (barrier.power() * 2);
                victim.setAbsorptionAmount(Math.min(max, victim.getAbsorptionAmount() + (float) barrier.power()));
                com.chigusa.jsncraft.vfx.Vfx.ring(victim.serverLevel(), victim.position(), 1.8F, 10, com.chigusa.jsncraft.vfx.Vfx.WHITE);
                victim.level().playSound(null, victim.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.8F);
            }
        }
    }

    /** 近接攻撃のおまけ：追撃・炎刃・凍刃 */
    private static void onMeleeExtras(ServerPlayer player, LivingEntity target, float amount) {
        var level = player.serverLevel();
        SkillDefinition pursuit = SkillService.passive(player, "pursuit");
        if (pursuit != null && player.getRandom().nextDouble() < pursuit.chance()) {
            float dmg = (float) (SkillEffects.attackDamage(player) * pursuit.power());
            // 少し遅れて追いかける斬撃
            level.getServer().execute(() -> {
                if (!target.isAlive()) return;
                SkillEffects.hit(player, target, dmg);
                com.chigusa.jsncraft.vfx.Vfx.slash(level, target.getBoundingBox().getCenter(), 1.5F, com.chigusa.jsncraft.vfx.Vfx.AZURE,
                        player.getRandom().nextInt(180));
                level.playSound(null, target.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.7F, 1.5F);
            });
        }
        SkillDefinition ignite = SkillService.passive(player, "ignite");
        if (ignite != null && player.getRandom().nextDouble() < ignite.chance()) {
            target.igniteForSeconds((float) Math.max(1, ignite.duration()));
            level.sendParticles(ParticleTypes.FLAME, target.getX(), target.getY() + 1, target.getZ(), 12, 0.3, 0.4, 0.3, 0.03);
            com.chigusa.jsncraft.vfx.Vfx.slash(level, target.getBoundingBox().getCenter(), 1.3F, com.chigusa.jsncraft.vfx.Vfx.RED, 60);
        }
        SkillDefinition frost = SkillService.passive(player, "frost");
        if (frost != null && player.getRandom().nextDouble() < frost.chance()) {
            target.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN,
                    (int) Math.round(Math.max(1, frost.duration()) * 20), Math.max(0, frost.amplifier())));
            level.sendParticles(ParticleTypes.SNOWFLAKE, target.getX(), target.getY() + 1, target.getZ(), 15, 0.3, 0.5, 0.3, 0.02);
            com.chigusa.jsncraft.vfx.Vfx.slash(level, target.getBoundingBox().getCenter(), 1.3F, com.chigusa.jsncraft.vfx.Vfx.WHITE, 120);
        }
    }

    /** 不屈：やられるダメージを受けても、HP1で耐える（cooldown 秒に1回） */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onFinalDamage(net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Pre event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (event.getNewDamage() < player.getHealth()) return;
        SkillDefinition endure = SkillService.passive(player, "endure");
        if (endure == null) return;
        PlayerSkillData d = SkillService.data(player);
        long now = player.level().getGameTime();
        if (now < d.endureReadyAt) return;
        d.endureReadyAt = now + Math.round(Math.max(1, endure.cooldown()) * 20);
        event.setNewDamage(Math.max(0, player.getHealth() - 1));
        player.serverLevel().sendParticles(ParticleTypes.TOTEM_OF_UNDYING, player.getX(), player.getY() + 1, player.getZ(), 40, 0.4, 0.8, 0.4, 0.3);
        com.chigusa.jsncraft.vfx.Vfx.ring(player.serverLevel(), player.position(), 3.0F, 14, com.chigusa.jsncraft.vfx.Vfx.GOLD);
        player.level().playSound(null, player.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.6F, 1.3F);
        player.displayClientMessage(net.minecraft.network.chat.Component.literal("✦ 不屈！ ✦")
                .withStyle(net.minecraft.ChatFormatting.GOLD, net.minecraft.ChatFormatting.BOLD), true);
    }

    /** 戦意高揚：敵を倒すとSTが回復 */
    @SubscribeEvent
    public static void onKill(net.neoforged.neoforge.event.entity.living.LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer player) || event.getEntity() instanceof net.minecraft.world.entity.player.Player) return;
        SkillDefinition high = SkillService.passive(player, "battle_high");
        if (high == null) return;
        var r = ResourceService.get(player);
        r.stamina = (float) Math.min(ResourceService.maxStamina(player), r.stamina + high.power());
        com.chigusa.jsncraft.vfx.Vfx.ring(player.serverLevel(), player.position(), 1.4F, 8, com.chigusa.jsncraft.vfx.Vfx.GOLD);
    }

    // ---------------- 生活のパッシブ ----------------

    /** 一刀伐採：しゃがみながら原木を切ると、つながった原木を丸ごと倒す（1本ごとにスタミナを使う） */
    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (com.chigusa.jsncraft.mining.MiningService.probing()) return;   // 保護の確認だけのイベント
        if (!(event.getPlayer() instanceof ServerPlayer player) || player.isCreative()) return;
        BlockState state = event.getState();
        if (!state.is(BlockTags.LOGS)) return;
        ServerLevel level = (ServerLevel) event.getLevel();
        BlockPos origin = event.getPos();

        SkillDefinition feller = player.isShiftKeyDown() ? SkillService.passive(player, "tree_feller") : null;
        List<BlockPos> felled = new ArrayList<>();
        if (feller != null) {
            // 倒せる本数は amplifier（ボードで増やせる）
            felled = findTree(level, origin, state.getBlock(), feller.amplifier() > 0 ? feller.amplifier() : MAX_LOGS);
            int cut = 0;
            for (BlockPos pos : felled) {
                if (!ResourceService.tryUseStamina(player, feller.stamina())) {
                    player.displayClientMessage(net.minecraft.network.chat.Component.literal("スタミナ切れ！"), true);
                    break;
                }
                BlockState s = level.getBlockState(pos);
                if (!com.chigusa.jsncraft.mining.MiningService.mayBreak(player, pos)) continue;
                level.destroyBlock(pos, true, player);
                // 経験値と依頼も、1本ずつ数える
                JobService.onAction(player, rule -> rule.action().equals("break_block") && rule.matchesBlock(s));
                QuestService.onBreak(player, s);
                cut++;
            }
            if (cut > 0) {
                player.getMainHandItem().hurtAndBreak(Math.max(1, cut / 4), player, net.minecraft.world.entity.EquipmentSlot.MAINHAND);
                level.playSound(null, origin, SoundEvents.WOOD_BREAK, SoundSource.BLOCKS, 1.0F, 0.6F);
            }
        }

        // 植林の心得：根元を切ったら苗木を植え直す
        SkillDefinition replant = SkillService.passive(player, "replant");
        if (replant != null && level.getBlockState(origin.below()).is(BlockTags.DIRT)) {
            Block sapling = saplingFor(state.getBlock());
            if (sapling != null) {
                level.getServer().execute(() -> {
                    if (level.getBlockState(origin).isAir()) level.setBlockAndUpdate(origin, sapling.defaultBlockState());
                });
            }
        }
    }

    /** つながった同じ種類の原木を探す（斜めも含む、上と横方向へ） */
    static List<BlockPos> findTree(ServerLevel level, BlockPos origin, Block log, int limit) {
        List<BlockPos> out = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        queue.add(origin);
        seen.add(origin);
        while (!queue.isEmpty() && out.size() < limit) {
            BlockPos p = queue.poll();
            for (int dx = -1; dx <= 1; dx++) for (int dy = 0; dy <= 1; dy++) for (int dz = -1; dz <= 1; dz++) {
                BlockPos n = p.offset(dx, dy, dz);
                if (seen.add(n) && level.getBlockState(n).is(log)) {
                    out.add(n);
                    queue.add(n);
                }
            }
        }
        return out;
    }

    /** 年輪：原木を続けて切るほど、職業経験値のおまけが増える（3秒あくとリセット） */
    @SubscribeEvent
    public static void onLogStreak(BlockEvent.BreakEvent event) {
        if (com.chigusa.jsncraft.mining.MiningService.probing()) return;   // 保護の確認だけのイベント
        if (!(event.getPlayer() instanceof ServerPlayer player) || player.isCreative()) return;
        if (!event.getState().is(BlockTags.LOGS)) return;
        SkillDefinition rings = SkillService.passive(player, "streak_xp");
        if (rings == null) return;
        PlayerSkillData d = SkillService.data(player);
        long now = player.level().getGameTime();
        d.streak = now - d.lastStreakTick <= 60 ? d.streak + 1 : 1;
        d.lastStreakTick = now;
        int max = rings.amplifier() > 0 ? rings.amplifier() : 10;
        int bonus = (int) Math.round(Math.min(d.streak, max) * rings.power());
        ResourceLocation life = JobService.data(player).getJob(com.chigusa.jsncraft.job.JobType.LIFE);
        if (bonus > 0 && life != null) JobService.addXp(player, life, bonus);
    }

    /** 黄金の果実：葉っぱを壊すと、たまに金のリンゴ */
    @SubscribeEvent
    public static void onLeafDrops(BlockDropsEvent event) {
        if (!(event.getBreaker() instanceof ServerPlayer player)) return;
        if (!event.getState().is(BlockTags.LEAVES)) return;
        SkillDefinition fruit = SkillService.passive(player, "golden_fruit");
        if (fruit == null || player.getRandom().nextDouble() >= fruit.chance()) return;
        BlockPos p = event.getPos();
        event.getDrops().add(new ItemEntity(event.getLevel(), p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5,
                new ItemStack(net.minecraft.world.item.Items.GOLDEN_APPLE)));
        event.getLevel().sendParticles(ParticleTypes.WAX_ON, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, 10, 0.3, 0.3, 0.3, 0.1);
    }

    /** 樹皮の鎧：近くに原木がたくさんある（森の中）と、受けるダメージが減る */
    @SubscribeEvent
    public static void onBarkArmor(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        SkillDefinition bark = SkillService.passive(player, "bark_armor");
        if (bark == null) return;
        int logs = 0;
        BlockPos c = player.blockPosition();
        for (BlockPos p : BlockPos.betweenClosed(c.offset(-4, -1, -4), c.offset(4, 3, 4))) {
            if (player.level().getBlockState(p).is(BlockTags.LOGS) && ++logs >= 6) break;
        }
        if (logs >= 6) event.setAmount((float) (event.getAmount() * (1 - Math.min(0.6, bark.power()))));
    }

    /** オークの原木 → オークの苗木 のように名前から探す */
    private static Block saplingFor(Block log) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(log);
        String path = id.getPath().replace("stripped_", "").replace("_log", "_sapling").replace("_wood", "_sapling");
        ResourceLocation sid = ResourceLocation.fromNamespaceAndPath(id.getNamespace(), path);
        return BuiltInRegistries.BLOCK.containsKey(sid) ? BuiltInRegistries.BLOCK.get(sid) : null;
    }

    /** 森の恵みなど：決まったブロックを壊したとき、たまにドロップが増える（target にタグ） */
    @SubscribeEvent
    public static void onDrops(BlockDropsEvent event) {
        if (!(event.getBreaker() instanceof ServerPlayer player)) return;
        SkillDefinition extra = SkillService.passive(player, "extra_drop");
        if (extra == null || !matches(extra.target(), event.getState())) return;
        if (player.getRandom().nextDouble() >= extra.chance()) return;
        List<ItemEntity> add = new ArrayList<>();
        for (ItemEntity drop : event.getDrops()) {
            ItemStack copy = drop.getItem().copy();
            add.add(new ItemEntity(event.getLevel(), drop.getX(), drop.getY(), drop.getZ(), copy));
        }
        event.getDrops().addAll(add);
        event.getLevel().sendParticles(ParticleTypes.HAPPY_VILLAGER, event.getPos().getX() + 0.5, event.getPos().getY() + 0.5,
                event.getPos().getZ() + 0.5, 5, 0.3, 0.3, 0.3, 0);
    }

    private static boolean matches(String target, BlockState state) {
        if (target.isEmpty() || target.equals("*")) return true;
        if (target.startsWith("#")) {
            ResourceLocation tag = ResourceLocation.tryParse(target.substring(1));
            return tag != null && state.is(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.BLOCK, tag));
        }
        return target.equals(BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString());
    }

    private SkillEvents() {}
}
