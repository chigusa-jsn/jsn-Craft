package com.chigusa.jsncraft.secret;

import com.chigusa.jsncraft.JsnCraft;
import com.chigusa.jsncraft.data.ModAttachments;
import com.chigusa.jsncraft.job.JobDefinition;
import com.chigusa.jsncraft.job.JobManager;
import com.chigusa.jsncraft.job.JobService;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * かくし職業のしくみ。
 *  ・解放するまで：転職の画面・/job list・/job change・工房・進化台・JEI・図鑑のどこにも出ない
 *  ・解放の条件は職業の json の "secret"（Secret）。鍵のアイテムを右クリックすると進み具合が見え、そろっていれば解放
 *  ・だれが解放したかはサーバーが覚えていて、本人の画面にだけ「解放した職業」を送る
 */
@EventBusSubscriber(modid = JsnCraft.MODID)
public final class Secrets {

    public static final ResourceLocation NECROMANCER = JsnCraft.id("necromancer");

    public static SecretData data(Player p) {
        return p.getData(ModAttachments.SECRETS);
    }

    /** その人に見せてよい職業か（かくし職業なら解放済みのときだけ） */
    public static boolean visible(Player p, ResourceLocation id, JobDefinition def) {
        return def == null || !def.hidden() || unlocked(p, id);
    }

    public static boolean visible(Player p, ResourceLocation id) {
        return visible(p, id, JobManager.INSTANCE.get(id));
    }

    /** 解放したか。サーバーでは記録、クライアントでは届いた一覧を見る */
    public static boolean unlocked(Player p, ResourceLocation id) {
        if (p == null) return false;
        if (p.level().isClientSide) return SecretSyncPayload.client.contains(id.toString());
        return data(p).unlocked(id.toString());
    }

    // ---------------- 条件を数える ----------------

    private static String killKey(ResourceLocation job) {
        return "kill|" + job;
    }

    /** 敵を倒したとき（相棒・しもべが倒した分も） */
    public static void onKill(ServerPlayer p, LivingEntity victim) {
        SecretData d = data(p);
        for (Map.Entry<ResourceLocation, JobDefinition> e : JobManager.INSTANCE.all().entrySet()) {
            JobDefinition def = e.getValue();
            if (def.secret().isEmpty() || d.unlocked(e.getKey().toString())) continue;
            Secret s = def.secret().get();
            if (s.kill().isEmpty()) continue;
            Secret.Kill k = s.kill().get();
            if (!new JobDefinition.XpRule("kill_entity", k.target(), 0).matchesEntity(victim)) continue;
            String key = killKey(e.getKey());
            if (d.count(key) >= k.count()) continue;
            int n = d.add(key, 1);
            for (Secret.Whisper w : s.whispers()) {
                if (n >= w.kills() && d.flag("whisper|" + e.getKey() + "|" + w.kills())) {
                    p.sendSystemMessage(Component.literal(w.text()).withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC));
                    p.playNotifySound(SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1.0F, 0.6F);
                }
            }
        }
    }

    private static int bestLevel(ServerPlayer p, Secret.JobAny j) {
        int best = 0;
        for (ResourceLocation id : j.jobs()) best = Math.max(best, JobService.data(p).level(id));
        return best;
    }

    /** 条件がぜんぶそろったか（鍵のアイテムは使っているので数えない） */
    public static boolean ready(ServerPlayer p, ResourceLocation job, Secret s) {
        if (s.kill().isPresent() && data(p).count(killKey(job)) < s.kill().get().count()) return false;
        return s.jobAny().isEmpty() || bestLevel(p, s.jobAny().get()) >= s.jobAny().get().level();
    }

    /** 本を開いたときの進み具合（まだ見せない条件は「？？？」） */
    public static List<Component> progress(ServerPlayer p, ResourceLocation job, Secret s) {
        List<Component> out = new ArrayList<>();
        if (s.kill().isPresent()) {
            Secret.Kill k = s.kill().get();
            int n = Math.min(k.count(), data(p).count(killKey(job)));
            boolean ok = n >= k.count();
            String label = ok || k.hiddenLabel().isEmpty() ? k.label() : k.hiddenLabel();
            out.add(Component.literal((ok ? "  ✔ " : "  ・ ") + label + "　" + n + " / " + k.count())
                    .withStyle(ok ? ChatFormatting.GREEN : ChatFormatting.GRAY));
        }
        if (s.jobAny().isPresent()) {
            Secret.JobAny j = s.jobAny().get();
            int lv = bestLevel(p, j);
            boolean ok = lv >= j.level();
            boolean shown = ok || lv >= j.revealLevel();
            out.add(Component.literal((ok ? "  ✔ " : "  ・ ") + (shown ? j.label() : "？？？の心得") + "　Lv" + j.level()
                    + (shown && !ok ? "（今 Lv" + lv + "）" : "")).withStyle(ok ? ChatFormatting.GREEN : ChatFormatting.GRAY));
        }
        return out;
    }

    /** 鍵のアイテムを使った。使い終わったら（燃えたら）true */
    public static boolean useKey(ServerPlayer p, ItemStack stack) {
        ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
        for (Map.Entry<ResourceLocation, JobDefinition> e : JobManager.INSTANCE.all().entrySet()) {
            JobDefinition def = e.getValue();
            if (def.secret().isEmpty()) continue;
            Secret s = def.secret().get();
            if (s.item().isEmpty() || !s.item().get().equals(itemId)) continue;
            if (data(p).unlocked(e.getKey().toString())) {
                p.displayClientMessage(Component.literal("…もう契約は済んでいる。本は静かに眠っている").withStyle(ChatFormatting.DARK_PURPLE), true);
                return false;
            }
            if (!ready(p, e.getKey(), s)) {
                p.sendSystemMessage(Component.literal("── 古い文字が、かすかに光っている ──").withStyle(ChatFormatting.DARK_PURPLE));
                for (Component c : progress(p, e.getKey(), s)) p.sendSystemMessage(c);
                p.playNotifySound(SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0F, 0.7F);
                return false;
            }
            unlock(p, e.getKey(), def, true);
            return true;
        }
        p.displayClientMessage(Component.literal("…何も起こらない").withStyle(ChatFormatting.GRAY), true);
        return false;
    }

    /** 解放する（演出つき）。gift があれば渡す */
    public static void unlock(ServerPlayer p, ResourceLocation job, JobDefinition def, boolean fx) {
        if (!data(p).unlock(job.toString())) return;
        if (fx) {
            Secret s = def.secret().orElse(null);
            p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 80, 0, false, false));
            p.serverLevel().sendParticles(ParticleTypes.SOUL, p.getX(), p.getY() + 1, p.getZ(), 60, 0.8, 1.0, 0.8, 0.05);
            p.serverLevel().sendParticles(ParticleTypes.SOUL_FIRE_FLAME, p.getX(), p.getY() + 0.2, p.getZ(), 40, 1.2, 0.1, 1.2, 0.02);
            p.level().playSound(null, p.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 0.5F, 0.6F);
            p.sendSystemMessage(Component.literal(s != null ? s.unlockText() : "…封印が解かれた").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC));
            p.sendSystemMessage(Component.literal("★ かくし職業「").withStyle(ChatFormatting.LIGHT_PURPLE).append(def.name().copy())
                    .append(Component.literal("」が解放された！ 転職の神官で転職できる").withStyle(ChatFormatting.LIGHT_PURPLE)));
            if (s != null && s.gift().isPresent()) {
                Item it = BuiltInRegistries.ITEM.get(s.gift().get());
                if (it != Items.AIR) {
                    ItemStack g = new ItemStack(it);
                    if (!p.getInventory().add(g)) p.drop(g, false);
                }
            }
        }
        sync(p);
    }

    /** 初めてそのかくし職業に転職したとき：first_gift を渡す（一度だけ） */
    public static void onFirstChange(ServerPlayer p, ResourceLocation job, JobDefinition def) {
        if (def.secret().isEmpty() || def.secret().get().firstGift().isEmpty()) return;
        if (!data(p).flag("first_gift|" + job)) return;
        for (ResourceLocation id : def.secret().get().firstGift()) {
            Item it = BuiltInRegistries.ITEM.get(id);
            if (it == Items.AIR) continue;
            ItemStack g = new ItemStack(it);
            if (!p.getInventory().add(g)) p.drop(g, false);
        }
        p.sendSystemMessage(Component.literal("✦ 死者たちから、見習いの装束を受け取った").withStyle(ChatFormatting.DARK_PURPLE));
        p.playNotifySound(SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.PLAYERS, 1.0F, 0.7F);
    }

    public static void lock(ServerPlayer p, ResourceLocation job) {
        if (data(p).lock(job.toString())) sync(p);
    }

    // ---------------- 本人に送る ----------------

    public static void sync(ServerPlayer p) {
        PacketDistributor.sendToPlayer(p, new SecretSyncPayload(new ArrayList<>(data(p).unlockedSet())));
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) sync(p);
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) sync(p);
    }

    // ---------------- 管理者のコマンド ----------------

    /**
     * /jsnsecret status <プレイヤー>          解放した職業と、条件の進み具合
     * /jsnsecret unlock <プレイヤー> <職業>   解放する（演出なし）
     * /jsnsecret lock <プレイヤー> <職業>     解放を取り消す
     */
    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent e) {
        var jobArg = Commands.argument("job", StringArgumentType.word()).suggests((ctx, b) -> SharedSuggestionProvider.suggest(
                JobManager.INSTANCE.all().entrySet().stream().filter(x -> x.getValue().hidden()).map(x -> x.getKey().getPath()), b));
        e.getDispatcher().register(Commands.literal("jsnsecret").requires(s -> s.hasPermission(2))
                .then(Commands.literal("status").then(Commands.argument("player", EntityArgument.player()).executes(ctx -> {
                    ServerPlayer p = EntityArgument.getPlayer(ctx, "player");
                    MutableComponent out = Component.literal("=== " + p.getName().getString() + " のかくし職業 ===").withStyle(ChatFormatting.LIGHT_PURPLE);
                    for (var x : JobManager.INSTANCE.all().entrySet()) {
                        if (x.getValue().secret().isEmpty()) continue;
                        boolean u = data(p).unlocked(x.getKey().toString());
                        out.append(Component.literal("\n").append(x.getValue().name().copy())
                                .append(Component.literal(u ? "  解放済み" : "  まだ").withStyle(u ? ChatFormatting.GREEN : ChatFormatting.GRAY)));
                        if (!u) for (Component c : progress(p, x.getKey(), x.getValue().secret().get())) out.append(Component.literal("\n")).append(c);
                    }
                    ctx.getSource().sendSuccess(() -> out, false);
                    return 1;
                })))
                .then(Commands.literal("unlock").then(Commands.argument("player", EntityArgument.player()).then(jobArg.executes(ctx -> {
                    ServerPlayer p = EntityArgument.getPlayer(ctx, "player");
                    ResourceLocation id = JsnCraft.id(StringArgumentType.getString(ctx, "job"));
                    JobDefinition def = JobManager.INSTANCE.get(id);
                    if (def == null || !def.hidden()) {
                        ctx.getSource().sendFailure(Component.literal("かくし職業ではありません: " + id));
                        return 0;
                    }
                    unlock(p, id, def, false);
                    ctx.getSource().sendSuccess(() -> Component.literal(p.getName().getString() + " の「" + def.name().getString() + "」を解放しました"), true);
                    return 1;
                }))))
                .then(Commands.literal("lock").then(Commands.argument("player", EntityArgument.player())
                        .then(Commands.argument("job", StringArgumentType.word()).executes(ctx -> {
                            ServerPlayer p = EntityArgument.getPlayer(ctx, "player");
                            ResourceLocation id = JsnCraft.id(StringArgumentType.getString(ctx, "job"));
                            lock(p, id);
                            ctx.getSource().sendSuccess(() -> Component.literal(p.getName().getString() + " の " + id.getPath() + " の解放を取り消しました"), true);
                            return 1;
                        })))));
    }

    private Secrets() {}
}
