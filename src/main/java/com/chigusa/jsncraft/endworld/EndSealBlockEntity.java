package com.chigusa.jsncraft.endworld;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 封印の中身：呼び出すモブ（jsnboss の id）と、近づく距離。
 * 出したボスが倒される（いなくなる）と、30分たってからまた出せるようになる。
 */
public class EndSealBlockEntity extends BlockEntity {
    /** 倒されてから、また出るまで（30分） */
    public static final long COOLDOWN = 20L * 60 * 30;
    private String mob = "";
    private int range = 10;
    private int up = 1;
    /** 今出ているボス（いなければ null）と、また出せるようになる時刻（ゲームの時間） */
    private java.util.UUID boss;
    private long readyAt;

    public EndSealBlockEntity(BlockPos pos, BlockState state) {
        super(ModEnd.SEAL_BE.get(), pos, state);
    }

    /** 組み立てのときに呼ぶ。up：封印から何ブロック上に出すか */
    public void setup(String mob, int range, int up) {
        this.mob = mob;
        this.range = range;
        this.up = up;
        setChanged();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, EndSealBlockEntity be) {
        if (level.getGameTime() % 20 != 7 || be.mob.isEmpty() || !(level instanceof ServerLevel sl)) return;
        if (level.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL) return;
        long now = level.getGameTime();
        if (be.boss != null) {   // まだ戦っている
            Entity cur = sl.getEntity(be.boss);
            if (cur != null && cur.isAlive()) return;
            be.boss = null;
            be.readyAt = now + COOLDOWN;
            be.setChanged();
        }
        if (now < be.readyAt) {   // 力をためているところ：近くの人に残りの時間を出す
            if (now % 60 == 7) for (ServerPlayer p : sl.players())
                if (!p.isSpectator() && p.blockPosition().closerThan(pos, be.range))
                    p.displayClientMessage(Component.literal("§8封印は力をためている… あと " + ((be.readyAt - now) / 1200 + 1) + " 分"), true);
            return;
        }
        if (now % 40 == 7) sl.sendParticles(ParticleTypes.REVERSE_PORTAL, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 6, 0.3, 0.4, 0.3, 0.02);
        ServerPlayer near = null;
        for (ServerPlayer p : sl.players())
            if (!p.isSpectator() && !p.isCreative() && p.blockPosition().closerThan(pos, be.range)) { near = p; break; }
        if (near == null) return;
        var type = BuiltInRegistries.ENTITY_TYPE.getOptional(ResourceLocation.fromNamespaceAndPath("jsnboss", be.mob));
        if (type.isEmpty()) return;   // jsnboss が入っていない
        Entity e = type.get().create(sl);
        if (e == null) return;
        e.moveTo(pos.getX() + 0.5, pos.getY() + be.up, pos.getZ() + 0.5, sl.random.nextFloat() * 360, 0);
        if (e instanceof Mob m) {
            m.setPersistenceRequired();
            m.setTarget(near);
        }
        sl.addFreshEntity(e);
        sl.sendParticles(ParticleTypes.REVERSE_PORTAL, pos.getX() + 0.5, pos.getY() + 1.5, pos.getZ() + 0.5, 80, 1.0, 1.5, 1.0, 0.1);
        sl.playSound(null, pos, SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 0.8F, 1.4F);
        for (ServerPlayer p : sl.players())
            if (p.blockPosition().closerThan(pos, 40))
                p.displayClientMessage(Component.literal("封印がとけた… 「" + e.getDisplayName().getString() + "」があらわれた！").withStyle(ChatFormatting.LIGHT_PURPLE), true);
        be.boss = e.getUUID();
        be.setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider reg) {
        super.saveAdditional(tag, reg);
        tag.putString("mob", mob);
        tag.putInt("range", range);
        tag.putInt("up", up);
        if (boss != null) tag.putUUID("boss", boss);
        tag.putLong("readyAt", readyAt);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider reg) {
        super.loadAdditional(tag, reg);
        mob = tag.getString("mob");
        range = tag.contains("range") ? tag.getInt("range") : 10;
        up = tag.contains("up") ? tag.getInt("up") : 1;
        boss = tag.hasUUID("boss") ? tag.getUUID("boss") : null;
        readyAt = tag.getLong("readyAt");
    }
}
