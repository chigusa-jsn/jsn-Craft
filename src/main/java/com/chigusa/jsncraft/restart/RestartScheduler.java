package com.chigusa.jsncraft.restart;

import com.chigusa.jsncraft.JsnCraft;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * サーバーの再起動のお知らせ。
 * ・毎日決まった時間（config/jsn_craft/restart.json の daily、日本時間）
 * ・OP のコマンド：/restart <分> ・ /restart at 05:00 ・ /restart cancel ・ /restart skip ・ /restart status
 * 30・10・5・3・1分前と30秒前にチャットでお知らせ、10秒前からカウントダウン。
 * 時間になったら全部セーブして、みんなにメッセージを出してからサーバーを止める（起動はサーバー側の自動再起動にまかせる）。
 */
@EventBusSubscriber(modid = JsnCraft.MODID)
public final class RestartScheduler {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    // 設定
    private static ZoneId zone = ZoneId.of("Asia/Tokyo");
    private static List<LocalTime> daily = new ArrayList<>(List.of(LocalTime.of(2, 0), LocalTime.of(10, 0), LocalTime.of(18, 0)));
    private static List<Integer> warnMinutes = new ArrayList<>(List.of(30, 10, 5, 3, 1));
    private static boolean stopServer = true;
    private static String kickMessage = "サーバーを再起動しています。少ししたら、また入ってね！";

    /** コマンドで決めた再起動（なければ null） */
    private static ZonedDateTime manual;
    /** この時刻の毎日の再起動は飛ばす */
    private static ZonedDateTime skipped;
    /** 今ねらっている時刻と、もう出したお知らせ（秒） */
    private static ZonedDateTime target;
    private static final Set<Long> said = new HashSet<>();
    private static boolean stopping;

    private static Path file() {
        return FMLPaths.CONFIGDIR.get().resolve("jsn_craft").resolve("restart.json");
    }

    @SubscribeEvent
    public static void onStarted(ServerStartedEvent e) {
        load();
        manual = null;
        skipped = null;
        target = null;
        said.clear();
        stopping = false;
    }

    private static void load() {
        try {
            Path f = file();
            if (!Files.exists(f)) {
                Files.createDirectories(f.getParent());
                JsonObject o = new JsonObject();
                o.addProperty("_説明", "毎日の再起動の時間（timezone の時刻）。お知らせは warn_minutes 分前と30秒前、10秒前からカウントダウン。stop_server が false なら、お知らせだけで止めない");
                o.addProperty("timezone", zone.getId());
                var arr = new com.google.gson.JsonArray();
                for (LocalTime t : daily) arr.add(t.toString());
                o.add("daily", arr);
                var w = new com.google.gson.JsonArray();
                for (int m : warnMinutes) w.add(m);
                o.add("warn_minutes", w);
                o.addProperty("stop_server", stopServer);
                o.addProperty("kick_message", kickMessage);
                Files.writeString(f, GSON.toJson(o));
                return;
            }
            JsonObject o = GSON.fromJson(Files.readString(f), JsonObject.class);
            if (o.has("timezone")) zone = ZoneId.of(o.get("timezone").getAsString());
            if (o.has("daily")) {
                daily = new ArrayList<>();
                for (var el : o.getAsJsonArray("daily")) daily.add(LocalTime.parse(el.getAsString()));
            }
            if (o.has("warn_minutes")) {
                warnMinutes = new ArrayList<>();
                for (var el : o.getAsJsonArray("warn_minutes")) warnMinutes.add(el.getAsInt());
            }
            if (o.has("stop_server")) stopServer = o.get("stop_server").getAsBoolean();
            if (o.has("kick_message")) kickMessage = o.get("kick_message").getAsString();
        } catch (Exception ex) {
            JsnCraft.LOGGER.warn("restart.json を読めなかったので、ふつうの設定で動かします", ex);
        }
    }

    /** 次の再起動の時刻（コマンドのものと、毎日のもので早いほう） */
    private static ZonedDateTime next(ZonedDateTime now) {
        ZonedDateTime best = manual != null && manual.isAfter(now.minusSeconds(2)) ? manual : null;
        for (LocalTime t : daily) {
            ZonedDateTime d = now.toLocalDate().atTime(t).atZone(zone);
            if (!d.isAfter(now.minusSeconds(2))) d = d.plusDays(1);
            if (skipped != null && d.isEqual(skipped)) continue;
            if (best == null || d.isBefore(best)) best = d;
        }
        return best;
    }

    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post e) {
        MinecraftServer server = e.getServer();
        if (stopping || server.getTickCount() % 20 != 0) return;
        ZonedDateTime now = ZonedDateTime.now(zone);
        ZonedDateTime t = next(now);
        if (t == null) return;
        if (target == null || !target.isEqual(t)) {
            target = t;
            said.clear();
        }
        long left = java.time.Duration.between(now, t).getSeconds();
        if (left <= 0) {
            restartNow(server);
            return;
        }
        for (int m : warnMinutes) {
            long s = m * 60L;
            if (left <= s && left > s - 20 && said.add(s))
                say(server, "§e§l【お知らせ】§r§e " + m + "分後（" + hm(t) + "）にサーバーを再起動します", true);
        }
        if (left <= 30 && left > 20 && said.add(30L)) say(server, "§6§l【お知らせ】§r§6 30秒後にサーバーを再起動します。安全な場所へ！", true);
        if (left <= 10 && said.add(left)) say(server, "§c§l再起動まで " + left + "…", left <= 3);
    }

    private static String hm(ZonedDateTime t) {
        return String.format("%d:%02d", t.getHour(), t.getMinute());
    }

    private static void say(MinecraftServer server, String msg, boolean ding) {
        server.getPlayerList().broadcastSystemMessage(Component.literal(msg), false);
        if (ding) for (ServerPlayer p : server.getPlayerList().getPlayers())
            p.playNotifySound(SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.MASTER, 0.8F, 1.2F);
    }

    /** 全部セーブして、みんなにメッセージを出してから止める */
    private static void restartNow(MinecraftServer server) {
        manual = null;
        if (!stopServer) {
            say(server, "§e§l【お知らせ】§r§e 再起動の時間です", true);
            target = null;
            skipped = ZonedDateTime.now(zone).withSecond(0).withNano(0);
            return;
        }
        stopping = true;
        JsnCraft.LOGGER.info("予定の再起動：セーブしてサーバーを止めます");
        server.getPlayerList().saveAll();
        server.saveEverything(false, true, true);
        for (ServerPlayer p : new ArrayList<>(server.getPlayerList().getPlayers()))
            p.connection.disconnect(Component.literal(kickMessage));
        server.halt(false);
    }

    // ------------------------------------------------------------------ コマンド

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("restart").requires(s -> s.hasPermission(2))
                .then(Commands.argument("minutes", IntegerArgumentType.integer(0, 24 * 60)).executes(c -> {
                    int m = IntegerArgumentType.getInteger(c, "minutes");
                    manual = ZonedDateTime.now(zone).plusMinutes(m).withNano(0);
                    if (m == 0) manual = ZonedDateTime.now(zone).plusSeconds(11);
                    announce(c.getSource());
                    return 1;
                }))
                .then(Commands.literal("at").then(Commands.argument("time", StringArgumentType.word()).executes(c -> {
                    try {
                        LocalTime lt = LocalTime.parse(pad(StringArgumentType.getString(c, "time")));
                        ZonedDateTime now = ZonedDateTime.now(zone), d = now.toLocalDate().atTime(lt).atZone(zone);
                        if (!d.isAfter(now)) d = d.plusDays(1);
                        manual = d;
                        announce(c.getSource());
                    } catch (Exception ex) {
                        c.getSource().sendFailure(Component.literal("時間は 05:00 のように書いてね"));
                    }
                    return 1;
                })))
                .then(Commands.literal("cancel").executes(c -> {
                    boolean had = manual != null;
                    manual = null;
                    said.clear();
                    if (had) say(c.getSource().getServer(), "§a§l【お知らせ】§r§a 再起動の予定を取り消しました", false);
                    else c.getSource().sendSuccess(() -> Component.literal("コマンドの再起動の予定はありません（毎日のものを飛ばすときは /restart skip）"), false);
                    return 1;
                }))
                .then(Commands.literal("skip").executes(c -> {
                    ZonedDateTime now = ZonedDateTime.now(zone);
                    ZonedDateTime keep = manual;
                    manual = null;
                    ZonedDateTime d = next(now);
                    manual = keep;
                    if (d == null) {
                        c.getSource().sendFailure(Component.literal("毎日の再起動は設定されていません"));
                        return 0;
                    }
                    skipped = d;
                    said.clear();
                    say(c.getSource().getServer(), "§a§l【お知らせ】§r§a " + hm(d) + " の再起動はお休みします", false);
                    return 1;
                }))
                .then(Commands.literal("status").executes(c -> {
                    ZonedDateTime t = next(ZonedDateTime.now(zone));
                    c.getSource().sendSuccess(() -> Component.literal(t == null ? "再起動の予定はありません"
                            : "次の再起動：" + t.toLocalDate() + " " + hm(t) + "（" + zone.getId() + "）" + (manual != null && t.isEqual(manual) ? "・コマンド" : "・毎日")
                            + "　毎日：" + daily).withStyle(ChatFormatting.YELLOW), false);
                    return 1;
                }))
                .then(Commands.literal("reload").executes(c -> {
                    load();
                    c.getSource().sendSuccess(() -> Component.literal("restart.json を読み直した　毎日：" + daily), false);
                    return 1;
                })));
    }

    private static String pad(String s) {
        return s.matches("\\d:\\d\\d") ? "0" + s : s;
    }

    private static void announce(CommandSourceStack src) {
        said.clear();
        target = null;
        ZonedDateTime t = manual;
        long min = java.time.Duration.between(ZonedDateTime.now(zone), t).toMinutes();
        say(src.getServer(), "§e§l【お知らせ】§r§e " + (min >= 1 ? min + "分後（" + hm(t) + "）" : "まもなく") + "サーバーを再起動します", true);
    }

    private RestartScheduler() {}
}
