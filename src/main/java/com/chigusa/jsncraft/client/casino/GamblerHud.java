package com.chigusa.jsncraft.client.casino;

import com.chigusa.jsncraft.JsnCraft;
import com.chigusa.jsncraft.network.GamblerFxPayload;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;

import java.util.List;

/** 博徒の技の演出：画面の上でリールが回ったり、カードがめくれたり。そろったら看板とコイン */
public final class GamblerHud {
    private static final String[] RANKS = {"A", "2", "3", "4", "5", "6", "7", "8", "9", "10", "J", "Q", "K"}, SUITS = {"♠", "♥", "♦", "♣"};
    private static final int[] SUIT_COLOR = {0xFF202020, 0xFFD02020, 0xFF2050E0, 0xFF208030};
    private static final String[] HANDS = com.chigusa.jsncraft.casino.VideoPoker.NAMES;
    /** スロットの絵柄：7・ダイヤ・エメ・金・ベリー（技の SLOT と同じ並び） */
    private static final ItemStack[] SLOT_ICON = {ItemStack.EMPTY, new ItemStack(Items.DIAMOND), new ItemStack(Items.EMERALD),
            new ItemStack(Items.GOLD_INGOT), new ItemStack(Items.SWEET_BERRIES)};

    private static int kind = -1;
    private static List<Integer> vals = List.of();
    private static long start, lastTick;
    private static int done = -1, length;
    private static final CasinoFx FX = new CasinoFx();

    public static void show(int k, List<Integer> v) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        kind = k;
        vals = v;
        start = mc.level.getGameTime();
        lastTick = start;
        done = -1;
        length = switch (k) {
            case GamblerFxPayload.SLOT -> slotStop(2) + 36;
            case GamblerFxPayload.POKER -> 56;
            case GamblerFxPayload.DICE -> 24 + 6 * (v.size() / 2);
            case GamblerFxPayload.COIN -> 44;
            case GamblerFxPayload.LOTTERY -> 60;
            default -> 60;
        };
    }

    private static boolean slotReach() {
        return vals.size() >= 3 && vals.get(0).equals(vals.get(1));
    }

    /** スロットの各リールが止まる時刻（リーチなら右がじらす） */
    private static int slotStop(int i) {
        return i == 0 ? 6 : i == 1 ? 10 : slotReach() ? 26 : 14;
    }

    // ---------------- 時間で起きること ----------------

    private static void event(int t, int cx, int y) {
        switch (kind) {
            case GamblerFxPayload.SLOT -> {
                for (int i = 0; i < 3; i++) if (t == slotStop(i)) CasinoUi.sound(SoundEvents.NOTE_BLOCK_BASEDRUM.value(), 1.2F + i * 0.1F);
                if (slotReach() && t == slotStop(1)) CasinoUi.sound(SoundEvents.NOTE_BLOCK_PLING.value(), 1.6F);
                if (slotReach() && t > slotStop(1) && t < slotStop(2) && (t - slotStop(1)) % 6 == 0) CasinoUi.sound(SoundEvents.NOTE_BLOCK_BASEDRUM.value(), 0.6F);
                if (t == slotStop(2)) {
                    int a = vals.get(0), b = vals.get(1), c = vals.get(2);
                    if (a == b && b == c) {
                        FX.coins(cx, y + 14, a == 0 ? 70 : 35);
                        FX.stars(cx, y + 14, 50, 30, 0xFFFFF080);
                        if (a == 0) {
                            FX.banner("7 7 7 !!", 40, true);
                            FX.confetti(cx - 160, cx + 160, 0, 120);
                        } else {
                            FX.banner("§6§lそろった！", 34, false);
                        }
                    } else if (a == b || b == c || a == c) {
                        FX.stars(cx, y + 14, 40, 10, 0xFFFFE080);
                    }
                }
            }
            case GamblerFxPayload.POKER -> {
                if (t < 15 && t % 3 == 0) CasinoUi.sound(SoundEvents.BOOK_PAGE_TURN, 1.4F + t * 0.03F);
                if (t == 16 && vals.size() >= 6) {
                    int rank = vals.get(5);
                    if (rank >= 7) {
                        FX.banner(HANDS[rank] + "!!", 38, true);
                        FX.confetti(cx - 160, cx + 160, 0, 120);
                        FX.coins(cx, y + 16, 50);
                    } else if (rank >= 4) {
                        FX.banner("§6§l" + HANDS[rank] + "！", 34, false);
                        FX.coins(cx, y + 16, 25);
                        FX.stars(cx, y + 16, 60, 20, 0xFFFFF080);
                    } else if (rank >= 1) {
                        FX.banner("§e§l" + HANDS[rank], 28, false);
                    }
                }
            }
            case GamblerFxPayload.DICE -> {
                int pairs = vals.size() / 2;
                for (int i = 0; i < pairs; i++) {
                    if (t == 4 + i * 6) {
                        CasinoUi.sound(SoundEvents.BAMBOO_WOOD_HIT, 1.0F + i * 0.15F);
                        if (vals.get(i * 2).equals(vals.get(i * 2 + 1))) {
                            CasinoUi.sound(SoundEvents.NOTE_BLOCK_PLING.value(), 1.5F + i * 0.1F);
                            FX.stars(cx - (pairs - 1) * 22 + i * 44, y + 12, 16, 14, 0xFFFFE060);
                        }
                    }
                }
                if (t == 4 + pairs * 6 && pairs >= 2) FX.banner("§6§lゾロ目 ×" + (pairs - 1) + "！", 26, false);
            }
            case GamblerFxPayload.COIN -> {
                if (t < 16 && t % 2 == 0) CasinoUi.sound(SoundEvents.CHAIN_PLACE, 1.6F + t * 0.02F);
                if (t == 16) {
                    boolean heads = vals.get(0) == 1;
                    FX.banner(heads ? "§6§l表！" : "§b§l裏！", 26, false);
                    FX.stars(cx, y + 12, 30, 16, heads ? 0xFFFFE060 : 0xFF80D0FF);
                    CasinoUi.sound(SoundEvents.NOTE_BLOCK_PLING.value(), heads ? 1.8F : 1.2F);
                }
            }
            case GamblerFxPayload.LOTTERY -> {
                if (t < 18 && t % 3 == 0) CasinoUi.sound(SoundEvents.BOOK_PAGE_TURN, 1.2F + t * 0.03F);
                if (t == 20) {
                    int rank = vals.get(0);
                    long prize = vals.size() > 2 ? vals.get(2) : 0;
                    String[] names = {"1等", "2等", "3等", "4等"};
                    if (rank == 0) {
                        FX.banner("1等 当せん！！", 46, true);
                        FX.confetti(cx - 180, cx + 180, 0, 160);
                        FX.coins(cx, y + 16, 90);
                        FX.flash(8);
                    } else if (rank == 1) {
                        FX.banner("§6§l2等 当せん！", 40, false);
                        FX.coins(cx, y + 16, 45);
                        FX.confetti(cx - 120, cx + 120, 0, 60);
                    } else if (rank == 2) {
                        FX.banner("§a§l3等！", 34, false);
                        FX.coins(cx, y + 16, 18);
                    } else if (rank == 3) {
                        FX.banner("§f§l4等", 28, false);
                        FX.coins(cx, y + 16, 6);
                    } else {
                        FX.banner("§7はずれ…", 26, false);
                    }
                    if (rank <= 3) CasinoUi.sound(rank <= 1 ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE : SoundEvents.PLAYER_LEVELUP, 1.2F);
                    else CasinoUi.sound(SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), 0.7F);
                }
            }
            case GamblerFxPayload.SEVEN -> {
                if (t == 0) {
                    FX.banner("SEVENTH HEAVEN", 50, true);
                    FX.confetti(cx - 180, cx + 180, 0, 140);
                    FX.flash(6);
                }
            }
            case GamblerFxPayload.JACKPOT -> {
                if (t == 0) FX.banner("JACKPOT!!", 50, true);
                if (t % 4 == 0 && t < 40) FX.coins(cx + (t % 8 == 0 ? -60 : 60), y, 12);
            }
            default -> {}
        }
    }

    // ---------------- 描く ----------------

    private static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.options.hideGui || kind < 0) return;
        long now = mc.level.getGameTime();
        float pt = delta.getGameTimeDeltaPartialTick(false);
        int cx = g.guiWidth() / 2, y = 34;
        // 1ティックずつ進める（間があいても最大40まで）
        if (now - lastTick > 40) lastTick = now - 40;
        while (lastTick < now) {
            lastTick++;
            FX.tick();
            int t = (int) (lastTick - start);
            if (t > done && t <= length) {
                for (int k = done + 1; k <= t; k++) event(k, cx, y);
                done = t;
            }
        }
        float age = now - start + pt;
        if (age > length && !FX.busy()) {
            kind = -1;
            return;
        }
        if (age <= length) {
            float fade = Math.min(1, (length - age) / 6F);
            if (fade > 0) {
                switch (kind) {
                    case GamblerFxPayload.SLOT -> drawSlot(g, mc.font, cx, y, age);
                    case GamblerFxPayload.POKER -> drawPoker(g, mc.font, cx, y, age);
                    case GamblerFxPayload.DICE -> drawDice(g, mc.font, cx, y, age);
                    case GamblerFxPayload.SEVEN -> drawSevens(g, mc.font, cx, y, age);
                    case GamblerFxPayload.COIN -> drawCoin(g, mc.font, cx, y, age);
                    case GamblerFxPayload.LOTTERY -> drawTicket(g, mc.font, cx, y, age);
                    default -> {}
                }
            }
        }
        FX.render(g, mc.font, cx, y + 52, pt, 0, 0, g.guiWidth(), g.guiHeight());
    }

    private static void drawSlot(GuiGraphics g, Font font, int cx, int y, float age) {
        int box = 26, gap = 4, x0 = cx - (box * 3 + gap * 2) / 2;
        g.fill(x0 - 4, y - 4, x0 + box * 3 + gap * 2 + 4, y + box + 4, 0xC0200808);
        boolean allStopped = age >= slotStop(2);
        int a = vals.get(0), b = vals.get(1), c = vals.get(2);
        boolean three = a == b && b == c;
        for (int i = 0; i < 3; i++) {
            int x = x0 + i * (box + gap);
            g.fill(x, y, x + box, y + box, 0xFFF4EEDC);
            boolean stopped = age >= slotStop(i);
            int sym = stopped ? vals.get(i) : Math.floorMod((int) (age * 2.5F) + i * 2, 5);
            int dy = stopped ? 0 : Math.round(((age * 2.5F) % 1F) * 8) - 4;
            g.enableScissor(x, y, x + box, y + box);
            drawSym(g, font, sym, x, y + dy, box);
            g.disableScissor();
            if (!stopped) g.fill(x, y, x + box, y + box, 0x30000000);
            // リーチ：右が光る
            if (i == 2 && !stopped && slotReach() && age >= slotStop(1)) {
                int col = ((int) age / 3) % 2 == 0 ? 0xFFFFD040 : 0xFFFF3030;
                outline(g, x - 1, y - 1, box + 2, box + 2, col);
            }
            if (allStopped && three && ((int) age / 3) % 2 == 0) outline(g, x - 1, y - 1, box + 2, box + 2, a == 0 ? CasinoFx.rainbow((int) age * 20) : 0xFFFFD040);
        }
        if (slotReach() && age >= slotStop(1) && age < slotStop(2)) {
            float s = 1.2F + Mth.sin(age * 0.6F) * 0.12F;
            g.pose().pushPose();
            g.pose().translate(cx, y + box + 8, 0);
            g.pose().scale(s, s, 1);
            g.drawCenteredString(font, a == 0 ? "§c§lリーチ！！" : "§e§lリーチ！", 0, 0, 0xFFFFFF);
            g.pose().popPose();
        } else if (allStopped && !three && (a == b || b == c || a == c)) {
            g.drawCenteredString(font, "§eおしい！", cx, y + box + 8, 0xFFFFFF);
        }
    }

    private static void drawSym(GuiGraphics g, Font font, int sym, int x, int y, int box) {
        if (sym == 0) {
            g.pose().pushPose();
            g.pose().translate(x + box / 2F, y + 4, 0);
            g.pose().scale(2.2F, 2.2F, 1);
            g.drawCenteredString(font, "§c§l7", 0, 0, 0xFFFFFF);
            g.pose().popPose();
        } else {
            g.pose().pushPose();
            g.pose().translate(x + 1, y + 1, 0);
            g.pose().scale(1.5F, 1.5F, 1);
            g.renderItem(SLOT_ICON[sym], 0, 0);
            g.pose().popPose();
        }
    }

    private static void drawPoker(GuiGraphics g, Font font, int cx, int y, float age) {
        if (vals.size() < 6) return;
        int w = 20, h = 28, gap = 3, x0 = cx - (w * 5 + gap * 4) / 2;
        int rank = vals.get(5);
        for (int i = 0; i < 5; i++) {
            int x = x0 + i * (w + gap);
            float flip = Mth.clamp((age - i * 3) / 3F, 0, 1);   // 0 = 裏、1 = 表
            // めくれるときに幅が細くなる
            float sx = Math.abs(1 - flip * 2);
            boolean face = flip >= 0.5F;
            g.pose().pushPose();
            g.pose().translate(x + w / 2F, y, 0);
            g.pose().scale(Math.max(0.08F, sx), 1, 1);
            int lx = -w / 2;
            g.fill(lx - 1, -1, lx + w + 1, h + 1, 0xFF1A1A1A);
            if (!face) {
                g.fill(lx, 0, lx + w, h, 0xFF8A1A2A);
                g.fill(lx + 2, 2, lx + w - 2, h - 2, 0xFFB02A3A);
            } else {
                int card = vals.get(i), suit = card / 13;
                g.fill(lx, 0, lx + w, h, rank >= 4 && age >= 16 && ((int) age / 3) % 2 == 0 ? 0xFFFFF4C0 : 0xFFF8F4EA);
                g.drawString(font, RANKS[card % 13], lx + 2, 2, SUIT_COLOR[suit], false);
                g.drawCenteredString(font, SUITS[suit], 0, h / 2, SUIT_COLOR[suit]);
            }
            g.pose().popPose();
        }
        if (age >= 16 && rank == 0) g.drawCenteredString(font, "§7役なし…", cx, y + h + 6, 0xFFFFFF);
    }

    private static void drawDice(GuiGraphics g, Font font, int cx, int y, float age) {
        int pairs = vals.size() / 2;
        for (int i = 0; i < pairs; i++) {
            if (age < i * 6) break;
            boolean rolled = age >= 4 + i * 6;
            int px = cx - (pairs - 1) * 22 + i * 44;
            boolean zoro = rolled && vals.get(i * 2).equals(vals.get(i * 2 + 1));
            for (int k = 0; k < 2; k++) {
                int v = rolled ? vals.get(i * 2 + k) : 1 + Math.floorMod((int) (age * 3) + k * 2 + i, 6);
                int x = px - 19 + k * 20;
                g.fill(x - 1, y - 1, x + 17, y + 17, zoro ? 0xFFFFD040 : 0xFF202020);
                g.fill(x, y, x + 16, y + 16, 0xFFF8F8F8);
                pips(g, x, y, v);
            }
        }
    }

    private static void pips(GuiGraphics g, int x, int y, int v) {
        int col = v == 1 ? 0xFFD02020 : 0xFF202020;
        int[][] at = switch (v) {
            case 1 -> new int[][]{{7, 7}};
            case 2 -> new int[][]{{3, 3}, {11, 11}};
            case 3 -> new int[][]{{3, 3}, {7, 7}, {11, 11}};
            case 4 -> new int[][]{{3, 3}, {11, 3}, {3, 11}, {11, 11}};
            case 5 -> new int[][]{{3, 3}, {11, 3}, {7, 7}, {3, 11}, {11, 11}};
            default -> new int[][]{{3, 3}, {11, 3}, {3, 7}, {11, 7}, {3, 11}, {11, 11}};
        };
        for (int[] p : at) g.fill(x + p[0], y + p[1], x + p[0] + 2, y + p[1] + 2, col);
    }

    private static void drawSevens(GuiGraphics g, Font font, int cx, int y, float age) {
        for (int i = 0; i < 3; i++) {
            int x = cx - 40 + i * 30;
            g.fill(x - 1, y - 1, x + 21, y + 25, CasinoFx.rainbow((int) (age * 20) + i * 60));
            g.fill(x, y, x + 20, y + 24, 0xFFF4EEDC);
            g.pose().pushPose();
            g.pose().translate(x + 10, y + 3, 0);
            g.pose().scale(2.2F, 2.2F, 1);
            g.drawCenteredString(font, "§c§l7", 0, 0, 0xFFFFFF);
            g.pose().popPose();
        }
    }

    /** コインが回りながら上がって落ち、表か裏で止まる */
    private static void drawCoin(GuiGraphics g, Font font, int cx, int y, float age) {
        boolean landed = age >= 16;
        float up = landed ? 0 : Mth.sin(age / 16F * (float) Math.PI) * 18;
        float w = landed ? 1 : Math.abs(Mth.cos(age * 0.9F));
        boolean heads = vals.get(0) == 1;
        boolean showHeads = landed ? heads : Mth.cos(age * 0.9F) > 0;
        int r = 11, cy = Math.round(y + 12 - up);
        int hw = Math.max(1, Math.round(r * w));
        g.fill(cx - hw - 1, cy - r - 1, cx + hw + 1, cy + r + 1, 0xFF6A4A08);
        g.fill(cx - hw, cy - r, cx + hw, cy + r, showHeads ? 0xFFFFD040 : 0xFFD0D8E0);
        if (hw > 5) {
            g.pose().pushPose();
            g.pose().translate(cx, cy - 4, 0);
            g.pose().scale(w, 1, 1);
            g.drawCenteredString(font, showHeads ? "§6§l表" : "§9§l裏", 0, 0, 0xFFFFFF);
            g.pose().popPose();
        }
    }

    /** くじ：銀色をけずると番号が出て、等が決まる */
    private static void drawTicket(GuiGraphics g, Font font, int cx, int y, float age) {
        boolean big = vals.size() > 1 && vals.get(1) == 1;
        int rank = vals.get(0);
        int w = 120, h = 34, x = cx - w / 2;
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, big ? 0xFFFFD040 : 0xFF8A6A3A);
        g.fill(x, y, x + w, y + h, big ? 0xFFFFF4D0 : 0xFFF4EEDC);
        g.drawCenteredString(font, big ? "§6§l一攫千金" : "§c§l宝くじ", cx, y + 3, 0xFFFFFF);
        // けずる所
        int sx = x + 10, sw = w - 20, sy = y + 15, sh = 14;
        String res = rank <= 3 ? new String[]{"1等", "2等", "3等", "4等"}[rank] + "  " + (vals.size() > 2 ? vals.get(2) : 0) + "枚" : "はずれ";
        g.drawCenteredString(font, rank <= 1 ? "§6§l" + res : rank <= 3 ? "§2§l" + res : "§8" + res, cx, sy + 3, 0xFFFFFF);
        float scratched = Mth.clamp(age / 18F, 0, 1);
        int left = sx + Math.round(sw * scratched);
        if (left < sx + sw) {
            g.fill(left, sy, sx + sw, sy + sh, 0xFFB8BCC4);
            for (int i = left; i < sx + sw; i += 6) g.fill(i, sy + 2, Math.min(i + 3, sx + sw), sy + sh - 2, 0xFFA0A4AC);
        }
        if (rank == 0 && age >= 20 && ((int) age / 3) % 2 == 0) outline(g, x - 2, y - 2, w + 4, h + 4, CasinoFx.rainbow((int) age * 20));
    }

    private static void outline(GuiGraphics g, int x, int y, int w, int h, int col) {
        g.fill(x - 1, y - 1, x + w + 1, y, col);
        g.fill(x - 1, y + h, x + w + 1, y + h + 1, col);
        g.fill(x - 1, y, x, y + h, col);
        g.fill(x + w, y, x + w + 1, y + h, col);
    }

    @EventBusSubscriber(modid = JsnCraft.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Register {
        @SubscribeEvent
        public static void onLayers(RegisterGuiLayersEvent event) {
            event.registerAboveAll(JsnCraft.id("gambler_fx"), GamblerHud::render);
        }
    }

    private GamblerHud() {}
}
