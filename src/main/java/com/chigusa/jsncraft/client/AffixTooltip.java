package com.chigusa.jsncraft.client;

import com.chigusa.jsncraft.JsnCraft;
import com.chigusa.jsncraft.affix.Affixes;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

import java.util.List;

/** ハクスラ装備のツールチップ：名前をレア度の色にして、すぐ下にレア度と能力を出す */
@EventBusSubscriber(modid = JsnCraft.MODID, value = Dist.CLIENT)
public final class AffixTooltip {
    /** 名前を付けた道具でも、強化の「+N」が見えるように */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onPlus(ItemTooltipEvent e) {
        var st = e.getItemStack();
        if (!st.has(net.minecraft.core.component.DataComponents.CUSTOM_NAME) || e.getToolTip().isEmpty()) return;
        int plus = com.chigusa.jsncraft.smithing.SmithData.plus(st);
        if (plus <= 0) return;
        e.getToolTip().set(0, Component.literal("+" + plus + " ").withStyle(com.chigusa.jsncraft.smithing.SmithData.plusColor(plus), net.minecraft.ChatFormatting.BOLD)
                .append(e.getToolTip().get(0).copy()));
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onTooltip(ItemTooltipEvent e) {
        var d = Affixes.read(e.getItemStack());
        if (d == null) return;
        List<Component> tip = e.getToolTip();
        if (tip.isEmpty()) return;
        if (d.unidentified()) {
            tip.set(0, Component.literal("未鑑定の ").withStyle(net.minecraft.ChatFormatting.DARK_PURPLE).append(tip.get(0).copy()));
        } else {
            tip.set(0, tip.get(0).copy().withStyle(Affixes.RARITY_COLOR[d.rarity()]));
        }
        tip.addAll(1, Affixes.lines(e.getItemStack()));
    }

    private AffixTooltip() {}
}
