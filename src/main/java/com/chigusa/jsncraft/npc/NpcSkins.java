package com.chigusa.jsncraft.npc;

import com.chigusa.jsncraft.JsnCraft;
import com.mojang.brigadier.Command;
import io.netty.buffer.ByteBuf;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * NPC のスキン画像：サーバーの config/jsn_craft/npc_skins/ に入れた PNG（64×64 か 64×32）を読みこんで、
 * 入ってきたプレイヤーに配る。ファイル名（.png をのぞく）が、そのまま選ぶときの名前になる。
 * 入れかえたら /npcskins reload で読みなおして、いまいる全員に配りなおす。
 */
@EventBusSubscriber(modid = JsnCraft.MODID)
public final class NpcSkins {
    public static final int MAX_FILES = 64, MAX_BYTES = 64 * 1024;
    /** 最初から入っているスキン（ほかのNPCの見た目）：名前, テクスチャ, 細い腕か */
    public static final List<String[]> PRESETS = List.of(
            new String[]{"受付嬢", "receptionist", "slim"},
            new String[]{"転職の神官", "job_master", "wide"},
            new String[]{"魚屋", "fishmonger", "wide"},
            new String[]{"工房の親方", "workshop_master", "wide"},
            new String[]{"屋台の大将", "npc_yatai", "wide"},
            new String[]{"茶屋の看板娘", "npc_teahouse", "slim"},
            new String[]{"八百屋", "npc_greengrocer", "wide"},
            new String[]{"菓子職人", "npc_sweets", "wide"},
            new String[]{"よろず屋の番頭", "npc_clerk", "wide"},
            new String[]{"呉服屋の女将", "npc_okami", "slim"},
            new String[]{"鍛冶屋", "npc_blacksmith", "wide"},
            new String[]{"薬師", "npc_herbalist", "wide"},
            new String[]{"テキ屋", "npc_tekiya", "wide"},
            new String[]{"巫女", "npc_miko", "slim"},
            new String[]{"きつね面の子", "npc_fox_child", "slim"},
            new String[]{"祭り衆", "npc_festival", "wide"},
            new String[]{"魔道具屋の魔女", "npc_witch", "slim"},
            new String[]{"旅の行商人", "npc_peddler", "wide"},
            new String[]{"エルフの雑貨屋", "npc_elf", "slim"},
            new String[]{"ドワーフの職人", "npc_dwarf", "wide"},
            new String[]{"本屋の店主", "npc_bookseller", "wide"},
            new String[]{"米屋", "npc_rice", "wide"},
            new String[]{"そば屋の主人", "npc_soba", "wide"},
            new String[]{"骨董屋のご隠居", "npc_antique", "wide"},
            new String[]{"素材屋（山の採集人）", "npc_gatherer", "wide"},
            new String[]{"銭湯の番台", "npc_bath", "slim"},
            new String[]{"竜宮楼のディーラー", "npc_dealer", "wide"});

    /** サーバー → 画面：スキン1枚（clear=true なら、先に今までのを消す） */
    public record SkinPayload(String name, byte[] png, boolean clear) implements CustomPacketPayload {
        public static final Type<SkinPayload> TYPE = new Type<>(JsnCraft.id("npc_skin"));
        public static final StreamCodec<ByteBuf, SkinPayload> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, SkinPayload::name, ByteBufCodecs.BYTE_ARRAY, SkinPayload::png, ByteBufCodecs.BOOL, SkinPayload::clear, SkinPayload::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    private static final Map<String, byte[]> SKINS = new LinkedHashMap<>();

    static Path dir() {
        return FMLPaths.CONFIGDIR.get().resolve("jsn_craft").resolve("npc_skins");
    }

    /** フォルダを読みなおす。読めた枚数を返す */
    static synchronized int load() {
        SKINS.clear();
        Path d = dir();
        try {
            Files.createDirectories(d);
            Path readme = d.resolve("README.txt");
            if (!Files.exists(readme)) Files.writeString(readme, """
                    ここに NPC のスキン画像（Minecraft のスキンと同じ 64x64 か 64x32 の PNG）を入れてください。
                    ファイル名（.png の前）が、NPC の編集画面で選ぶときの名前になります。例：八百屋.png、鍛冶屋.png
                    入れかえたら、ゲームの中で /npcskins reload（OP）を実行すると、全員に配りなおします。
                    """);
            try (Stream<Path> files = Files.list(d)) {
                for (Path f : files.sorted().toList()) {
                    String fn = f.getFileName().toString();
                    if (!fn.toLowerCase().endsWith(".png") || SKINS.size() >= MAX_FILES) continue;
                    byte[] b = Files.readAllBytes(f);
                    if (b.length > MAX_BYTES || !validPng(b)) {
                        JsnCraft.LOGGER.warn("NPC skin skipped (not a 64x64/64x32 PNG under 64KB): {}", fn);
                        continue;
                    }
                    SKINS.put(fn.substring(0, fn.length() - 4), b);
                }
            }
        } catch (IOException e) {
            JsnCraft.LOGGER.warn("NPC skins could not be read: {}", e.toString());
        }
        return SKINS.size();
    }

    /** PNG の頭と、幅・高さ（64×64 か 64×32） */
    static boolean validPng(byte[] b) {
        if (b.length < 24 || (b[0] & 255) != 0x89 || b[1] != 'P' || b[2] != 'N' || b[3] != 'G') return false;
        int w = (b[16] & 255) << 24 | (b[17] & 255) << 16 | (b[18] & 255) << 8 | (b[19] & 255);
        int h = (b[20] & 255) << 24 | (b[21] & 255) << 16 | (b[22] & 255) << 8 | (b[23] & 255);
        return w == 64 && (h == 64 || h == 32);
    }

    static synchronized void sendTo(ServerPlayer p) {
        boolean first = true;
        for (var e : SKINS.entrySet()) {
            PacketDistributor.sendToPlayer(p, new SkinPayload(e.getKey(), e.getValue(), first));
            first = false;
        }
        if (first) PacketDistributor.sendToPlayer(p, new SkinPayload("", new byte[0], true));
    }

    public static synchronized boolean has(String name) {
        return SKINS.containsKey(name);
    }

    @SubscribeEvent
    public static void started(ServerStartedEvent e) {
        int n = load();
        JsnCraft.LOGGER.info("NPC skins loaded: {}", n);
    }

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) sendTo(p);
    }

    @SubscribeEvent
    public static void commands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("npcskins").requires(s -> s.hasPermission(2))
                .then(Commands.literal("reload").executes(c -> {
                    int n = load();
                    MinecraftServer server = c.getSource().getServer();
                    for (ServerPlayer p : server.getPlayerList().getPlayers()) sendTo(p);
                    c.getSource().sendSuccess(() -> Component.literal("NPC のスキンを " + n + " 枚読みこんで、全員に配りました（" + dir() + "）"), true);
                    return Command.SINGLE_SUCCESS;
                })));
    }

    private NpcSkins() {}
}
