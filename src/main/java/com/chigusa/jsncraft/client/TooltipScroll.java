package com.chigusa.jsncraft.client;

import com.chigusa.jsncraft.JsnCraft;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderTooltipEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;

/**
 * 画面に入りきらない長いツールチップは、上（名前）から見えるようにして、マウスホイールで上下に動かせるようにする。
 * バニラは下にそろえて上が切れるので、ツールチップを描く前に上下にずらし、画面を描き終わったら戻す。
 */
@EventBusSubscriber(modid = JsnCraft.MODID, value = Dist.CLIENT)
public final class TooltipScroll {
    private static int scroll, max;
    private static ItemStack last = ItemStack.EMPTY;
    private static long seen;
    private static boolean pushed;

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onPre(RenderTooltipEvent.Pre e) {
        if (e.isCanceled() || pushed) return;
        var list = e.getComponents();
        int h = list.size() == 1 ? -2 : 0;
        for (ClientTooltipComponent c : list) h += c.getHeight();
        int sh = e.getScreenHeight();
        int need = h + 3;
        if (need + 8 <= sh) return;   // 入りきる
        if (e.getItemStack() != last) {
            last = e.getItemStack();
            scroll = 0;
        }
        max = need + 8 - sh;
        scroll = Math.max(0, Math.min(max, scroll));
        seen = System.currentTimeMillis();
        int vanillaY = sh - need;          // バニラが置く位置（下ぞろえ）
        int want = 4 - scroll;             // 置きたい位置（はじめは上ぞろえ）
        e.getGraphics().pose().pushPose();
        e.getGraphics().pose().translate(0, want - vanillaY, 0);
        pushed = true;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onScreenDrawn(ScreenEvent.Render.Post e) {
        if (!pushed) return;
        e.getGuiGraphics().pose().popPose();
        pushed = false;
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onWheel(ScreenEvent.MouseScrolled.Pre e) {
        if (max <= 0 || System.currentTimeMillis() - seen > 150) return;
        double d = e.getScrollDeltaY();
        if (d == 0) return;
        scroll = Math.max(0, Math.min(max, scroll - (int) Math.signum(d) * 20));
        e.setCanceled(true);
    }

    private TooltipScroll() {}
}
