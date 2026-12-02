package com.chigusa.jsncraft.client.card;

import com.chigusa.jsncraft.JsnCraft;
import com.chigusa.jsncraft.card.CardItem;
import com.chigusa.jsncraft.card.CardList;
import com.chigusa.jsncraft.card.ModCards;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

@EventBusSubscriber(modid = JsnCraft.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class CardClient {
    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        ModCards.openAlbum = h -> Minecraft.getInstance().setScreen(new AlbumScreen(h));
        ModCards.openBinder = h -> Minecraft.getInstance().setScreen(new BinderScreen(h));
        event.enqueueWork(() -> ItemProperties.register(ModCards.CARD.get(), ResourceLocation.fromNamespaceAndPath(JsnCraft.MODID, "card_rarity"), (stack, level, e, seed) -> {
            CardList.Card c = CardItem.def(stack);
            return c == null ? 0 : Math.min(4, c.rarity()) / 4F;
        }));
    }

    /** 装備中のバインダーを開く（キー・スマホのカードアプリから）。つけていなければ false */
    public static boolean openEquipped() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return false;
        if (com.chigusa.jsncraft.card.CardService.equippedBinder(mc.player).isEmpty()) {
            mc.player.displayClientMessage(net.minecraft.network.chat.Component.literal("§cカードバインダーを装備していないよ（Curiosの「カードバインダー」の枠）"), true);
            return false;
        }
        mc.setScreen(new BinderScreen(null));
        return true;
    }

    public static final net.minecraft.client.KeyMapping BINDER_KEY = new net.minecraft.client.KeyMapping(
            "key.jsn_craft.card_binder", org.lwjgl.glfw.GLFW.GLFW_KEY_U, "key.categories.jsn_craft");

    @SubscribeEvent
    public static void keys(net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent e) {
        e.register(BINDER_KEY);
    }

    @EventBusSubscriber(modid = JsnCraft.MODID, value = Dist.CLIENT)
    public static final class Tick {
        @SubscribeEvent
        public static void tick(net.neoforged.neoforge.client.event.ClientTickEvent.Post e) {
            Minecraft mc = Minecraft.getInstance();
            while (BINDER_KEY.consumeClick()) if (mc.screen == null) openEquipped();
        }
    }

    private CardClient() {}
}
