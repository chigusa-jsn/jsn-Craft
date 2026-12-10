package com.chigusa.jsncraft.tower;

import com.chigusa.jsncraft.JsnCraft;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;

/** 試練の塔のブロックは壊せない・置けない（クリエイティブは除く）。爆発でも壊れない */
@EventBusSubscriber(modid = JsnCraft.MODID)
public final class TowerProtect {
    public static final TagKey<Structure> TOWERS = TagKey.create(Registries.STRUCTURE, JsnCraft.id("trial_towers"));

    /** 塔そのもののブロックか（まわりの地面・入口の前は含まない） */
    public static boolean inTower(ServerLevel level, BlockPos pos) {
        var start = level.structureManager().getStructureWithPieceAt(pos, TOWERS);
        if (!start.isValid()) return false;
        for (var piece : start.getPieces())
            if (piece instanceof TowerPiece tp && tp.isTowerBlock(pos)) return true;
        return false;
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent e) {
        Player p = e.getPlayer();
        if (p == null || p.isCreative() || !(e.getLevel() instanceof ServerLevel sl)) return;
        if (e.getState().getBlock() instanceof net.minecraft.world.level.block.BaseFireBlock) return;   // 火は消せる
        if (!inTower(sl, e.getPos())) return;
        e.setCanceled(true);
        p.displayClientMessage(Component.literal("試練の塔のブロックは壊せない").withStyle(ChatFormatting.GRAY), true);
    }

    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent e) {
        if (!(e.getEntity() instanceof Player p) || p.isCreative() || !(e.getLevel() instanceof ServerLevel sl)) return;
        if (inTower(sl, e.getPos())) e.setCanceled(true);
    }

    /** 溶岩などから塔の中に火がつかないように */
    @SubscribeEvent
    public static void onFluidFire(BlockEvent.FluidPlaceBlockEvent e) {
        if (!(e.getLevel() instanceof ServerLevel sl)) return;
        if (e.getNewState().getBlock() instanceof net.minecraft.world.level.block.BaseFireBlock && inTower(sl, e.getPos())) e.setNewState(e.getOriginalState());
    }

    @SubscribeEvent
    public static void onExplode(ExplosionEvent.Detonate e) {
        if (!(e.getLevel() instanceof ServerLevel sl)) return;
        e.getAffectedBlocks().removeIf(pos -> inTower(sl, pos));
    }

    private TowerProtect() {}
}
