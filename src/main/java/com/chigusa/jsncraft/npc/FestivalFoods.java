package com.chigusa.jsncraft.npc;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredItem;

/** 屋台の食べ物。食べると、ちょっとした効果がつく。ショップNPCの「屋台セット」で並べられる。 */
public final class FestivalFoods {
    private static DeferredItem<Item> food(String id, int n, float sat, MobEffectInstanceSupplier eff, boolean fast) {
        return ModEntities.ITEMS.register(id, () -> {
            FoodProperties.Builder b = new FoodProperties.Builder().nutrition(n).saturationModifier(sat);
            if (eff != null) b.effect(eff::get, 1.0F);
            if (fast) b.fast();
            return new Item(new Item.Properties().food(b.build()));
        });
    }

    interface MobEffectInstanceSupplier {
        MobEffectInstance get();
    }

    public static final DeferredItem<Item> TAKOYAKI = food("takoyaki", 7, 0.7F, () -> new MobEffectInstance(MobEffects.DAMAGE_BOOST, 20 * 60, 0), false);
    public static final DeferredItem<Item> YAKISOBA = food("yakisoba", 8, 0.8F, () -> new MobEffectInstance(MobEffects.DIG_SPEED, 20 * 90, 0), false);
    public static final DeferredItem<Item> RINGO_AME = food("ringo_ame", 4, 0.6F, () -> new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20 * 60, 0), true);
    public static final DeferredItem<Item> WATAAME = food("wataame", 2, 0.3F, () -> new MobEffectInstance(MobEffects.JUMP, 20 * 60, 1), true);
    public static final DeferredItem<Item> YAKI_TOUMOROKOSHI = food("yaki_toumorokoshi", 6, 0.7F, () -> new MobEffectInstance(MobEffects.REGENERATION, 20 * 10, 0), false);
    public static final DeferredItem<Item> IKAYAKI = food("ikayaki", 6, 0.8F, () -> new MobEffectInstance(MobEffects.WATER_BREATHING, 20 * 120, 0), false);
    public static final DeferredItem<Item> KAKIGORI = food("kakigori", 3, 0.3F, () -> new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 20 * 60, 0), true);
    public static final DeferredItem<Item> RAMUNE = food("ramune", 2, 0.2F, () -> new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20 * 30, 1), true);
    public static final DeferredItem<Item> CHOCO_BANANA = food("choco_banana", 5, 0.6F, () -> new MobEffectInstance(MobEffects.LUCK, 20 * 120, 0), true);
    public static final DeferredItem<Item> TAIYAKI = food("taiyaki", 5, 0.6F, () -> new MobEffectInstance(MobEffects.ABSORPTION, 20 * 60, 0), false);

    /** 屋台セット：食べ物を一通り、ふつうの値段で並べる */
    static void preset(ShopNpcEntity n) {
        n.sell.clear();
        n.addSell(new ItemStack(TAKOYAKI.get()), 30);
        n.addSell(new ItemStack(YAKISOBA.get()), 30);
        n.addSell(new ItemStack(IKAYAKI.get()), 25);
        n.addSell(new ItemStack(YAKI_TOUMOROKOSHI.get()), 20);
        n.addSell(new ItemStack(TAIYAKI.get()), 20);
        n.addSell(new ItemStack(RINGO_AME.get()), 15);
        n.addSell(new ItemStack(CHOCO_BANANA.get()), 15);
        n.addSell(new ItemStack(WATAAME.get()), 10);
        n.addSell(new ItemStack(KAKIGORI.get()), 10);
        n.addSell(new ItemStack(RAMUNE.get()), 10);
    }

    public static void init() {}

    private FestivalFoods() {}
}
