package com.chigusa.jsncraft.fishing;

import com.chigusa.jsncraft.jewelry.ModJewelry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * 包丁：もう片方の手に魚を持って使うと、魚をさばいて鱗・ヒレ・切り身にする。
 * しゃがんで使うと、まとめて（16匹まで）さばく。シャコガイからは真珠・黒真珠が出ることがある。
 */
public class KitchenKnifeItem extends Item {
    public KitchenKnifeItem(Properties p) {
        super(p);
    }

    /** 魚か（さばけるか） */
    public static boolean isFish(ItemStack s) {
        return s.getItem() instanceof FishItems.FishItem || s.is(Items.COD) || s.is(Items.SALMON) || s.is(Items.TROPICAL_FISH) || s.is(Items.PUFFERFISH);
    }

    /** その魚の場所：0 地上 / 1 深海 / 2 ネザー / 3 エンド */
    public static int world(ItemStack s) {
        ResourceLocation id = FishSpeciesManager.INSTANCE.byItem(s);
        FishSpecies sp = id == null ? null : FishSpeciesManager.INSTANCE.get(id);
        if (sp == null) return 0;
        String dim = sp.dimension().getPath();
        if (dim.equals("the_nether")) return 2;
        if (dim.equals("the_end")) return 3;
        if (sp.biomes().contains("@submarine") || (sp.y().size() > 1 && sp.y().get(1) <= 50)) return 1;
        return 0;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack knife = player.getItemInHand(hand);
        InteractionHand other = hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        ItemStack fish = player.getItemInHand(other);
        if (!isFish(fish)) {
            if (!level.isClientSide) player.displayClientMessage(Component.literal("もう片方の手に魚を持って使おう").withStyle(ChatFormatting.GRAY), true);
            return InteractionResultHolder.fail(knife);
        }
        if (!(level instanceof ServerLevel sl) || !(player instanceof ServerPlayer sp)) return InteractionResultHolder.success(knife);
        int n = player.isShiftKeyDown() ? Math.min(16, fish.getCount()) : 1;
        RandomSource r = player.getRandom();
        int w = world(fish);
        int rank = fish.getItem() instanceof FishItems.FishItem fi ? fi.rank().ordinal() : 0;
        boolean clam = fish.getItem() == FishItems.byName("giant_clam");
        ItemStack shown = fish.copyWithCount(1);
        int pearls = 0, black = 0;
        for (int i = 0; i < n; i++) {
            give(sp, new ItemStack(FishParts.SCALES.get(w).get(), 1 + r.nextInt(2)));
            give(sp, new ItemStack(FishParts.FINS.get(w).get(), 1));
            give(sp, new ItemStack(FishParts.FILLETS.get(w).get(), 1 + (rank >= 2 ? 1 : 0) + (rank >= 4 ? 1 : 0)));
            if (clam) {
                if (r.nextFloat() < 0.12F) { give(sp, new ItemStack(ModJewelry.rawGem("black_pearl"))); black++; }
                else if (r.nextFloat() < 0.35F) { give(sp, new ItemStack(ModJewelry.rawGem("pearl"))); pearls++; }
            }
        }
        fish.shrink(n);
        knife.hurtAndBreak(n, sp, hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
        sl.playSound(null, player.blockPosition(), SoundEvents.SHEEP_SHEAR, SoundSource.PLAYERS, 0.8F, 1.3F);
        sl.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, shown), player.getX(), player.getEyeY() - 0.4, player.getZ(), 8, 0.2, 0.2, 0.2, 0.05);
        if (black > 0) player.displayClientMessage(Component.literal("✦ 黒真珠が出てきた！").withStyle(ChatFormatting.LIGHT_PURPLE), false);
        else if (pearls > 0) player.displayClientMessage(Component.literal("✦ 真珠が出てきた！").withStyle(ChatFormatting.AQUA), false);
        player.getCooldowns().addCooldown(this, 4);
        return InteractionResultHolder.consume(knife);
    }

    private static void give(ServerPlayer p, ItemStack s) {
        if (!p.getInventory().add(s)) p.drop(s, false);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.literal("もう片方の手に魚を持って使うと、さばける").withStyle(ChatFormatting.GRAY));
        tip.add(Component.literal("→ 鱗・ヒレ・切り身（地上・深海・ネザー・エンドで別の物）").withStyle(ChatFormatting.DARK_AQUA));
        tip.add(Component.literal("しゃがんで使うと16匹までまとめてさばく").withStyle(ChatFormatting.DARK_GRAY));
        tip.add(Component.literal("シャコガイからは真珠や黒真珠が出ることも").withStyle(ChatFormatting.DARK_GRAY));
    }
}
