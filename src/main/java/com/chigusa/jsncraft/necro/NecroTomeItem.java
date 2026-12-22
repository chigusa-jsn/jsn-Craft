package com.chigusa.jsncraft.necro;

import com.chigusa.jsncraft.secret.Secrets;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * 死霊の書：かくし職業「ネクロマンサー」の鍵。右クリックで、まだ見えない条件の進み具合が読める。
 * 条件がそろった状態で右クリックすると、本が燃えて契約が結ばれる。
 */
public class NecroTomeItem extends Item {
    public NecroTomeItem(Properties p) {
        super(p);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer sp && Secrets.useKey(sp, stack)) {
            stack.shrink(1);   // 本は燃えて、契約のしるしになる
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.literal("黒い革の、古い本。死者の気配がする…").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC));
        lines.add(Component.literal("右クリックで読む").withStyle(ChatFormatting.DARK_GRAY));
    }
}
