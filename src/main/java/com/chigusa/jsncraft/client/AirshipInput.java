package com.chigusa.jsncraft.client;

import com.chigusa.jsncraft.JsnCraft;
import com.chigusa.jsncraft.airship.Airship;
import com.chigusa.jsncraft.airship.VehicleControlPayload;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/** 飛空艇・潜水艦・船のキー：上昇（ジャンプ）・下降（ダッシュ）・ブースト（X で入／切）・大砲（C）・席を移る（J）。X・C・J は操作設定で変えられる */
public final class AirshipInput {
    public static final KeyMapping BOOST = new KeyMapping("key.jsn_craft.vehicle_boost", GLFW.GLFW_KEY_X, "key.categories.jsn_craft");
    public static final KeyMapping FIRE = new KeyMapping("key.jsn_craft.vehicle_fire", GLFW.GLFW_KEY_C, "key.categories.jsn_craft");
    public static final KeyMapping SEAT = new KeyMapping("key.jsn_craft.vehicle_seat", GLFW.GLFW_KEY_J, "key.categories.jsn_craft");
    private static boolean sentBoost;
    /** ブーストはキーを押すたびに入る／切れる（切り替え） */
    private static boolean boostOn;

    public static boolean up() {
        return Minecraft.getInstance().options.keyJump.isDown();
    }

    public static boolean down() {
        return Minecraft.getInstance().options.keySprint.isDown();
    }

    public static boolean boost() {
        return boostOn;
    }

    @EventBusSubscriber(modid = JsnCraft.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Register {
        @SubscribeEvent
        public static void onKeys(RegisterKeyMappingsEvent e) {
            e.register(BOOST);
            e.register(FIRE);
            e.register(SEAT);
        }
    }

    @EventBusSubscriber(modid = JsnCraft.MODID, value = Dist.CLIENT)
    public static final class Tick {
        @SubscribeEvent
        public static void onTick(ClientTickEvent.Post e) {
            Minecraft mc = Minecraft.getInstance();
            boolean pilot = mc.player != null && mc.player.getVehicle() instanceof Airship a && a.getControllingPassenger() == mc.player;
            while (BOOST.consumeClick()) {
                if (!pilot || mc.screen != null) continue;
                boostOn = !boostOn;
                mc.player.displayClientMessage(net.minecraft.network.chat.Component.literal(boostOn ? "🔥 ブースト：入" : "ブースト：切")
                        .withStyle(boostOn ? net.minecraft.ChatFormatting.GOLD : net.minecraft.ChatFormatting.GRAY), true);
            }
            if (!pilot) boostOn = false;   // 降りたら切る
            boolean b = pilot && boostOn;
            if (b != sentBoost) {
                sentBoost = b;
                PacketDistributor.sendToServer(new VehicleControlPayload(VehicleControlPayload.BOOST, b ? 1 : 0));
            }
            while (SEAT.consumeClick())
                if (mc.player != null && mc.player.getVehicle() instanceof Airship && mc.screen == null)
                    PacketDistributor.sendToServer(new VehicleControlPayload(VehicleControlPayload.SEAT, 0));
            while (FIRE.consumeClick())
                if (pilot && mc.screen == null) PacketDistributor.sendToServer(new VehicleControlPayload(VehicleControlPayload.FIRE, 0));
        }
    }

    private AirshipInput() {}
}
