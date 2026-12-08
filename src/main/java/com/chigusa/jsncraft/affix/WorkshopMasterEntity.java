package com.chigusa.jsncraft.affix;

import com.chigusa.jsncraft.npc.ReceptionistEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** 工房の親方。右クリックで工房の画面（鑑定・作る・かけら・振り直し・格上げ）。動きは受付嬢と同じ */
public class WorkshopMasterEntity extends ReceptionistEntity {
    public WorkshopMasterEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        setCustomName(Component.literal("工房の親方"));
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (player instanceof ServerPlayer sp) {
            WorkshopService.open(sp);
            playSound(SoundEvents.ANVIL_USE, 0.4F, 1.4F);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }
}
