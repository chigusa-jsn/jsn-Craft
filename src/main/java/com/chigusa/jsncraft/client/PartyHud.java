package com.chigusa.jsncraft.client;

import com.chigusa.jsncraft.JsnCraft;
import com.chigusa.jsncraft.network.PartyStatusPayload;
import com.chigusa.jsncraft.network.PartyStatusPayload.Member;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;

import java.util.List;

/**
 * パーティーの仲間のHP・MPを、画面の左側（真ん中あたり）に並べる。自分は出さない。
 *
 *   ★ なかま1
 *   [■■■■■ 18 / 20]
 *   [■■■   ]  ← MP（細い）
 */
public final class PartyHud {

    private static final float SCALE = 0.6F;
    private static final int W = 110, BAR_H = 8, MP_H = 3, ENTRY_H = 38;
    /** えらんでいる仲間（空 = だれもえらんでいない） */
    private static String selected = "";

    public static void cycleSelected() {
        Minecraft mc = Minecraft.getInstance();
        String self = mc.player.getUUID().toString();
        java.util.List<String> ids = new java.util.ArrayList<>();
        for (Member m : PartyStatusPayload.client) if (!m.uuid().equals(self)) ids.add(m.uuid());
        if (ids.isEmpty()) {
            selected = "";
        } else {
            int i = ids.indexOf(selected);
            selected = i + 1 >= ids.size() ? "" : ids.get(i + 1);
        }
        net.neoforged.neoforge.network.PacketDistributor.sendToServer(new com.chigusa.jsncraft.network.SelectAllyPayload(selected));
        String name = "";
        for (Member m : PartyStatusPayload.client) if (m.uuid().equals(selected)) name = m.name();
        mc.player.displayClientMessage(net.minecraft.network.chat.Component.literal(selected.isEmpty()
                ? "バフ・回復の相手：目線の先" : "バフ・回復の相手：" + name), true);
    }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.getDebugOverlay().showDebugScreen()) return;
        List<Member> members = PartyStatusPayload.client;
        if (members.isEmpty()) return;
        String self = mc.player.getUUID().toString();
        long others = members.stream().filter(m -> !m.uuid().equals(self)).count();
        if (others == 0) return;

        Font font = mc.font;
        // 人数が多いときは、画面に収まるよう小さくする
        float sc = Math.min(SCALE, g.guiHeight() * 0.75F / (others * ENTRY_H));
        int totalH = (int) (others * ENTRY_H * sc);
        int y0 = g.guiHeight() / 2 - totalH / 2;

        g.pose().pushPose();
        g.pose().translate(4, y0, 0);
        g.pose().scale(sc, sc, 1F);

        int y = 0;
        for (Member m : members) {
            if (m.uuid().equals(self)) continue;
            boolean sel = m.uuid().equals(selected);
            String name = (sel ? "▶ " : "") + (m.leader() ? "★ " : "") + m.name();
            if (sel) {
                g.fill(-3, y - 2, W + 3, y + ENTRY_H - 4, 0x40FFE070);
                g.fill(-3, y - 2, -2, y + ENTRY_H - 4, 0xFFFFE070);
            }
            g.drawString(font, name, 0, y, m.dead() ? 0xFF888888 : sel ? 0xFFFFE070 : 0xFFFFFFFF, true);
            int by = y + 10;
            // HP
            g.fill(-1, by - 1, W + 1, by + BAR_H + 1, 0xC0000000);
            g.fill(0, by, W, by + BAR_H, 0xFF5A1414);
            float hpRatio = m.maxHp() <= 0 ? 0 : Math.max(0, Math.min(1, m.hp() / m.maxHp()));
            int hpColor = hpRatio > 0.5F ? 0xFFD83A3A : hpRatio > 0.25F ? 0xFFE08A2A : 0xFFFF2020;
            g.fill(0, by, Math.round(W * hpRatio), by + BAR_H, hpColor);
            String hp = m.dead() ? "戦闘不能" : (int) Math.ceil(m.hp()) + " / " + (int) Math.ceil(m.maxHp());
            g.drawString(font, hp, (W - font.width(hp)) / 2, by, 0xFFFFFFFF, true);
            // MP（細い線）
            int my = by + BAR_H + 2;
            g.fill(0, my, W, my + MP_H, 0xFF142A5A);
            float mpRatio = m.maxMana() <= 0 ? 0 : Math.max(0, Math.min(1, m.mana() / m.maxMana()));
            g.fill(0, my, Math.round(W * mpRatio), my + MP_H, 0xFF3A7BD8);
            // かかっているエフェクト（アイコンと残り秒）
            int ex = 0, ey = my + MP_H + 2;
            for (String es : m.effects()) {
                String[] a = es.split("\\|");
                var holder = net.minecraft.core.registries.BuiltInRegistries.MOB_EFFECT.getHolder(net.minecraft.resources.ResourceLocation.tryParse(a[0]));
                if (holder.isEmpty()) continue;
                var sprite = mc.getMobEffectTextures().get(holder.get());
                g.blit(ex, ey, 0, 9, 9, sprite);
                int ticks = a.length > 1 ? Integer.parseInt(a[1]) : -1;
                if (ticks >= 0) {
                    String sec = ticks >= 1200 ? (ticks / 1200) + "m" : String.valueOf(ticks / 20);
                    g.pose().pushPose();
                    g.pose().translate(ex + 9, ey + 3, 0);
                    g.pose().scale(0.6F, 0.6F, 1F);
                    g.drawString(font, sec, 0, 0, 0xFFFFFFFF, true);
                    g.pose().popPose();
                }
                ex += 9 + 2 + font.width(ticks >= 1200 ? "9m" : "99") * 6 / 10;
                if (ex > W - 12) break;
            }
            y += ENTRY_H;
        }
        g.pose().popPose();
    }

    @EventBusSubscriber(modid = JsnCraft.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Register {
        @SubscribeEvent
        public static void onRegisterLayers(RegisterGuiLayersEvent event) {
            event.registerAboveAll(JsnCraft.id("party"), PartyHud::render);
        }
    }

    @EventBusSubscriber(modid = JsnCraft.MODID, value = Dist.CLIENT)
    public static final class Reset {
        @SubscribeEvent
        public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
            PartyStatusPayload.client = List.of();
        }
    }

    private PartyHud() {}
}
