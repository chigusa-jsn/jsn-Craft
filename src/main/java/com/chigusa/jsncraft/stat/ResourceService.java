package com.chigusa.jsncraft.stat;

import com.chigusa.jsncraft.data.ModAttachments;
import com.chigusa.jsncraft.network.ResourceSyncPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * マナとスタミナの管理。毎tick少しずつ回復して、変わったら本人のクライアントに送る。
 * スキルや魔法を作るときは tryUseMana / tryUseStamina を呼べばいい。
 */
public final class ResourceService {

    /** スタミナを使ってから回復が始まるまでの時間（tick）。40 = 2秒 */
    public static final int STAMINA_REGEN_DELAY = 40;

    public static PlayerResources get(ServerPlayer player) {
        return player.getData(ModAttachments.RESOURCES);
    }

    public static float maxMana(ServerPlayer p) {
        return (float) p.getAttributeValue(ModAttributes.MAX_MANA);
    }

    public static float maxStamina(ServerPlayer p) {
        return (float) p.getAttributeValue(ModAttributes.MAX_STAMINA);
    }

    public static void tick(ServerPlayer player) {
        PlayerResources r = get(player);
        float maxMana = maxMana(player);
        float maxStamina = maxStamina(player);
        if (r.mana < 0) r.mana = maxMana;
        if (r.stamina < 0) r.stamina = maxStamina;

        // 1秒(20tick)で回復量の分だけ増える
        r.mana = Math.min(maxMana, r.mana + (float) player.getAttributeValue(ModAttributes.MANA_REGEN) / 20F);
        // スタミナは、使ってから少しのあいだ回復しない
        if (player.level().getGameTime() - r.lastStaminaUse >= STAMINA_REGEN_DELAY) {
            r.stamina = Math.min(maxStamina, r.stamina + (float) player.getAttributeValue(ModAttributes.STAMINA_REGEN) / 20F);
        }

        int m = (int) r.mana, s = (int) r.stamina;
        if (m != r.lastSentMana || s != r.lastSentStamina) {
            r.lastSentMana = m;
            r.lastSentStamina = s;
            PacketDistributor.sendToPlayer(player, new ResourceSyncPayload(r.mana, r.stamina));
        }
    }

    /** 満タンにする（リスポーン時など）。 */
    public static void refill(ServerPlayer player) {
        PlayerResources r = get(player);
        r.mana = maxMana(player);
        r.stamina = maxStamina(player);
        r.lastSentMana = Integer.MIN_VALUE;
    }

    /** jsn-storage のリュック（マナ・スタミナ貯蔵）から足りない分を出してもらう */
    private static java.lang.reflect.Method storageDraw;
    private static boolean storageTried;

    private static boolean fromBag(ServerPlayer player, boolean mana, double need) {
        try {
            if (!storageTried) {
                storageTried = true;
                if (net.neoforged.fml.ModList.get().isLoaded("jsn_storage"))
                    storageDraw = Class.forName("com.chigusa.jsnstorage.upgrade.UpgradeTicker").getMethod("draw", ServerPlayer.class, boolean.class, double.class);
            }
            if (storageDraw == null) return false;
            return (double) storageDraw.invoke(null, player, mana, need) >= need;
        } catch (Throwable t) {
            return false;
        }
    }

    /** 足りなければ、リュックから足りない分だけ先に足しておく（スキルの前など） */
    public static void topUp(ServerPlayer player, float mana, float stamina) {
        PlayerResources r = get(player);
        if (mana > 0 && r.mana < mana && fromBag(player, true, mana - r.mana)) {
            r.mana = mana;
            player.displayClientMessage(net.minecraft.network.chat.Component.literal("リュックのマナを使った").withStyle(net.minecraft.ChatFormatting.AQUA), true);
        }
        if (stamina > 0 && r.stamina < stamina && fromBag(player, false, stamina - r.stamina)) {
            r.stamina = stamina;
            player.displayClientMessage(net.minecraft.network.chat.Component.literal("リュックのスタミナを使った").withStyle(net.minecraft.ChatFormatting.GREEN), true);
        }
    }

    public static boolean tryUseMana(ServerPlayer player, float amount) {
        PlayerResources r = get(player);
        if (r.mana < amount && fromBag(player, true, amount - r.mana)) {
            r.mana = amount;   // リュックから足りない分を足した
            player.displayClientMessage(net.minecraft.network.chat.Component.literal("リュックのマナを使った").withStyle(net.minecraft.ChatFormatting.AQUA), true);
        }
        if (r.mana < amount) return false;
        r.mana -= amount;
        return true;
    }

    public static boolean tryUseStamina(ServerPlayer player, float amount) {
        PlayerResources r = get(player);
        if (r.stamina < amount && fromBag(player, false, amount - r.stamina)) r.stamina = amount;
        if (r.stamina < amount) return false;
        r.stamina -= amount;
        if (amount > 0) r.lastStaminaUse = player.level().getGameTime();
        return true;
    }

    public static void set(ServerPlayer player, float mana, float stamina) {
        PlayerResources r = get(player);
        if (mana >= 0) r.mana = Math.min(mana, maxMana(player));
        if (stamina >= 0) r.stamina = Math.min(stamina, maxStamina(player));
    }

    private ResourceService() {}
}
