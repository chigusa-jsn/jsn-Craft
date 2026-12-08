package com.chigusa.jsncraft.tower;

import com.chigusa.jsncraft.affix.AffixDrops;
import com.chigusa.jsncraft.affix.Affixes;
import com.chigusa.jsncraft.affix.ModAffix;
import com.chigusa.jsncraft.loginbonus.LoginBonus;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** 宝物庫の中身：テーマと大きさ、だれがいつ開けたか（ふつう・強化それぞれ） */
public class TowerVaultBlockEntity extends BlockEntity {
    private String theme = "overworld";
    private int size;
    private CompoundTag opened = new CompoundTag();   // "n:<uuid>" / "o:<uuid>" → 開けた日

    public TowerVaultBlockEntity(BlockPos pos, BlockState state) {
        super(ModTowers.VAULT_BE.get(), pos, state);
    }

    public void setup(String theme, int size) {
        this.theme = theme;
        this.size = size;
        setChanged();
    }

    /** 段階：地上1〜2 / ネザー2〜3 / エンド3〜4。見張りの塔は低いほう、牢獄の塔は高いほう */
    private int[] tiers() {
        int lo = theme.equals("nether") ? 2 : theme.equals("end") ? 3 : 1;
        return size == 0 ? new int[]{lo, lo} : size == 2 ? new int[]{lo + 1, lo + 1} : new int[]{lo, lo + 1};
    }

    public void open(ServerPlayer p, ItemStack key) {
        boolean ominous = key.is(Items.OMINOUS_TRIAL_KEY);
        if (!ominous && !key.is(Items.TRIAL_KEY)) {
            p.displayClientMessage(Component.literal("宝物庫：塔のてっぺんのスポナーを倒すと出る「試練の鍵」で開く（不吉な鍵なら強化の宝物庫）").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        String k = (ominous ? "o:" : "n:") + p.getUUID();
        long today = LoginBonus.today();
        if (opened.contains(k) && opened.getLong(k) == today) {
            p.displayClientMessage(Component.literal("今日はもう開けた。明日の朝5時にまた開く").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        if (!p.isCreative()) key.shrink(1);
        opened.putLong(k, today);
        setChanged();
        ServerLevel level = (ServerLevel) getLevel();
        int[] t = tiers();
        ItemStack gear = Affixes.randomGear(p.getRandom(), t[0], t[1], AffixDrops.favor(p));
        if (!gear.isEmpty()) {
            Affixes.setUnidentified(gear, ominous ? 2 : 1);
            eject(level, gear);
        }
        int shards = ominous ? 5 + p.getRandom().nextInt(6) : 2 + p.getRandom().nextInt(4);
        eject(level, new ItemStack(ModAffix.SHARD.get(), shards * (size + 1)));
        if (ominous) eject(level, new ItemStack(Items.EMERALD, 2 + p.getRandom().nextInt(4)));
        BlockPos pos = getBlockPos();
        level.playSound(null, pos, ominous ? SoundEvents.VAULT_OPEN_SHUTTER : SoundEvents.VAULT_EJECT_ITEM, SoundSource.BLOCKS, 1F, 1F);
        level.sendParticles(ominous ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.SMALL_FLAME, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 20, 0.3, 0.3, 0.3, 0.02);
        p.displayClientMessage(Component.literal(ominous ? "◆ 強化の宝物庫が開いた！" : "◆ 宝物庫が開いた！").withStyle(ominous ? ChatFormatting.RED : ChatFormatting.GOLD), true);
    }

    private void eject(ServerLevel level, ItemStack s) {
        BlockPos pos = getBlockPos();
        ItemEntity e = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, s);
        e.setDeltaMovement(level.random.nextGaussian() * 0.05, 0.25, level.random.nextGaussian() * 0.05);
        e.setPickUpDelay(10);
        level.addFreshEntity(e);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider reg) {
        super.saveAdditional(tag, reg);
        tag.putString("theme", theme);
        tag.putInt("size", size);
        tag.put("opened", opened);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider reg) {
        super.loadAdditional(tag, reg);
        theme = tag.getString("theme").isEmpty() ? "overworld" : tag.getString("theme");
        size = tag.getInt("size");
        opened = tag.getCompound("opened");
    }
}
