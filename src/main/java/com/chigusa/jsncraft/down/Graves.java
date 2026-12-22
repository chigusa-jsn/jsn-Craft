package com.chigusa.jsncraft.down;

import com.chigusa.jsncraft.JsnCraft;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.HashSet;

/**
 * 墓：本当に死んだら、死んだ場所に墓ができて、持ち物と経験値が全部入る。
 * 持ち主が右クリック（または壊す）と、防具・左手・Curios は装備した状態で、持ち物は元の場所に戻る。
 * 墓の場所は本人の画面に出る（ウェイポイント）。
 * ネクロマンサー（予定）のソウルリターンで、死んでから5分以内なら墓から本人をよみがえらせられる。
 */
@EventBusSubscriber(modid = JsnCraft.MODID)
public final class Graves {
    private static final String LIST_KEY = "jsn_graves", SAFE_KEY = "jsn_safe_pos";
    public static final long SOUL_RETURN_MS = 5 * 60 * 1000L;
    /** 墓に入れたので経験値をばらまかない人 */
    private static final Set<UUID> NO_XP_DROP = new HashSet<>();

    // ---------------- 墓を作る ----------------

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || e.isCanceled()) return;
        ServerLevel level = p.serverLevel();
        if (level.getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY) || p.isSpectator()) return;
        // パーティーダンジョンの中は、ダンジョンが持ち物を預かる
        if (level.dimension().location().getNamespace().equals("partydungeon")) return;

        Map<String, ItemStack> items = new LinkedHashMap<>();
        Inventory inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (s.isEmpty()) continue;
            if (EnchantmentHelper.has(s, EnchantmentEffectComponents.PREVENT_EQUIPMENT_DROP)) continue;   // 消滅の呪い
            if (keepOnDeath(s)) continue;   // スマホは墓に入れない（jsn-Phone が生き返ったときに戻す）
            items.put("inv:" + i, s.copy());
        }
        for (Map.Entry<String, ItemStack> c : CuriosKeep.takeAll(p).entrySet()) {
            if (EnchantmentHelper.has(c.getValue(), EnchantmentEffectComponents.PREVENT_EQUIPMENT_DROP)) continue;
            items.put("curio:" + c.getKey(), c.getValue());
        }
        int xp = p.totalExperience;
        if (items.isEmpty() && xp <= 0) return;

        BlockPos at = findSpot(level, p);
        if (at == null) {   // 置ける場所がない：ふつうに落とす（Curios だけは足元に）
            for (Map.Entry<String, ItemStack> c : items.entrySet()) if (c.getKey().startsWith("curio:")) p.drop(c.getValue(), true, false);
            return;
        }
        for (int i = 0; i < inv.getContainerSize(); i++) if (!keepOnDeath(inv.getItem(i))) inv.setItem(i, ItemStack.EMPTY);
        BlockState state = ModGraves.GRAVE.get().defaultBlockState().setValue(GraveBlock.FACING, p.getDirection().getOpposite());
        level.setBlock(at, state, 3);
        if (level.getBlockEntity(at) instanceof GraveBlockEntity be) {
            be.fill(p.getUUID(), p.getName().getString(), System.currentTimeMillis(), xp, items);
        }
        NO_XP_DROP.add(p.getUUID());
        addEntry(p, level.dimension(), at);
        p.sendSystemMessage(Component.literal("✝ 墓ができました：").withStyle(ChatFormatting.GRAY)
                .append(Component.literal(at.getX() + ", " + at.getY() + ", " + at.getZ() + "（" + dimName(level.dimension()) + "）").withStyle(ChatFormatting.WHITE))
                .append(Component.literal("　持ち物と経験値は墓の中。右クリックで全部戻ります").withStyle(ChatFormatting.GRAY)));
    }

    /** 墓に入れずに持ち主のところへ残すもの（スマホ） */
    public static boolean keepOnDeath(ItemStack s) {
        return !s.isEmpty() && net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(s.getItem()).toString().equals("jsn_phone:smartphone");
    }

    @SubscribeEvent
    public static void onXpDrop(LivingExperienceDropEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && NO_XP_DROP.remove(p.getUUID())) e.setDroppedExperience(0);
    }

    /** 墓を置く場所：死んだ場所の近く。溶岩・奈落なら、最後に立っていた安全な場所の近く */
    private static BlockPos findSpot(ServerLevel level, ServerPlayer p) {
        BlockPos base = p.blockPosition();
        boolean bad = base.getY() <= level.getMinBuildHeight() + 1 || p.isInLava() || level.getFluidState(base).is(Fluids.LAVA);
        if (bad) {
            CompoundTag t = p.getPersistentData().getCompound(SAFE_KEY);
            if (t.contains("y") && t.getString("dim").equals(level.dimension().location().toString())) {
                base = new BlockPos(t.getInt("x"), t.getInt("y"), t.getInt("z"));
            } else {
                base = new BlockPos(base.getX(), Math.max(base.getY(), level.getMinBuildHeight() + 5), base.getZ());
            }
        }
        base = new BlockPos(base.getX(), Math.min(level.getMaxBuildHeight() - 2, Math.max(level.getMinBuildHeight() + 1, base.getY())), base.getZ());
        for (int r = 0; r <= 6; r++) {
            for (int dy = 0; dy <= 6; dy++) {
                for (int sign : new int[]{1, -1}) {
                    int y = base.getY() + dy * sign;
                    for (int dx = -r; dx <= r; dx++) {
                        for (int dz = -r; dz <= r; dz++) {
                            if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                            BlockPos q = new BlockPos(base.getX() + dx, y, base.getZ() + dz);
                            if (canPlace(level, q)) return q;
                        }
                    }
                    if (dy == 0) break;
                }
            }
        }
        return null;
    }

    private static boolean canPlace(ServerLevel level, BlockPos q) {
        if (q.getY() <= level.getMinBuildHeight() || q.getY() >= level.getMaxBuildHeight()) return false;
        BlockState s = level.getBlockState(q);
        if (!(s.isAir() || s.canBeReplaced()) || level.getFluidState(q).is(Fluids.LAVA)) return false;
        return level.getBlockEntity(q) == null;
    }

    /** 安全な場所（地面に立っていて、溶岩の中でない）を覚えておく */
    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || p.tickCount % 20 != 0) return;
        if (p.onGround() && !p.isInLava() && !p.isInWater() && !Downed.isDowned(p)) {
            CompoundTag t = new CompoundTag();
            t.putString("dim", p.level().dimension().location().toString());
            t.putInt("x", p.getBlockX());
            t.putInt("y", p.getBlockY());
            t.putInt("z", p.getBlockZ());
            p.getPersistentData().put(SAFE_KEY, t);
        }
        // 近くに来たのに墓がなくなっていたら、一覧から消す
        if (p.tickCount % 100 == 0) {
            ListTag list = p.getPersistentData().getList(LIST_KEY, Tag.TAG_COMPOUND);
            boolean changed = false;
            for (int i = list.size() - 1; i >= 0; i--) {
                CompoundTag g = list.getCompound(i);
                if (!g.getString("dim").equals(p.level().dimension().location().toString())) continue;
                BlockPos pos = new BlockPos(g.getInt("x"), g.getInt("y"), g.getInt("z"));
                if (p.blockPosition().closerThan(pos, 24) && p.level().isLoaded(pos) && !(p.level().getBlockEntity(pos) instanceof GraveBlockEntity)) {
                    list.remove(i);
                    changed = true;
                }
            }
            if (changed) {
                p.getPersistentData().put(LIST_KEY, list);
                sync(p);
            }
        }
    }

    // ---------------- 開ける・取り出す ----------------

    /** この人の墓の一覧に、この場所が入っているか */
    public static boolean listed(ServerPlayer p, Level level, BlockPos pos) {
        for (Tag t : p.getPersistentData().getList(LIST_KEY, Tag.TAG_COMPOUND)) {
            CompoundTag g = (CompoundTag) t;
            if (g.getString("dim").equals(level.dimension().location().toString()) && g.getInt("x") == pos.getX() && g.getInt("y") == pos.getY() && g.getInt("z") == pos.getZ()) return true;
        }
        return false;
    }

    /** 持ち主として扱ってよいか。持ち主の記録が消えた墓は、一覧に載っている人か、中身が空ならだれでも */
    public static boolean canTake(ServerPlayer p, GraveBlockEntity be) {
        if (be.isOwner(p)) return true;
        if (be.owner() != null) return false;
        return be.items().isEmpty() || listed(p, be.getLevel(), be.getBlockPos());
    }

    public static void open(ServerPlayer p, GraveBlockEntity be) {
        if (canTake(p, be)) {
            collect(p, be, true);
            return;
        }
        // 管理者：持ち主がいればその人に返す。いなければ管理者があずかる（あとで渡してあげる）
        if (p.hasPermissions(2) && p.isShiftKeyDown()) {
            ServerPlayer owner = be.owner() == null ? null : p.server.getPlayerList().getPlayer(be.owner());
            if (owner != null) {
                collect(owner, be, true);
                p.displayClientMessage(Component.literal("✝ " + be.ownerName() + " の墓の中身を、本人に返した").withStyle(ChatFormatting.GREEN), true);
            } else {
                Map<String, ItemStack> items = be.take();
                restore(p, items);
                be.getLevel().removeBlock(be.getBlockPos(), false);
                p.displayClientMessage(Component.literal("✝ " + be.ownerName() + " がいないので、墓の中身をあずかった（経験値はなし）").withStyle(ChatFormatting.YELLOW), false);
            }
            return;
        }
        p.displayClientMessage(GraveBlock.ownerLine(be).copy().append(Component.literal("（ほかの人の墓は開けられません）").withStyle(ChatFormatting.DARK_GRAY)), false);
    }

    /** 中身を元の場所に戻して、墓を消す */
    public static void collect(ServerPlayer p, GraveBlockEntity be, boolean removeBlock) {
        Map<String, ItemStack> items = be.take();
        int xp = be.xp();
        restore(p, items);
        if (xp > 0) p.giveExperiencePoints(xp);
        BlockPos pos = be.getBlockPos();
        Level level = be.getLevel();
        removeEntry(p, level.dimension(), pos);
        if (removeBlock) level.removeBlock(pos, false);
        if (level instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.SOUL, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 20, 0.3, 0.4, 0.3, 0.02);
        level.playSound(null, pos, SoundEvents.ARMOR_EQUIP_NETHERITE.value(), SoundSource.PLAYERS, 1F, 1F);
        p.displayClientMessage(Component.literal("✝ 持ち物を墓から取り戻した").withStyle(ChatFormatting.GREEN), true);
    }

    /** 経験値は別に渡す。持ち物は元の枠へ（ふさがっていれば空いている所、入らなければ足元） */
    static void restore(ServerPlayer p, Map<String, ItemStack> items) {
        Inventory inv = p.getInventory();
        List<ItemStack> rest = new ArrayList<>();
        Map<String, ItemStack> curios = new LinkedHashMap<>();
        for (Map.Entry<String, ItemStack> e : items.entrySet()) {
            String k = e.getKey();
            if (k.startsWith("curio:")) {
                curios.put(k.substring(6), e.getValue());
                continue;
            }
            int slot = -1;
            try {
                slot = Integer.parseInt(k.substring(4));
            } catch (Exception ignored) {
            }
            if (slot >= 0 && slot < inv.getContainerSize() && inv.getItem(slot).isEmpty()) inv.setItem(slot, e.getValue());
            else rest.add(e.getValue());
        }
        for (ItemStack s : rest) if (!inv.add(s)) p.drop(s, false);
        if (!curios.isEmpty()) CuriosKeep.restore(p, curios);
        p.inventoryMenu.broadcastChanges();
    }

    /** ソウルリターン（ネクロマンサー予定）：死んでから5分以内の墓から、持ち主をその場によみがえらせる */
    public static Component soulReturn(ServerPlayer caster, GraveBlockEntity be) {
        if (System.currentTimeMillis() - be.deathTime() > SOUL_RETURN_MS) return Component.literal("魂はもう遠くへ行ってしまった…（5分をすぎた）");
        ServerPlayer owner = caster.server.getPlayerList().getPlayer(be.owner());
        if (owner == null) return Component.literal(be.ownerName() + " はいまオンラインではない");
        if (owner.isDeadOrDying()) return Component.literal(be.ownerName() + " がまだ復活の画面にいる");
        BlockPos pos = be.getBlockPos();
        ServerLevel level = (ServerLevel) be.getLevel();
        owner.teleportTo(level, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, owner.getYRot(), owner.getXRot());
        collect(owner, be, true);
        owner.setHealth(Math.max(1, owner.getMaxHealth() * 0.5F));
        level.sendParticles(ParticleTypes.SCULK_SOUL, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 40, 0.4, 0.8, 0.4, 0.05);
        level.playSound(null, pos, SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1.5F, 0.8F);
        owner.sendSystemMessage(Component.literal("✦ " + caster.getName().getString() + " のソウルリターンで、墓からよみがえった！").withStyle(ChatFormatting.LIGHT_PURPLE));
        return null;
    }

    /** 墓の場所（一覧の1つ）。time は死んだ時刻（ミリ秒） */
    public record Spot(ResourceKey<Level> dim, BlockPos pos, long time) {}

    /** その人のいちばん新しい墓（なければ null） */
    public static Spot latest(ServerPlayer p) {
        ListTag list = p.getPersistentData().getList(LIST_KEY, Tag.TAG_COMPOUND);
        Spot best = null;
        for (int i = 0; i < list.size(); i++) {
            CompoundTag g = list.getCompound(i);
            ResourceLocation d = ResourceLocation.tryParse(g.getString("dim"));
            if (d == null) continue;
            Spot s = new Spot(ResourceKey.create(Registries.DIMENSION, d), new BlockPos(g.getInt("x"), g.getInt("y"), g.getInt("z")), g.getLong("time"));
            if (best == null || s.time() > best.time()) best = s;
        }
        return best;
    }

    // ---------------- 墓の一覧（ウェイポイント） ----------------

    private static void addEntry(ServerPlayer p, ResourceKey<Level> dim, BlockPos pos) {
        ListTag list = p.getPersistentData().getList(LIST_KEY, Tag.TAG_COMPOUND);
        CompoundTag t = new CompoundTag();
        t.putString("dim", dim.location().toString());
        t.putInt("x", pos.getX());
        t.putInt("y", pos.getY());
        t.putInt("z", pos.getZ());
        t.putLong("time", System.currentTimeMillis());
        list.add(t);
        while (list.size() > 10) list.remove(0);
        p.getPersistentData().put(LIST_KEY, list);
    }

    private static void removeEntry(ServerPlayer p, ResourceKey<Level> dim, BlockPos pos) {
        ListTag list = p.getPersistentData().getList(LIST_KEY, Tag.TAG_COMPOUND);
        for (int i = list.size() - 1; i >= 0; i--) {
            CompoundTag g = list.getCompound(i);
            if (g.getString("dim").equals(dim.location().toString()) && g.getInt("x") == pos.getX() && g.getInt("y") == pos.getY() && g.getInt("z") == pos.getZ()) list.remove(i);
        }
        p.getPersistentData().put(LIST_KEY, list);
        sync(p);
    }

    public static void sync(ServerPlayer p) {
        List<String> out = new ArrayList<>();
        for (Tag t : p.getPersistentData().getList(LIST_KEY, Tag.TAG_COMPOUND)) {
            CompoundTag g = (CompoundTag) t;
            out.add(g.getString("dim") + "|" + g.getInt("x") + "|" + g.getInt("y") + "|" + g.getInt("z") + "|" + g.getLong("time"));
        }
        PacketDistributor.sendToPlayer(p, new DownPayloads.Graves(out));
    }

    static String dimName(ResourceKey<Level> d) {
        if (d == Level.OVERWORLD) return "地上";
        if (d == Level.NETHER) return "ネザー";
        if (d == Level.END) return "エンド";
        return d.location().getPath();
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone e) {
        CompoundTag from = e.getOriginal().getPersistentData();
        for (String k : new String[]{LIST_KEY, SAFE_KEY}) if (from.contains(k)) e.getEntity().getPersistentData().put(k, from.get(k).copy());
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) sync(p);
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) sync(p);
    }

    @SubscribeEvent
    public static void onDim(PlayerEvent.PlayerChangedDimensionEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) sync(p);
    }

    private Graves() {}
}
