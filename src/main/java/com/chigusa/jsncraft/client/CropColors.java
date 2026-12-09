package com.chigusa.jsncraft.client;

import com.chigusa.jsncraft.JsnCraft;
import com.chigusa.jsncraft.farming.ModCrops;
import net.minecraft.util.FastColor;
import net.minecraft.world.level.block.StemBlock;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

/** メロンの茎の色（スイカの茎と同じ：育つほど黄色っぽく） */
@EventBusSubscriber(modid = JsnCraft.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class CropColors {
    @SubscribeEvent
    public static void onBlockColors(RegisterColorHandlersEvent.Block e) {
        e.register((state, level, pos, tint) -> {
            int age = state.getValue(StemBlock.AGE);
            return FastColor.ARGB32.color(255, age * 32, 255 - age * 8, age * 4);
        }, ModCrops.MUSKMELON_STEM.get());
        e.register((state, level, pos, tint) -> 0xFFE0C71C, ModCrops.ATTACHED_MUSKMELON_STEM.get());
    }

    private CropColors() {}
}
