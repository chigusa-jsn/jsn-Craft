package com.chigusa.jsncraft.client;

import com.chigusa.jsncraft.JsnCraft;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.RecipeBookType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;

/**
 * アクセサリー（Curios）の画面では、クラフト目録（緑の本）を出さない。
 * Curios の画面で目録を開くと、画面がくずれるため。ふつうの持ち物画面では今までどおり使える。
 */
@EventBusSubscriber(modid = JsnCraft.MODID, value = Dist.CLIENT)
public final class CuriosRecipeBookFix {
    static boolean curios(Object screen) {
        return screen != null && screen.getClass().getName().toLowerCase().contains("curios");
    }

    @SubscribeEvent
    public static void opening(ScreenEvent.Opening e) {
        if (!curios(e.getNewScreen())) return;
        var p = Minecraft.getInstance().player;
        if (p != null) p.getRecipeBook().setOpen(RecipeBookType.CRAFTING, false);
    }

    @SubscribeEvent
    public static void init(ScreenEvent.Init.Post e) {
        if (!curios(e.getScreen()) || !(e.getScreen() instanceof AbstractContainerScreen<?>)) return;
        // 目録のボタン（20×18 の画像ボタン）を外す
        for (var l : java.util.List.copyOf(e.getListenersList()))
            if (l instanceof ImageButton b && b.getWidth() == 20 && b.getHeight() == 18) e.removeListener(b);
    }

    private CuriosRecipeBookFix() {}
}
