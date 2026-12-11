package com.chigusa.jsncraft.moon.city;

import com.chigusa.jsncraft.JsnCraft;
import com.chigusa.jsncraft.moon.ModMoon;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.LodestoneTracker;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.Structure;

import java.util.List;
import java.util.Optional;

/**
 * 都の羅針盤。月の上で右クリックすると、いちばん近い月の都を指す（しゃがんで右クリックで大きな都＝かぐや姫の祭壇）。
 * 針の向きはふつうのコンパスと同じしくみ（磁石石の記録）で、クライアントの angle で回る。
 */
public class MoonCityCompassItem extends Item {
    public static final TagKey<Structure> LARGE = TagKey.create(Registries.STRUCTURE, JsnCraft.id("moon_cities_large"));

    public MoonCityCompassItem(Properties p) {
        super(p);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(level instanceof ServerLevel sl)) return InteractionResultHolder.success(stack);
        if (!ModMoon.isMoon(sl)) {
            player.displayClientMessage(Component.literal("月の上でないと、針は動かない").withStyle(ChatFormatting.GRAY), true);
            return InteractionResultHolder.fail(stack);
        }
        boolean large = player.isShiftKeyDown();
        player.displayClientMessage(Component.literal(large ? "大きな月の都を探している…" : "月の都を探している…").withStyle(ChatFormatting.GRAY), true);
        BlockPos found = sl.findNearestMapStructure(large ? LARGE : ModMoonCity.CITIES, player.blockPosition(), large ? 100 : 50, false);
        if (found == null) {
            player.displayClientMessage(Component.literal("近くに都は見つからなかった").withStyle(ChatFormatting.GRAY), true);
            return InteractionResultHolder.fail(stack);
        }
        stack.set(DataComponents.LODESTONE_TRACKER, new LodestoneTracker(Optional.of(GlobalPos.of(sl.dimension(), found)), false));
        int dist = (int) Math.sqrt(player.blockPosition().distSqr(new BlockPos(found.getX(), player.getBlockY(), found.getZ())));
        player.displayClientMessage(Component.literal((large ? "大きな月の都" : "月の都") + "まで 約" + dist + "ブロック").withStyle(ChatFormatting.YELLOW), true);
        sl.playSound(null, player.blockPosition(), SoundEvents.LODESTONE_COMPASS_LOCK, SoundSource.PLAYERS, 1.0F, 1.2F);
        player.getCooldowns().addCooldown(this, 40);
        return InteractionResultHolder.success(stack);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return stack.has(DataComponents.LODESTONE_TRACKER);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.literal("月の上で右クリック：いちばん近い月の都を指す").withStyle(ChatFormatting.GRAY));
        tip.add(Component.literal("しゃがんで右クリック：大きな月の都（かぐや姫の祭壇）").withStyle(ChatFormatting.GRAY));
    }
}
