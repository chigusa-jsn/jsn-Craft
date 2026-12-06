package com.chigusa.jsncraft.saisen;

import com.chigusa.jsncraft.JsnCraft;
import com.chigusa.jsncraft.casino.Money;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.time.LocalDate;
import java.util.List;

/**
 * 賽銭箱（jsn-furniture の saisenbako）。ふつうに右クリックでお賽銭、しゃがんで右クリックで今まで通りの収納。
 * お賽銭は消える（サーバーのお金が増えすぎないように）。その日の最初のお賽銭でおみくじ → 1時間の御利益（職業経験値・カジノ運）。
 */
@EventBusSubscriber(modid = JsnCraft.MODID)
public final class Saisen {
    public static final ResourceLocation BLOCK = ResourceLocation.fromNamespaceAndPath("jsn_furniture", "saisenbako");
    /** お賽銭の額（チップ何枚分）と名前 */
    public static final long[] AMOUNT = {1, 10, 100, 1000};
    public static final String[] AMOUNT_NAME = {"鉄コイン1枚", "金コイン1枚", "エメラルドコイン1枚", "ダイヤコイン1枚"};

    static final String[] FORTUNE = {"大吉", "中吉", "吉", "小吉", "末吉", "凶"};
    static final ChatFormatting[] COLOR = {ChatFormatting.GOLD, ChatFormatting.YELLOW, ChatFormatting.GREEN, ChatFormatting.AQUA, ChatFormatting.WHITE, ChatFormatting.GRAY};
    /** 御利益：職業経験値の上がり方 / カジノ運（当たりやすさ） */
    static final double[] XP = {0.30, 0.20, 0.15, 0.10, 0.0, 0.0};
    static final double[] CASINO = {0.05, 0.03, 0.0, 0.0, 0.02, 0.0};
    /** お賽銭が多いほど、いい結果が出やすい（大吉〜凶の重み） */
    static final int[][] WEIGHT = {
            {5, 10, 20, 20, 25, 20},
            {10, 15, 25, 20, 20, 10},
            {20, 25, 25, 15, 10, 5},
            {35, 30, 20, 10, 5, 0}};
    static final long BLESS_TICKS = 72_000;   // 1時間

    private static final String DAY = "jsn_saisen_day", UNTIL = "jsn_saisen_until", BXP = "jsn_saisen_xp", BCASINO = "jsn_saisen_casino";

    public static boolean isBox(net.minecraft.world.level.block.state.BlockState s) {
        return BuiltInRegistries.BLOCK.getKey(s.getBlock()).equals(BLOCK);
    }

    @SubscribeEvent
    public static void onUse(PlayerInteractEvent.RightClickBlock e) {
        if (e.getHand() != InteractionHand.MAIN_HAND || e.getEntity().isShiftKeyDown()) return;
        if (!isBox(e.getLevel().getBlockState(e.getPos()))) return;
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.SUCCESS);
        if (e.getLevel().isClientSide && FMLEnvironment.dist.isClient()) com.chigusa.jsncraft.client.SaisenScreen.open(e.getPos());
    }

    /** 死んでも御利益と「今日はもう引いた」は残す */
    @SubscribeEvent
    public static void onClone(net.neoforged.neoforge.event.entity.player.PlayerEvent.Clone e) {
        CompoundTag from = e.getOriginal().getPersistentData(), to = e.getEntity().getPersistentData();
        for (String k : new String[]{DAY, UNTIL, BXP, BCASINO}) if (from.contains(k)) to.put(k, from.get(k).copy());
    }

    // ---------------- 御利益（ほかのところから見る） ----------------

    private static CompoundTag tag(Player p) {
        return p.getPersistentData();
    }

    private static boolean blessed(Player p) {
        return tag(p).getLong(UNTIL) > p.level().getGameTime();
    }

    /** 職業経験値の上がり方（+0.3 なら 30%） */
    public static double xpBonus(Player p) {
        return blessed(p) ? tag(p).getDouble(BXP) : 0;
    }

    /** カジノの当たりやすさ */
    public static double casinoBonus(Player p) {
        return blessed(p) ? tag(p).getDouble(BCASINO) : 0;
    }

    // ---------------- お賽銭 ----------------

    public static void offer(ServerPlayer p, BlockPos pos, int tier) {
        if (tier < 0 || tier >= AMOUNT.length) return;
        if (p.blockPosition().distSqr(pos) > 8 * 8 || !isBox(p.level().getBlockState(pos))) return;
        if (!Money.pay(p, AMOUNT[tier])) {
            p.displayClientMessage(Component.literal("§cお金が足りないよ（" + AMOUNT_NAME[tier] + "）"), true);
            return;
        }
        ServerLevel level = p.serverLevel();
        level.playSound(null, pos, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 0.8F, 1.6F);
        level.playSound(null, pos, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 0.7F, 1.2F);
        level.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 6 + tier * 6, 0.3, 0.3, 0.3, 0.02);

        long today = com.chigusa.jsncraft.loginbonus.LoginBonus.today();   // ログインボーナスと同じ（日本時間の朝5時）で切り替わる
        if (tag(p).getLong(DAY) == today) {
            p.displayClientMessage(Component.literal("§eお賽銭を入れた（" + AMOUNT_NAME[tier] + "）。おみくじは明日また引けるよ"), true);
            return;
        }
        tag(p).putLong(DAY, today);
        com.chigusa.jsncraft.bingo.Bingo.event(p, "omikuji");
        // おみくじ
        int[] w = WEIGHT[tier];
        int sum = 0;
        for (int x : w) sum += x;
        int roll = p.getRandom().nextInt(sum), r = 0;
        while (roll >= w[r]) roll -= w[r++];
        tag(p).putLong(UNTIL, p.level().getGameTime() + BLESS_TICKS);
        tag(p).putDouble(BXP, XP[r]);
        tag(p).putDouble(BCASINO, CASINO[r]);
        if (r == 0) p.addEffect(new MobEffectInstance(MobEffects.LUCK, (int) BLESS_TICKS, 0));

        String bless = blessText(r);
        p.sendSystemMessage(Component.literal("⛩ おみくじ：").withStyle(ChatFormatting.LIGHT_PURPLE)
                .append(Component.literal("【" + FORTUNE[r] + "】").withStyle(COLOR[r], ChatFormatting.BOLD))
                .append(Component.literal(" " + bless).withStyle(ChatFormatting.WHITE)));
        if (r == 0) {
            level.playSound(null, pos, SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8F, 1.4F);
            level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, p.getX(), p.getY() + 1, p.getZ(), 30, 0.5, 0.8, 0.5, 0.3);
            com.chigusa.jsncraft.compat.PhoneBridge.news(p, p.getName().getString() + " がおみくじで大吉を引いた！", "level");
        }
        // おみくじの紙（記念に残る）
        ItemStack paper = new ItemStack(Items.PAPER);
        paper.set(DataComponents.CUSTOM_NAME, Component.literal("おみくじ【" + FORTUNE[r] + "】").withStyle(COLOR[r]).withStyle(s -> s.withItalic(false)));
        paper.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal(LocalDate.ofEpochDay(today) + " に引いた").withStyle(ChatFormatting.GRAY),
                Component.literal(bless).withStyle(ChatFormatting.DARK_PURPLE))));
        if (!p.getInventory().add(paper)) p.drop(paper, false);
    }

    static String blessText(int r) {
        StringBuilder sb = new StringBuilder();
        if (XP[r] > 0) sb.append("職業経験値 +").append(Math.round(XP[r] * 100)).append("%");
        if (CASINO[r] > 0) sb.append(sb.isEmpty() ? "" : "・").append("カジノ運アップ");
        if (r == 0) sb.append("・幸運");
        return sb.isEmpty() ? "御利益はなし…次はいいことあるよ" : sb + "（1時間）";
    }

    // ---------------- 通信 ----------------

    public record OfferPayload(BlockPos pos, int tier) implements CustomPacketPayload {
        public static final Type<OfferPayload> TYPE = new Type<>(JsnCraft.id("saisen_offer"));
        public static final StreamCodec<RegistryFriendlyByteBuf, OfferPayload> STREAM_CODEC = StreamCodec.composite(
                BlockPos.STREAM_CODEC, OfferPayload::pos, ByteBufCodecs.VAR_INT, OfferPayload::tier, OfferPayload::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        public static void handle(OfferPayload p, IPayloadContext c) {
            c.enqueueWork(() -> {
                if (c.player() instanceof ServerPlayer sp) offer(sp, p.pos(), p.tier());
            });
        }
    }

    private Saisen() {}
}
