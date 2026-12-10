package com.chigusa.jsncraft.affix;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;

import java.util.List;

/**
 * 未鑑定の防具・未鑑定の武器（トルネコ風）。中身（職業・部位・段階・レア度・能力）は鑑定したときに決まる。
 * 持っているのは「どこで拾ったか」だけ：{place, lo, hi, src}。同じ場所で拾ったものは重なる。
 */
public class UnidentifiedItem extends Item {
    public static final String KEY = "jsn_unid";
    public final String kind;   // "A" 防具 / "W" 武器

    public UnidentifiedItem(String kind, Properties p) {
        super(p);
        this.kind = kind;
    }

    public record Info(String place, int lo, int hi, int src) {}

    public static ItemStack make(boolean armor, String place, int lo, int hi, int src) {
        ItemStack s = new ItemStack(armor ? ModAffix.UNID_ARMOR.get() : ModAffix.UNID_WEAPON.get());
        CompoundTag t = new CompoundTag();
        t.putString("place", place);
        t.putInt("lo", lo);
        t.putInt("hi", hi);
        t.putInt("src", src);
        CustomData.update(DataComponents.CUSTOM_DATA, s, c -> c.put(KEY, t));
        return s;
    }

    public static Info info(ItemStack s) {
        CustomData cd = s.get(DataComponents.CUSTOM_DATA);
        if (cd == null || !cd.getUnsafe().contains(KEY)) return new Info("overworld", 1, 2, 0);
        CompoundTag t = cd.getUnsafe().getCompound(KEY);
        return new Info(t.getString("place"), Math.max(1, t.getInt("lo")), Math.max(1, t.getInt("hi")), t.getInt("src"));
    }

    /** 拾った場所の名前 */
    public static String placeName(String place) {
        String base = place.replace("tower_", "").replace("ominous_", "");
        String name = switch (base) {
            case "nether" -> "ネザー";
            case "end" -> "エンド";
            case "dungeon" -> "ダンジョン";
            case "boss" -> "ボス";
            default -> "地上";
        };
        if (place.startsWith("ominous_")) return "強化の試練（" + name + "）";
        if (place.startsWith("tower_")) return "試練の塔（" + name + "）";
        return name;
    }

    /** 包みの色（場所ごと） */
    public static int color(String place) {
        if (place.startsWith("ominous_")) return 0x5A1018;
        if (place.startsWith("tower_")) return 0xC8CCD8;
        return switch (place) {
            case "nether" -> 0xC83A2A;
            case "end" -> 0x9A5AD8;
            case "dungeon" -> 0x3A7AD8;
            case "boss" -> 0xE8B030;
            default -> 0x4AA84A;
        };
    }

    @Override
    public Component getName(ItemStack stack) {
        return super.getName(stack).copy().withColor(color(info(stack).place()) == 0x5A1018 ? 0xE04050 : color(info(stack).place()));
    }

    /** 鑑定の値段（チップ何枚分）：場所で変わる。塔は1.5倍、強化の試練は2倍 */
    public static int cost(Info i) {
        String base = i.place().replace("tower_", "").replace("ominous_", "");
        int c = switch (base) {
            case "nether" -> 25;
            case "end" -> 40;
            case "dungeon" -> 30;
            case "boss" -> 50;
            default -> 10;
        };
        if (i.place().startsWith("ominous_")) c *= 2;
        else if (i.place().startsWith("tower_")) c = c * 3 / 2;
        return c;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
        Info i = info(stack);
        tip.add(Component.literal("？？？ 中身は鑑定するまでわからない").withStyle(ChatFormatting.DARK_PURPLE));
        tip.add(Component.literal(placeName(i.place()) + "で見つけた").withStyle(ChatFormatting.GRAY)
                .append(Component.literal("（段階" + (i.lo() == i.hi() ? String.valueOf(i.lo()) : i.lo() + "〜" + i.hi()) + "）").withStyle(ChatFormatting.DARK_GRAY)));
        if (i.src() == 2) tip.add(Component.literal("レア度がとても出やすい").withStyle(ChatFormatting.RED));
        else if (i.src() == 1) tip.add(Component.literal("レア度が少し出やすい").withStyle(ChatFormatting.YELLOW));
        tip.add(Component.literal("工房の親方で鑑定：" + com.chigusa.jsncraft.casino.Money.text(cost(i))).withStyle(ChatFormatting.DARK_GRAY));
    }
}
