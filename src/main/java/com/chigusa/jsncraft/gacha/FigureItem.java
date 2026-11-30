package com.chigusa.jsncraft.gacha;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Block;

import java.util.List;

/** フィギュア：置くと台の上に小さなモンスターが立つ。どのモンスターかは custom_data の "figure" */
public class FigureItem extends BlockItem {
    public FigureItem(Block block, Properties props) {
        super(block, props);
    }

    public static ItemStack of(String entityId) {
        ItemStack s = new ItemStack(ModGacha.FIGURE_ITEM.get());
        CompoundTag t = new CompoundTag();
        t.putString("figure", entityId);
        s.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
        return s;
    }

    public static String entityId(ItemStack s) {
        CustomData d = s.get(DataComponents.CUSTOM_DATA);
        return d == null ? "" : d.copyTag().getString("figure");
    }

    /** 色違い：id は「minecraft:cat#calico」のように # のあとが色・柄 */
    public static String variant(String id) {
        int i = id.indexOf('#');
        return i < 0 ? "" : id.substring(i + 1);
    }

    private static final java.util.Map<String, String> VARIANT_NAMES = java.util.Map.ofEntries(
            // ネコ
            java.util.Map.entry("tabby", "トラ"), java.util.Map.entry("black", "黒白"), java.util.Map.entry("red", "茶トラ"),
            java.util.Map.entry("siamese", "シャム"), java.util.Map.entry("british_shorthair", "ブリティッシュショートヘア"),
            java.util.Map.entry("calico", "三毛"), java.util.Map.entry("persian", "ペルシャ"), java.util.Map.entry("ragdoll", "ラグドール"),
            java.util.Map.entry("white", "白"), java.util.Map.entry("jellie", "ジェリー"), java.util.Map.entry("all_black", "黒"),
            // キツネ
            java.util.Map.entry("snow", "雪"),
            // ウーパールーパー
            java.util.Map.entry("lucy", "ピンク"), java.util.Map.entry("wild", "茶色"), java.util.Map.entry("gold", "金"),
            java.util.Map.entry("cyan", "水色"), java.util.Map.entry("blue", "青"),
            // オウム
            java.util.Map.entry("red_blue", "赤"), java.util.Map.entry("green", "緑"), java.util.Map.entry("yellow_blue", "黄"),
            java.util.Map.entry("gray", "灰"),
            // カエル
            java.util.Map.entry("temperate", "オレンジ"), java.util.Map.entry("warm", "白"), java.util.Map.entry("cold", "緑"),
            // ウサギ
            java.util.Map.entry("brown", "茶色"), java.util.Map.entry("white_splotched", "白黒ぶち"), java.util.Map.entry("salt", "ごま塩"),
            // ヒツジ
            java.util.Map.entry("pink", "ピンク"));

    /** 名前：「ネコ（三毛）」のように */
    public static Component label(String id) {
        EntityType<?> t = type(id);
        if (t == null) return Component.literal(id);
        String v = variant(id);
        if (v.isEmpty()) return t.getDescription();
        String vn = VARIANT_NAMES.getOrDefault(v, v);
        if (t == EntityType.SHEEP && v.equals("black")) vn = "黒";
        if (t == EntityType.RABBIT && v.equals("black")) vn = "黒";
        if (t == EntityType.RABBIT && v.equals("white")) vn = "白";
        if (t == EntityType.PARROT && v.equals("blue")) vn = "青";
        return t.getDescription().copy().append("（" + vn + "）");
    }

    public static EntityType<?> type(String id) {
        int hash = id.indexOf('#');
        if (hash >= 0) id = id.substring(0, hash);
        ResourceLocation rl = ResourceLocation.tryParse(id);
        return rl == null || !BuiltInRegistries.ENTITY_TYPE.containsKey(rl) ? null : BuiltInRegistries.ENTITY_TYPE.get(rl);
    }

    @Override
    public Component getName(ItemStack stack) {
        String id = entityId(stack);
        return type(id) == null ? super.getName(stack) : Component.literal("フィギュア：").append(label(id));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.literal("§7置いて飾れるよ（ガチャガチャの景品）"));
    }
}
