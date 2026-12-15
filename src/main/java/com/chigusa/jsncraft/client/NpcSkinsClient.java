package com.chigusa.jsncraft.client;

import com.chigusa.jsncraft.JsnCraft;
import com.chigusa.jsncraft.npc.NpcSkins;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** サーバーから届いた NPC のスキン画像を、テクスチャとして登録しておく */
public final class NpcSkinsClient {
    private static final Map<String, ResourceLocation> TEX = new LinkedHashMap<>();
    private static int next;

    public static void onSkin(NpcSkins.SkinPayload p) {
        Minecraft mc = Minecraft.getInstance();
        if (p.clear()) {
            for (ResourceLocation r : TEX.values()) mc.getTextureManager().release(r);
            TEX.clear();
        }
        if (p.name().isEmpty() || p.png().length == 0) return;
        try {
            NativeImage img = NativeImage.read(p.png());
            if (img.getHeight() == 32) {
                // 古い形（64×32）は、下半分を足して 64×64 にする（左手・左足は右をうつす）
                NativeImage full = new NativeImage(64, 64, true);
                full.copyFrom(img);
                img.close();
                int[][] r = {{4, 16, 16, 32, 4, 4}, {8, 16, 16, 32, 4, 4}, {0, 20, 24, 32, 4, 12}, {4, 20, 16, 32, 4, 12}, {8, 20, 8, 32, 4, 12},
                        {12, 20, 16, 32, 4, 12}, {44, 16, -8, 32, 4, 4}, {48, 16, -8, 32, 4, 4}, {40, 20, 0, 32, 4, 12}, {44, 20, -8, 32, 4, 12},
                        {48, 20, -16, 32, 4, 12}, {52, 20, -8, 32, 4, 12}};
                for (int[] q : r) full.copyRect(q[0], q[1], q[2], q[3], q[4], q[5], true, false);
                img = full;
            }
            ResourceLocation id = JsnCraft.id("npc_skin/" + (next++));
            mc.getTextureManager().register(id, new DynamicTexture(img));
            ResourceLocation old = TEX.put(p.name(), id);
            if (old != null) mc.getTextureManager().release(old);
        } catch (Exception e) {
            JsnCraft.LOGGER.warn("NPC skin could not be loaded: {}", p.name());
        }
    }

    public static ResourceLocation texture(String name) {
        return TEX.get(name);
    }

    public static List<String> names() {
        return new ArrayList<>(TEX.keySet());
    }

    private NpcSkinsClient() {}
}
