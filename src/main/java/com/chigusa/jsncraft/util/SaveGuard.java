package com.chigusa.jsncraft.util;

import com.chigusa.jsncraft.JsnCraft;
import com.mojang.brigadier.Command;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Configuration;
import org.apache.logging.log4j.core.config.Property;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * データを守る見張り番。
 * ① 保存エラーを見つけたら、OP に知らせる（OP がいなければ、次に OP が入ったときに知らせる）
 * ② 1時間ごとに world/data（mod のデータ）と world/playerdata（持ち物・職業など）を zip にして
 *    world/jsn_backups に残す。古いものから消して24個（1日分）まで。
 *    /jsnbackup で今すぐ取れる（OP のみ）。
 */
@EventBusSubscriber(modid = JsnCraft.MODID)
public final class SaveGuard {

    // ================= ① 保存エラーを知らせる =================

    /** ログに出たら知らせる言葉（保存の失敗だけ） */
    private static final String[] PATTERNS = {
            "Could not save data", "Failed to save", "Failed to store chunk", "Failed to write",
            "Couldn't save", "Error saving", "Exception saving", "too long", "保存できませんでした",
            "No space left on device"
    };
    private static final ConcurrentLinkedQueue<String> FOUND = new ConcurrentLinkedQueue<>();
    private static final List<String> UNREAD = new ArrayList<>();
    private static final Map<String, Long> LAST_SENT = new HashMap<>();
    private static Watcher watcher;

    private static final class Watcher extends AbstractAppender {
        Watcher() {
            super("JsnSaveGuard", null, null, true, Property.EMPTY_ARRAY);
        }

        @Override
        public void append(LogEvent e) {
            if (e.getLevel().isLessSpecificThan(Level.WARN)) return;
            String msg = e.getMessage() == null ? "" : e.getMessage().getFormattedMessage();
            Throwable t = e.getThrown();
            String all = t == null ? msg : msg + " " + t;
            for (String p : PATTERNS) {
                if (all.contains(p)) {
                    String line = all.length() > 160 ? all.substring(0, 160) + "…" : all;
                    if (FOUND.size() < 50) FOUND.add(line);
                    return;
                }
            }
        }
    }

    @SubscribeEvent
    public static void onStarted(ServerStartedEvent e) {
        try {
            LoggerContext ctx = (LoggerContext) LogManager.getContext(false);
            Configuration cfg = ctx.getConfiguration();
            watcher = new Watcher();
            watcher.start();
            cfg.getRootLogger().addAppender(watcher, Level.WARN, null);
            ctx.updateLoggers();
        } catch (Throwable t) {
            JsnCraft.LOGGER.warn("[jsn-Craft] 保存エラーの見張りを始められませんでした: {}", t.toString());
        }
        nextBackup = System.currentTimeMillis() + 10 * 60 * 1000L;   // 起動して10分後に1回目
    }

    @SubscribeEvent
    public static void onStopping(ServerStoppingEvent e) {
        try {
            if (watcher != null) {
                LoggerContext ctx = (LoggerContext) LogManager.getContext(false);
                ctx.getConfiguration().getRootLogger().removeAppender(watcher.getName());
                ctx.updateLoggers();
                watcher.stop();
            }
        } catch (Throwable ignored) {}
        watcher = null;
    }

    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post e) {
        MinecraftServer server = e.getServer();
        String line;
        while ((line = FOUND.poll()) != null) {
            String key = line.length() > 40 ? line.substring(0, 40) : line;
            long now = System.currentTimeMillis();
            Long last = LAST_SENT.get(key);
            if (last != null && now - last < 5 * 60 * 1000L) continue;   // 同じエラーは5分に1回まで
            LAST_SENT.put(key, now);
            if (!tellOps(server, line)) {
                synchronized (UNREAD) {
                    if (UNREAD.size() < 20) UNREAD.add(line);
                }
            }
        }
        if (System.currentTimeMillis() >= nextBackup && nextBackup > 0) {
            nextBackup = System.currentTimeMillis() + 60 * 60 * 1000L;
            backup(server, null);
        }
    }

    private static boolean tellOps(MinecraftServer server, String line) {
        boolean any = false;
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (!p.hasPermissions(2)) continue;
            send(p, line);
            any = true;
        }
        return any;
    }

    private static void send(ServerPlayer p, String line) {
        p.sendSystemMessage(Component.literal("⚠ 保存エラー ").withStyle(ChatFormatting.RED, ChatFormatting.BOLD)
                .append(Component.literal(line).withStyle(ChatFormatting.GOLD)));
        p.sendSystemMessage(Component.literal("　→ サーバーを再起動する前に、ログ（logs/latest.log）を開発の人に見せてください")
                .withStyle(ChatFormatting.GRAY));
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !p.hasPermissions(2)) return;
        List<String> list;
        synchronized (UNREAD) {
            if (UNREAD.isEmpty()) return;
            list = new ArrayList<>(UNREAD);
            UNREAD.clear();
        }
        p.sendSystemMessage(Component.literal("⚠ いない間に保存エラーが " + list.size() + " 件ありました").withStyle(ChatFormatting.RED));
        for (String l : list) send(p, l);
    }

    // ================= ② 自動バックアップ =================

    private static final int KEEP = 24;
    private static long nextBackup = -1;
    private static final ExecutorService ZIPPER = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "jsn-backup");
        t.setDaemon(true);
        return t;
    });

    /** ファイルの中身はサーバーのスレッドで読む（保存の途中を読まないように）。zip にするのは別のスレッド */
    private static void backup(MinecraftServer server, ServerPlayer who) {
        Path root = server.getWorldPath(LevelResource.ROOT);
        Map<String, byte[]> files = new java.util.LinkedHashMap<>();
        long total = 0;
        for (String dir : new String[]{"data", "playerdata"}) {
            Path d = root.resolve(dir);
            if (!Files.isDirectory(d)) continue;
            try (Stream<Path> s = Files.walk(d)) {
                for (Path f : (Iterable<Path>) s::iterator) {
                    if (!Files.isRegularFile(f)) continue;
                    String name = f.getFileName().toString();
                    if (name.endsWith(".tmp") || name.endsWith("_old")) continue;
                    long size = Files.size(f);
                    if (size > 64L * 1024 * 1024) continue;   // 大きすぎるものは飛ばす
                    files.put(root.relativize(f).toString().replace('\\', '/'), Files.readAllBytes(f));
                    total += size;
                }
            } catch (IOException ex) {
                JsnCraft.LOGGER.warn("[jsn-Craft] バックアップ用に {} を読めませんでした: {}", dir, ex.toString());
            }
        }
        if (files.isEmpty()) return;
        long bytes = total;
        Path out = root.resolve("jsn_backups");
        String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm"));
        ZIPPER.execute(() -> {
            try {
                Files.createDirectories(out);
                Path zip = out.resolve(stamp + ".zip");
                ByteArrayOutputStream buf = new ByteArrayOutputStream();
                try (ZipOutputStream z = new ZipOutputStream(buf)) {
                    for (Map.Entry<String, byte[]> f : files.entrySet()) {
                        z.putNextEntry(new ZipEntry(f.getKey()));
                        z.write(f.getValue());
                        z.closeEntry();
                    }
                }
                Path tmp = out.resolve(stamp + ".zip.tmp");
                Files.write(tmp, buf.toByteArray());
                Files.move(tmp, zip, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                // 古いものを消す
                List<Path> all = new ArrayList<>();
                try (Stream<Path> s = Files.list(out)) {
                    s.filter(p -> p.getFileName().toString().endsWith(".zip")).forEach(all::add);
                }
                all.sort(null);
                for (int i = 0; i < all.size() - KEEP; i++) Files.deleteIfExists(all.get(i));
                String msg = "バックアップを取りました：jsn_backups/" + stamp + ".zip（" + files.size() + "ファイル・"
                        + (bytes / 1024) + "KB → " + (buf.size() / 1024) + "KB）";
                JsnCraft.LOGGER.info("[jsn-Craft] {}", msg);
                if (who != null) server.execute(() -> who.sendSystemMessage(Component.literal(msg).withStyle(ChatFormatting.GREEN)));
            } catch (Exception ex) {
                JsnCraft.LOGGER.error("[jsn-Craft] バックアップを保存できませんでした: {}", ex.toString());
            }
        });
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("jsnbackup").requires(s -> s.hasPermission(2)).executes(c -> {
            c.getSource().sendSuccess(() -> Component.literal("バックアップを取っています…").withStyle(ChatFormatting.GRAY), false);
            backup(c.getSource().getServer(), c.getSource().getPlayer());
            return Command.SINGLE_SUCCESS;
        }));
    }

    private SaveGuard() {}
}
