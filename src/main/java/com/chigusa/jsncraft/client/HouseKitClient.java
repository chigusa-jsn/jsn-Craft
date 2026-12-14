package com.chigusa.jsncraft.client;

import com.chigusa.jsncraft.JsnCraft;
import com.chigusa.jsncraft.house.HouseCatalog;
import com.chigusa.jsncraft.house.HouseKitItem;
import com.chigusa.jsncraft.house.Houses;
import net.minecraft.client.renderer.item.ItemProperties;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

/** 家キットの絵を、中の家ごとに切り替える（番号は HouseCatalog。一覧にない家はふつうの家キットの絵） */
@EventBusSubscriber(modid = JsnCraft.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class HouseKitClient {
    @SubscribeEvent
    public static void onSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ItemProperties.register(Houses.KIT.get(), JsnCraft.id("house"),
                (stack, level, entity, seed) -> HouseCatalog.index(HouseKitItem.id(stack))));
    }

    private HouseKitClient() {}
}
