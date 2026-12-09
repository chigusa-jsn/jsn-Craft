package com.chigusa.jsncraft.fishing.deco;

import com.chigusa.jsncraft.fishing.FishItems;
import com.chigusa.jsncraft.fishing.FishShop;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;

import java.util.List;

/** 魚拓（壁に飾れる）。どの魚かは custom_data に入れて、置くとブロックに引き継ぐ */
public class GyotakuItem extends BlockItem {
    public static final String FISH = "jsn_gyotaku_fish", GRADE = "jsn_gyotaku_grade";

    public GyotakuItem(Properties p) {
        super(FishDeco.GYOTAKU.get(), p);
    }

    public static ItemStack of(ItemStack fish) {
        ItemStack out = new ItemStack(FishDeco.GYOTAKU_ITEM.get());
        String id = BuiltInRegistries.ITEM.getKey(fish.getItem()).getPath();
        int g = FishShop.grade(fish);
        CustomData.update(DataComponents.CUSTOM_DATA, out, t -> {
            t.putString(FISH, id);
            t.putInt(GRADE, g);
        });
        return out;
    }

    public static String fishOf(ItemStack s) {
        return s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getString(FISH);
    }

    @Override
    public Component getName(ItemStack s) {
        String f = fishOf(s);
        if (f.isEmpty()) return super.getName(s);
        Item fish = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("jsn_craft", f));
        return Component.translatable(fish.getDescriptionId()).append("の魚拓");
    }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
        int g = s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getInt(GRADE);
        if (s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().contains(GRADE) && g >= 0)
            tip.add(Component.literal("大きさ：" + FishShop.GRADE_NAME[Math.min(3, g)]).withStyle(ChatFormatting.GRAY));
        tip.add(Component.literal("壁に向けて使うと飾れる").withStyle(ChatFormatting.DARK_GRAY));
    }
}
