package com.chigusa.jsncraft.moon.city;

import com.chigusa.jsncraft.JsnCraft;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import java.util.HashMap;
import java.util.Map;

/**
 * 月の都の餅つき広場の鐘を鳴らすと、臼から玉兎（jsnboss:gyokuto）が飛び出す。
 * 同じ都では20分に1回まで（サーバーを再起動すると数え直し）。
 */
@EventBusSubscriber(modid = JsnCraft.MODID)
public final class GyokutoBell {
    public static final ResourceLocation BOSS = ResourceLocation.fromNamespaceAndPath("jsnboss", "gyokuto");
    private static final long COOLDOWN = 24_000;
    private static final Map<Long, Long> NEXT = new HashMap<>();

    @SubscribeEvent
    public static void onUse(PlayerInteractEvent.RightClickBlock e) {
        if (!(e.getLevel() instanceof ServerLevel level) || !(e.getEntity() instanceof ServerPlayer p)) return;
        BlockPos pos = e.getPos();
        if (!level.getBlockState(pos).is(Blocks.BELL)) return;
        MoonCityPiece city = MoonCityProtect.cityAt(level, pos);
        if (city == null) return;
        BlockPos mortar = city.town().above();
        if (!pos.closerThan(mortar, 5)) return;
        var type = BuiltInRegistries.ENTITY_TYPE.getOptional(BOSS);
        if (type.isEmpty()) return;
        if (!level.getEntities(type.get(), p.getBoundingBox().inflate(64), Entity::isAlive).isEmpty()) return;   // もう出ている
        long key = city.origin().asLong(), now = level.getGameTime();
        Long next = NEXT.get(key);
        if (next != null && now < next) {
            long min = (next - now) / 1200 + 1;
            p.displayClientMessage(Component.literal("臼は静まりかえっている…（あと約" + min + "分）").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        Entity boss = type.get().create(level);
        if (boss == null) return;
        NEXT.put(key, now + COOLDOWN);
        boss.moveTo(mortar.getX() + 0.5, mortar.getY() + 1.1, mortar.getZ() + 0.5, p.getYRot() + 180F, 0F);
        level.addFreshEntity(boss);
        level.sendParticles(ParticleTypes.POOF, mortar.getX() + 0.5, mortar.getY() + 1, mortar.getZ() + 0.5, 60, 0.8, 1.2, 0.8, 0.05);
        level.sendParticles(ParticleTypes.END_ROD, mortar.getX() + 0.5, mortar.getY() + 1, mortar.getZ() + 0.5, 40, 1.0, 2.0, 1.0, 0.05);
        level.playSound(null, mortar, SoundEvents.RABBIT_ATTACK, SoundSource.HOSTILE, 2.0F, 0.5F);
        for (ServerPlayer o : level.players())
            if (o.distanceToSqr(boss) < 64 * 64)
                o.displayClientMessage(Component.literal("§d🐇 臼の中から、玉兎が飛び出した！"), true);
    }

    private GyokutoBell() {}
}
