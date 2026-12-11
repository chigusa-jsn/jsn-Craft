package com.chigusa.jsncraft.moon;

import com.chigusa.jsncraft.JsnCraft;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** 月の決まりごと：低重力（ジャンプが高く、ふわっと落ちる）と、ずっと残る月の「端」（半径10万） */
@EventBusSubscriber(modid = JsnCraft.MODID)
public final class MoonEvents {
    private static final ResourceLocation GRAVITY = JsnCraft.id("moon/gravity");
    private static final ResourceLocation FALL = JsnCraft.id("moon/fall_damage");
    private static final ResourceLocation SAFE_FALL = JsnCraft.id("moon/safe_fall");
    /** ずっと残る月の端 */
    public static final int EDGE = 100_000;
    /** 月光の秘薬：この時間（ゲーム時間）まで、地球でも低重力 */
    public static final String LOW_GRAVITY = "jsn_low_gravity";

    @SubscribeEvent
    public static void onTick(EntityTickEvent.Post e) {
        if (!(e.getEntity() instanceof LivingEntity le) || le.level().isClientSide || le.tickCount % 20 != 3) return;
        boolean moon = ModMoon.isMoon(le.level()) || le.getPersistentData().getLong(LOW_GRAVITY) > le.level().getGameTime();
        set(le, Attributes.GRAVITY, GRAVITY, moon, -0.6, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        set(le, Attributes.FALL_DAMAGE_MULTIPLIER, FALL, moon, -0.5, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        set(le, Attributes.SAFE_FALL_DISTANCE, SAFE_FALL, moon, 3.0, AttributeModifier.Operation.ADD_VALUE);
    }

    private static void set(LivingEntity le, Holder<Attribute> attr, ResourceLocation id, boolean on, double amount, AttributeModifier.Operation op) {
        AttributeInstance inst = le.getAttribute(attr);
        if (inst == null) return;
        boolean has = inst.hasModifier(id);
        if (on && !has) inst.addTransientModifier(new AttributeModifier(id, amount, op));
        else if (!on && has) inst.removeModifier(id);
    }

    @SubscribeEvent
    public static void onPlayer(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || p.tickCount % 10 != 0 || !p.level().dimension().equals(ModMoon.MOON)) return;
        double x = p.getX(), z = p.getZ();
        if (Math.abs(x) <= EDGE && Math.abs(z) <= EDGE) return;
        double nx = Math.max(-EDGE + 8, Math.min(EDGE - 8, x)), nz = Math.max(-EDGE + 8, Math.min(EDGE - 8, z));
        Entity root = p.getRootVehicle();
        root.teleportTo(nx, root.getY(), nz);   // 乗り物ごと（乗っている人も一緒に動く）
        p.displayClientMessage(Component.literal("§bここが月の果て。これより先へは進めない…"), true);
    }

    /** 満月の鉱脈は、満地球のとき（地球が丸く見える日）に掘ると1個おまけ */
    @SubscribeEvent
    public static void onDrops(net.neoforged.neoforge.event.level.BlockDropsEvent e) {
        if (ModMoon.earthPhase(e.getLevel()) != 0) return;
        // 満月草は、満地球の日に収穫すると種が多い
        if (e.getState().is(ModMoon.FULLMOON_CROP.get()) && ModMoon.FULLMOON_CROP.get().isMaxAge(e.getState())) {
            var pos = e.getPos();
            e.getDrops().add(new net.minecraft.world.entity.item.ItemEntity(e.getLevel(), pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    new net.minecraft.world.item.ItemStack(ModMoon.FULLMOON_SEEDS.get(), 1 + e.getLevel().random.nextInt(2))));
            return;
        }
        if (!e.getState().is(ModMoon.FULL_MOON_VEIN.get())) return;
        boolean gave = false;
        for (var ie : e.getDrops()) if (ie.getItem().is(ModMoon.FULL_MOON_ORE.get())) gave = true;
        if (!gave) return;
        var pos = e.getPos();
        e.getDrops().add(new net.minecraft.world.entity.item.ItemEntity(e.getLevel(), pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                new net.minecraft.world.item.ItemStack(ModMoon.FULL_MOON_ORE.get())));
        if (e.getBreaker() instanceof ServerPlayer p) p.displayClientMessage(Component.literal("§e🌍 満地球の光で、鉱石がひとつ多く取れた！"), true);
    }

    /** 確かめる用：/moon で今のX・Zのまま月の地面へ、/moon back で地上のスポーンへ（OPだけ） */
    @SubscribeEvent
    public static void onCommands(net.neoforged.neoforge.event.RegisterCommandsEvent e) {
        e.getDispatcher().register(net.minecraft.commands.Commands.literal("moon").requires(s -> s.hasPermission(2))
                .executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    var moon = p.server.getLevel(ModMoon.MOON);
                    if (moon == null) {
                        c.getSource().sendFailure(Component.literal("月のディメンションが見つからない"));
                        return 0;
                    }
                    int x = p.getBlockX(), z = p.getBlockZ();
                    moon.getChunk(x >> 4, z >> 4);
                    int y = moon.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, x, z) + 1;
                    p.teleportTo(moon, x + 0.5, y, z + 0.5, p.getYRot(), p.getXRot());
                    return 1;
                })
                .then(net.minecraft.commands.Commands.literal("geode").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    c.getSource().sendSuccess(() -> Component.literal(Geodes.report(p.serverLevel(), p.blockPosition(), 96)), false);
                    return 1;
                }))
                .then(net.minecraft.commands.Commands.literal("spawn").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    c.getSource().sendSuccess(() -> Component.literal(MoonSpawner.diagnose(p.serverLevel(), p)), false);
                    return 1;
                }))
                .then(net.minecraft.commands.Commands.literal("shower").executes(c -> {
                    if (!(c.getSource().getLevel() instanceof net.minecraft.server.level.ServerLevel sl) || !ModMoon.isMoon(sl)) {
                        c.getSource().sendFailure(Component.literal("月の上で使ってね"));
                        return 0;
                    }
                    MeteorShower.start(sl);
                    return 1;
                }))
                .then(net.minecraft.commands.Commands.literal("back").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    var ow = p.server.overworld();
                    var sp = ow.getSharedSpawnPos();
                    p.teleportTo(ow, sp.getX() + 0.5, ow.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, sp.getX(), sp.getZ()) + 1, sp.getZ() + 0.5, p.getYRot(), p.getXRot());
                    return 1;
                })));
    }

    private MoonEvents() {}
}
