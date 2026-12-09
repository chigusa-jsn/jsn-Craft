package com.chigusa.jsncraft.client;

import com.chigusa.jsncraft.JsnCraft;
import com.chigusa.jsncraft.affix.ModAffix;
import com.chigusa.jsncraft.affix.UnidentifiedItem;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

/** 未鑑定の防具・武器の包みを、拾った場所の色にする（下の層だけ色を付ける） */
@EventBusSubscriber(modid = JsnCraft.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class UnidentifiedColors {
    @SubscribeEvent
    public static void onColors(RegisterColorHandlersEvent.Item e) {
        e.register((stack, layer) -> layer == 0 ? 0xFF000000 | UnidentifiedItem.color(UnidentifiedItem.info(stack).place()) : 0xFFFFFFFF,
                ModAffix.UNID_ARMOR.get(), ModAffix.UNID_WEAPON.get());
    }

    private UnidentifiedColors() {}
}
