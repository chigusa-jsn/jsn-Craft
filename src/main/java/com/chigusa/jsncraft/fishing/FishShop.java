package com.chigusa.jsncraft.fishing;

import com.chigusa.jsncraft.JsnCraft;
import com.chigusa.jsncraft.casino.Money;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * 魚屋さん：魚を売る値段。値段は「チップ（鉄コイン）」で数える。
 *  ランク：ふつう1 / アンコモン2 / レア5 / エピック15 / 伝説50
 *  大きさ（釣ったときに付く）：小×1.0 / 中×1.15 / 大×1.3 / 特大×1.5
 *  今日の目玉：毎日（朝5時に）1種類が2倍
 *  鱗・ヒレ・切り身・魚粉もすこしだけ売れる
 */
public final class FishShop {
    public static final String GRADE = "jsn_fish_grade";
    public static final String[] GRADE_NAME = {"小", "中", "大", "特大"};
    private static final double[] GRADE_MULT = {1.0, 1.15, 1.3, 1.5};
    private static final int[] RANK_PRICE = {1, 2, 5, 15, 50};

    /** 大きさの等級：その魚の大きさの範囲で、どのあたりか */
    public static int gradeOf(FishSpecies sp, float size) {
        double min = sp.size().get(0), max = sp.size().size() > 1 ? sp.size().get(1) : min;
        double t = max <= min ? 0.5 : (size - min) / (max - min);
        return t >= 0.9 ? 3 : t >= 0.6 ? 2 : t >= 0.3 ? 1 : 0;
    }

    public static void setGrade(ItemStack s, int g) {
        CustomData.update(DataComponents.CUSTOM_DATA, s, t -> t.putInt(GRADE, g));
    }

    public static int grade(ItemStack s) {
        CompoundTag t = s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        return t.contains(GRADE) ? t.getInt(GRADE) : -1;
    }

    /** 今日の目玉の魚（アイテムID）。日付で決まるので全員同じ */
    public static ResourceLocation todaysFish() {
        List<ResourceLocation> ids = new ArrayList<>();
        for (var d : FishItems.ALL) ids.add(d.getId());
        if (ids.isEmpty()) return null;
        long day = com.chigusa.jsncraft.loginbonus.LoginBonus.today();
        long h = day * 2654435761L;
        return ids.get((int) Math.floorMod(h, ids.size()));
    }

    /** 1個の値段（チップ）。売れない物は 0 */
    public static double unitPrice(ItemStack s) {
        if (s.isEmpty()) return 0;
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(s.getItem());
        if (s.getItem() instanceof FishItems.FishItem fi) {
            double p = RANK_PRICE[Math.min(4, fi.rank().ordinal())];
            int g = grade(s);
            p *= g >= 0 ? GRADE_MULT[g] : 1.0;
            if (id.equals(todaysFish())) p *= 2;
            return p;
        }
        if (KitchenKnifeItem.isFish(s)) return id.equals(todaysFish()) ? 2 : 1;   // バニラの魚
        for (int i = 0; i < 4; i++) {
            double w = i == 0 ? 1 : 2;
            if (s.is(FishParts.SCALES.get(i).get()) || s.is(FishParts.FINS.get(i).get())) return 0.2 * w;
            if (s.is(FishParts.FILLETS.get(i).get())) return 0.3 * w;
            if (s.is(FishParts.POWDERS.get(i).get())) return 0.25 * w;
        }
        return 0;
    }

    public static double price(ItemStack s) {
        return unitPrice(s) * s.getCount();
    }

    /** 売る：値段の合計（端数は切り捨て）をお金で渡す。渡せたチップ数を返す */
    public static long sell(ServerPlayer p, List<ItemStack> stacks) {
        double total = 0;
        for (ItemStack s : stacks) total += price(s);
        long chips = (long) Math.floor(total);
        if (chips <= 0) return 0;
        Money.give(p, chips);
        return chips;
    }

    @EventBusSubscriber(modid = JsnCraft.MODID, value = Dist.CLIENT)
    public static final class Tooltip {
        @SubscribeEvent
        public static void onTooltip(ItemTooltipEvent e) {
            int g = grade(e.getItemStack());
            if (g >= 0) e.getToolTip().add(1, Component.literal("大きさ：" + GRADE_NAME[g]).withStyle(g >= 3 ? ChatFormatting.GOLD : ChatFormatting.GRAY));
        }
    }

    private FishShop() {}
}
