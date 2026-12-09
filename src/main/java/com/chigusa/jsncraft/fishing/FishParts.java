package com.chigusa.jsncraft.fishing;

import com.chigusa.jsncraft.npc.ModEntities;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.neoforge.registries.DeferredItem;

import java.util.ArrayList;
import java.util.List;

/**
 * 魚をさばいて取れる物（包丁で）：鱗・ヒレ・切り身と、切り身から作る魚粉。
 * 場所ごとに4種類：地上（0）・深海（1）・ネザー（2）・エンド（3）。
 */
public final class FishParts {
    public static final String[] WORLD = {"", "deep_", "nether_", "end_"};
    public static final String[] WORLD_NAME = {"", "深海の", "ネザーの", "エンドの"};

    public static final DeferredItem<KitchenKnifeItem> KNIFE = ModEntities.ITEMS.register("kitchen_knife",
            () -> new KitchenKnifeItem(new Item.Properties().durability(256)));

    public static final List<DeferredItem<Item>> SCALES = new ArrayList<>();
    public static final List<DeferredItem<Item>> FINS = new ArrayList<>();
    public static final List<DeferredItem<Item>> FILLETS = new ArrayList<>();
    public static final List<DeferredItem<FishPowderItem>> POWDERS = new ArrayList<>();

    static {
        for (int i = 0; i < 4; i++) {
            String w = WORLD[i];
            Rarity r = i == 0 ? Rarity.COMMON : Rarity.UNCOMMON;
            SCALES.add(ModEntities.ITEMS.register(w + "fish_scale", () -> new Item(new Item.Properties().rarity(r))));
            FINS.add(ModEntities.ITEMS.register(w + "fish_fin", () -> new Item(new Item.Properties().rarity(r))));
            FILLETS.add(ModEntities.ITEMS.register(w + "fish_fillet", () -> new Item(new Item.Properties().rarity(r)
                    .food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.3F).build()))));
            POWDERS.add(ModEntities.ITEMS.register(w + "fish_powder", () -> new FishPowderItem(new Item.Properties().rarity(r))));
        }
    }

    public static List<DeferredItem<? extends Item>> all() {
        List<DeferredItem<? extends Item>> out = new ArrayList<>();
        out.add(KNIFE);
        for (int i = 0; i < 4; i++) {
            out.add(SCALES.get(i));
            out.add(FINS.get(i));
            out.add(FILLETS.get(i));
            out.add(POWDERS.get(i));
        }
        return out;
    }

    public static void init() {}

    private FishParts() {}
}
