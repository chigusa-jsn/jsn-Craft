package com.chigusa.jsncraft.airship;

/** 上昇・下降のキー（本人のパソコンでだけ読む。サーバーでは呼ばれない） */
final class AirshipInputBridge {
    static boolean up() {
        return com.chigusa.jsncraft.client.AirshipInput.up();
    }

    static boolean down() {
        return com.chigusa.jsncraft.client.AirshipInput.down();
    }

    static void sendThrottle(int v) {
        net.neoforged.neoforge.network.PacketDistributor.sendToServer(new VehicleControlPayload(VehicleControlPayload.THROTTLE, v));
    }

    static boolean boost() {
        return com.chigusa.jsncraft.client.AirshipInput.boost();
    }

    private AirshipInputBridge() {}
}
