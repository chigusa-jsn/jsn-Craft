package com.chigusa.jsncraft.event;

import com.chigusa.jsncraft.JsnCraft;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 説明本：遊び方ガイド（だれでも）と運営ガイド（OP）。
 * 中身は data/jsn_craft/guides/player.txt・admin.txt（「---」の行でページを分ける）。
 * はじめてログインした人には、遊び方ガイドを1冊わたす。
 */
@EventBusSubscriber(modid = JsnCraft.MODID)
public final class GuideBooks {
    private static final String GOT = "jsn_got_guide";

    public static ItemStack book(MinecraftServer server, String file, String title) {
        List<Filterable<Component>> pages = new ArrayList<>();
        try {
            var res = server.getResourceManager().getResource(JsnCraft.id("guides/" + file + ".txt"));
            if (res.isPresent()) try (BufferedReader r = new BufferedReader(new InputStreamReader(res.get().open(), StandardCharsets.UTF_8))) {
                String all = r.lines().collect(Collectors.joining("\n"));
                for (String page : all.split("\n---\n")) {
                    String t = page.strip();
                    if (!t.isEmpty()) pages.add(Filterable.passThrough(Component.literal(t)));
                }
            }
        } catch (Exception e) {
            JsnCraft.LOGGER.warn("[jsn-Craft] 説明本が読めません: {}", e.toString());
        }
        if (pages.isEmpty()) pages.add(Filterable.passThrough(Component.literal("（中身が見つかりません）")));
        ItemStack st = new ItemStack(Items.WRITTEN_BOOK);
        st.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(Filterable.passThrough(title), "jsn-Craft", 0, pages, true));
        return st;
    }

    public static ItemStack playerGuide(MinecraftServer s) {
        return book(s, "player", "遊び方ガイド");
    }

    public static ItemStack adminGuide(MinecraftServer s) {
        return book(s, "admin", "運営ガイド");
    }

    private static void give(ServerPlayer p, ItemStack st) {
        if (!p.getInventory().add(st)) p.drop(st, false);
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        if (p.getPersistentData().getBoolean(GOT)) return;
        p.getPersistentData().putBoolean(GOT, true);
        give(p, playerGuide(p.server));
        p.sendSystemMessage(Component.literal("「遊び方ガイド」をもらったよ！ なくしても /guide でもらえます").withStyle(ChatFormatting.GOLD));
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("guide")
                .executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    give(p, playerGuide(p.server));
                    return 1;
                })
                .then(Commands.literal("admin").requires(s -> s.hasPermission(2)).executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    give(p, adminGuide(p.server));
                    return 1;
                })));
    }

    private GuideBooks() {}
}
