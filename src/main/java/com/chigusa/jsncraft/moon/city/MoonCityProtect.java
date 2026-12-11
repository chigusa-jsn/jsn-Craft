package com.chigusa.jsncraft.moon.city;

import com.chigusa.jsncraft.JsnCraft;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;

/** 月の都のブロックは壊せない・置けない（クリエイティブは除く）。爆発でも壊れない。宝箱は開けられる */
@EventBusSubscriber(modid = JsnCraft.MODID)
public final class MoonCityProtect {
    /** その場所を含む都（なければ null） */
    public static MoonCityPiece cityAt(ServerLevel level, BlockPos pos) {
        var start = level.structureManager().getStructureWithPieceAt(pos, ModMoonCity.CITIES);
        if (!start.isValid()) return null;
        for (StructurePiece piece : start.getPieces())
            if (piece instanceof MoonCityPiece c && c.isCityBlock(pos)) return c;
        return null;
    }

    public static boolean inCity(ServerLevel level, BlockPos pos) {
        return cityAt(level, pos) != null;
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent e) {
        Player p = e.getPlayer();
        if (p == null || p.isCreative() || !(e.getLevel() instanceof ServerLevel sl)) return;
        if (!inCity(sl, e.getPos())) return;
        e.setCanceled(true);
        p.displayClientMessage(Component.literal("月の都のものは壊せない").withStyle(ChatFormatting.GRAY), true);
    }

    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent e) {
        if (!(e.getEntity() instanceof Player p) || p.isCreative() || !(e.getLevel() instanceof ServerLevel sl)) return;
        if (inCity(sl, e.getPos())) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void onExplode(ExplosionEvent.Detonate e) {
        if (!(e.getLevel() instanceof ServerLevel sl)) return;
        e.getAffectedBlocks().removeIf(pos -> inCity(sl, pos));
    }

    private MoonCityProtect() {}
}
