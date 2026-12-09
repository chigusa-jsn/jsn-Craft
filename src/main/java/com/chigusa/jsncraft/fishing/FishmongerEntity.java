package com.chigusa.jsncraft.fishing;

import com.chigusa.jsncraft.npc.ReceptionistEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** 魚屋の大将。右クリックで魚を売る画面。動きは受付嬢と同じ */
public class FishmongerEntity extends ReceptionistEntity {
    public FishmongerEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        setCustomName(Component.literal("魚屋の大将"));
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (player instanceof ServerPlayer sp) {
            sp.openMenu(new SimpleMenuProvider((id, inv, pl) -> new FishShopMenu(id, inv), Component.literal("魚屋")));
            playSound(SoundEvents.VILLAGER_YES, 0.6F, 1.0F);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }
}
