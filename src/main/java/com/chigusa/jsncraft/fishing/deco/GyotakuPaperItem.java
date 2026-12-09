package com.chigusa.jsncraft.fishing.deco;

import com.chigusa.jsncraft.fishing.FishItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/** 魚拓の和紙：もう片方の手に魚を持って使うと、魚拓がとれる（魚はなくならない） */
public class GyotakuPaperItem extends Item {
    public GyotakuPaperItem(Properties p) {
        super(p);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack paper = player.getItemInHand(hand);
        ItemStack fish = player.getItemInHand(hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        if (!(fish.getItem() instanceof FishItems.FishItem)) {
            if (!level.isClientSide) player.displayClientMessage(Component.literal("もう片方の手に jsn の魚を持って使おう").withStyle(ChatFormatting.GRAY), true);
            return InteractionResultHolder.fail(paper);
        }
        if (!level.isClientSide) {
            ItemStack out = GyotakuItem.of(fish);
            if (!player.getInventory().add(out)) player.drop(out, false);
            if (!player.getAbilities().instabuild) paper.shrink(1);
            level.playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0F, 0.8F);
            player.displayClientMessage(Component.literal("魚拓をとった！").withStyle(ChatFormatting.AQUA), true);
        }
        return InteractionResultHolder.sidedSuccess(paper, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.literal("もう片方の手に魚を持って使うと、魚拓がとれる").withStyle(ChatFormatting.GRAY));
        tip.add(Component.literal("魚はなくならない").withStyle(ChatFormatting.DARK_GRAY));
    }
}
