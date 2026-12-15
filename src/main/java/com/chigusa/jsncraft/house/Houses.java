package com.chigusa.jsncraft.house;

import com.chigusa.jsncraft.JsnCraft;
import com.chigusa.jsncraft.npc.ModEntities;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.registries.DeferredItem;

import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 家キット：地面を右クリックすると完成予想（枠）が出て、同じ場所をもう一度右クリックすると、下から少しずつ家が建つ。
 * 設計図は data/jsn_craft/houses/*.json（MODに入っている家）と、ワールドの jsn_houses/*.nbt（/house save で登録した家。古い *.json も読める）。
 * 運営（OP）がキットを使うと、じゃまなブロックも上書きして、ずっと速く建てる（大きい建物用）。
 */
@EventBusSubscriber(modid = JsnCraft.MODID)
public final class Houses {
    public static final DeferredItem<HouseKitItem> KIT = ModEntities.ITEMS.register("house_kit", () -> new HouseKitItem(new Item.Properties().stacksTo(16)));
    /** 1チックに置くブロックの数（少しずつ建っていくように） */
    private static final int PER_TICK = 6, PER_TICK_OP = 1500;
    private static final long CONFIRM_MS = 20_000;

    private static final Map<String, Blueprint> ALL = new LinkedHashMap<>();
    private static final Map<UUID, Pending> PENDING = new HashMap<>();
    private static final List<Task> TASKS = new ArrayList<>();

    record Pending(String id, BlockPos origin, Rotation rot, long until) {}

    /** 建てている途中の家。置く順番はその場で数える（大きい家でも重くならないように） */
    static final class Task {
        final ServerLevel level;
        final Blueprint b;
        final BlockPos origin;
        final Rotation rot;
        final UUID owner;
        final boolean fast;
        final java.util.Set<Long> forced = new java.util.HashSet<>();
        // 下の段から。同じ段では、空気（片付け）→ ふつうのブロック → ドア・ベッド の順
        int y, pass, k, placed;

        Task(ServerLevel level, Blueprint b, BlockPos origin, Rotation rot, UUID owner, boolean fast) {
            this.level = level;
            this.b = b;
            this.origin = origin;
            this.rot = rot;
            this.owner = owner;
            this.fast = fast;
        }

        boolean done() { return y >= b.sy; }

        void advance() {
            if (++k >= b.sx * b.sz) {
                k = 0;
                if (++pass >= 3) { pass = 0; y++; }
            }
        }
    }

    public static void init() {}

    // ---------------- 設計図を読む ----------------
    public static Path savedDir(MinecraftServer server) {
        return server.getWorldPath(LevelResource.ROOT).resolve("jsn_houses");
    }

    public static void reload(MinecraftServer server) {
        ALL.clear();
        for (var e : server.getResourceManager().listResources("houses", rl -> rl.getNamespace().equals(JsnCraft.MODID) && rl.getPath().endsWith(".json")).entrySet()) {
            String id = e.getKey().getPath().substring("houses/".length(), e.getKey().getPath().length() - 5);
            try (Reader r = e.getValue().openAsReader()) {
                ALL.put(id, Blueprint.parse(id, JsonParser.parseReader(r).getAsJsonObject(), true));
            } catch (Exception ex) {
                LogUtils.getLogger().warn("[jsn_craft] 家の設計図を読めませんでした: {}", id, ex);
            }
        }
        Path dir = savedDir(server);
        if (Files.isDirectory(dir)) {
            try (var files = Files.list(dir)) {
                for (Path f : (Iterable<Path>) files::iterator) {
                    String fn = f.getFileName().toString();
                    try {
                        if (fn.endsWith(".nbt")) {
                            String id = fn.substring(0, fn.length() - 4);
                            ALL.put(id, Blueprint.fromNbt(id, net.minecraft.nbt.NbtIo.readCompressed(f, net.minecraft.nbt.NbtAccounter.unlimitedHeap())));
                        } else if (fn.endsWith(".json")) {
                            String id = fn.substring(0, fn.length() - 5);
                            if (Files.exists(dir.resolve(id + ".nbt"))) continue;
                            try (Reader r = Files.newBufferedReader(f, StandardCharsets.UTF_8)) {
                                ALL.put(id, Blueprint.parse(id, JsonParser.parseReader(r).getAsJsonObject(), false));
                            }
                        }
                    } catch (Exception ex) {
                        LogUtils.getLogger().warn("[jsn_craft] 家の設計図を読めませんでした: {}", f, ex);
                    }
                }
            } catch (Exception ex) {
                LogUtils.getLogger().warn("[jsn_craft] jsn_houses を読めませんでした", ex);
            }
        }
    }

    public static Map<String, Blueprint> all(MinecraftServer server) {
        if (ALL.isEmpty()) reload(server);
        return ALL;
    }

    public static Blueprint get(MinecraftServer server, String id) {
        return all(server).get(id);
    }

    public static void save(MinecraftServer server, Blueprint b) throws Exception {
        Path dir = savedDir(server);
        Files.createDirectories(dir);
        net.minecraft.nbt.NbtIo.writeCompressed(b.toNbt(), dir.resolve(b.id + ".nbt"));
        Files.deleteIfExists(dir.resolve(b.id + ".json"));
        ALL.put(b.id, b);
    }

    public static boolean delete(MinecraftServer server, String id) throws Exception {
        boolean ok = Files.deleteIfExists(savedDir(server).resolve(id + ".nbt"));
        ok |= Files.deleteIfExists(savedDir(server).resolve(id + ".json"));
        reload(server);
        return ok;
    }

    @SubscribeEvent
    static void started(ServerStartedEvent e) {
        reload(e.getServer());
    }

    // ---------------- キットを使う ----------------
    /** じゃましていいブロック（自然のもの）。それ以外（建物っぽいもの・箱など）があると建てない */
    static boolean clearable(ServerLevel lv, BlockPos p, BlockState s) {
        if (s.isAir() || s.canBeReplaced()) return true;
        if (lv.getBlockEntity(p) != null || s.getDestroySpeed(lv, p) < 0) return false;
        return s.is(BlockTags.LEAVES) || s.is(BlockTags.LOGS) || s.is(BlockTags.DIRT) || s.is(BlockTags.BASE_STONE_OVERWORLD) || s.is(BlockTags.SAND)
                || s.is(BlockTags.FLOWERS) || s.is(BlockTags.SNOW) || s.is(Blocks.GRAVEL) || s.is(Blocks.CLAY) || s.is(BlockTags.TERRACOTTA)
                || s.is(BlockTags.ICE) || s.is(Blocks.COBWEB) || s.is(BlockTags.SAPLINGS) || s.is(Blocks.SANDSTONE) || s.is(Blocks.RED_SANDSTONE)
                || s.is(Blocks.MOSS_BLOCK) || s.is(Blocks.MUD) || s.is(Blocks.PUMPKIN) || s.is(Blocks.MELON) || s.is(BlockTags.CAVE_VINES)
                || s.is(Blocks.BROWN_MUSHROOM_BLOCK) || s.is(Blocks.RED_MUSHROOM_BLOCK) || s.is(Blocks.MUSHROOM_STEM) || s.is(Blocks.BAMBOO);
    }

    public static void use(ServerPlayer p, ItemStack kit, BlockPos clicked) {
        Blueprint b = get(p.server, HouseKitItem.id(kit));
        if (b == null) {
            p.displayClientMessage(Component.literal("§cこの家の設計図が見つからないよ（" + HouseKitItem.id(kit) + "）"), true);
            return;
        }
        ServerLevel lv = p.serverLevel();
        boolean op = p.hasPermissions(2);       // 運営：じゃまなブロックも上書きして速く建てる
        Direction fwd = p.getDirection();
        Rotation rot = Blueprint.rotation(fwd);
        BlockPos origin = clicked;
        // じゃまなブロックを探す
        List<BlockPos> blocked = new ArrayList<>();
        BlockPos min = null, max = null;
        boolean outside = false;
        for (int y = 0; y < b.sy; y++) for (int z = 0; z < b.sz; z++) for (int x = 0; x < b.sx; x++) {
            BlockPos w = b.world(origin, rot, x, y, z);
            min = min == null ? w : new BlockPos(Math.min(min.getX(), w.getX()), Math.min(min.getY(), w.getY()), Math.min(min.getZ(), w.getZ()));
            max = max == null ? w : new BlockPos(Math.max(max.getX(), w.getX()), Math.max(max.getY(), w.getY()), Math.max(max.getZ(), w.getZ()));
            if (!lv.isInWorldBounds(w) || (!op && !lv.isLoaded(w))) {
                outside = true;
                continue;
            }
            if (!lv.isLoaded(w)) continue;
            if (blocked.size() < 64 && !clearable(lv, w, lv.getBlockState(w))) blocked.add(w);
        }
        BlockPos door = b.world(origin, rot, b.sx / 2, 1, 0);
        boolean people = !lv.getEntitiesOfClass(net.minecraft.world.entity.player.Player.class,
                new net.minecraft.world.phys.AABB(min.getX(), min.getY() + 1, min.getZ(), max.getX() + 1, max.getY() + 1, max.getZ() + 1)).isEmpty();
        boolean ok = (op || blocked.isEmpty()) && !outside && !people;
        PacketDistributor.sendToPlayer(p, new HousePreviewPayload(min, max, door, ok, blocked));
        Pending pd = PENDING.get(p.getUUID());
        long now = System.currentTimeMillis();
        if (ok && pd != null && pd.id.equals(b.id) && pd.origin.equals(origin) && pd.rot == rot && pd.until > now) {
            PENDING.remove(p.getUUID());
            start(p, kit, b, lv, origin, rot);
            return;
        }
        if (!ok) {
            PENDING.remove(p.getUUID());
            p.displayClientMessage(Component.literal(people ? "§c枠の中に人がいるよ。少しはなれてね" : outside ? "§cここは建てられない場所だよ（高さや読み込み範囲の外）"
                    : "§c赤い枠のブロックがじゃまで建てられないよ（" + blocked.size() + (blocked.size() >= 64 ? "個以上" : "個") + "）"), true);
            p.playNotifySound(SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, 0.6F, 1.0F);
            return;
        }
        PENDING.put(p.getUUID(), new Pending(b.id, origin, rot, now + CONFIRM_MS));
        p.displayClientMessage(Component.literal("§a「" + b.name + "」の完成予想を出したよ。§fここでいいなら、同じ場所をもう一度右クリック §7（向きは自分の向き）"
                + (op && !blocked.isEmpty() ? " §e※運営なので、赤い枠のブロックも上書きして建てます" : "")), true);
        p.playNotifySound(SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.8F, 1.0F);
    }

    private static void start(ServerPlayer p, ItemStack kit, Blueprint b, ServerLevel lv, BlockPos origin, Rotation rot) {
        boolean fast = p.hasPermissions(2);
        Task t = new Task(lv, b, origin, rot, p.getUUID(), fast);
        if (fast) {                                   // 大きい家：建て終わるまで、その場所を読み込んだままにする
            BlockPos a = b.world(origin, rot, 0, 0, 0), c = b.world(origin, rot, b.sx - 1, 0, b.sz - 1);
            for (int cx = Math.min(a.getX(), c.getX()) >> 4; cx <= Math.max(a.getX(), c.getX()) >> 4; cx++)
                for (int cz = Math.min(a.getZ(), c.getZ()) >> 4; cz <= Math.max(a.getZ(), c.getZ()) >> 4; cz++) {
                    long key = net.minecraft.world.level.ChunkPos.asLong(cx, cz);
                    if (lv.getForcedChunks().contains(key)) continue;
                    lv.setChunkForced(cx, cz, true);
                    t.forced.add(key);
                }
        }
        TASKS.add(t);
        if (!p.getAbilities().instabuild) kit.shrink(1);
        p.displayClientMessage(Component.literal("§a§l「" + b.name + "」を建てはじめたよ！" + (fast ? " §7（運営モード：速く建てる）" : "")), true);
        lv.playSound(null, origin, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.5F, 1.4F);
    }

    /** 1ブロック置く。置いたら true（何もしなかったら false） */
    private static boolean placeNext(Task t) {
        Blueprint b = t.b;
        int x = t.k % b.sx, z = t.k / b.sx;
        int idx = b.index(x, t.y, z);
        BlockState s0 = b.states[idx];
        // 2マスのもの（扉・ベッド・ふすまや柱時計などの背の高い家具・布団）は、最後にまとめて、形を直さずに置く
        boolean multi = s0.getBlock() instanceof DoorBlock || s0.getBlock() instanceof BedBlock
                || s0.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.DOUBLE_BLOCK_HALF)
                || s0.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.BED_PART)
                || s0.getBlock() instanceof com.chigusa.jsncraft.bulletin.BulletinBlock
                || s0.getProperties().stream().anyMatch(p -> p.getName().equals("part"));   // 露店の看板・景品交換所・クレーンゲームなど
        int want = s0.isAir() ? 0 : multi ? 2 : 1;
        if (want != t.pass) return false;
        BlockPos w = b.world(t.origin, t.rot, x, t.y, z);
        ServerLevel lv = t.level;
        if (!t.fast && !lv.isLoaded(w)) return false;
        BlockState now = lv.getBlockState(w);
        if (s0.isAir() && now.isAir()) return false;
        BlockState s = s0.rotate(lv, w, t.rot);
        if (t.fast && lv.getBlockEntity(w) != null) net.minecraft.world.Clearable.tryClear(lv.getBlockEntity(w));   // 上書きするとき中身をばらまかない
        if (multi) lv.setBlock(w, s, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        else lv.setBlock(w, Block.updateFromNeighbourShapes(s, lv, w), Block.UPDATE_ALL);   // 板ガラス・柵がとなりとつながるように
        var tag = b.tiles.get(idx);
        if (tag != null) {
            var be = lv.getBlockEntity(w);
            if (be != null) {
                try {
                    be.loadWithComponents(tag.copy(), lv.registryAccess());
                    be.setChanged();
                    lv.sendBlockUpdated(w, s, s, Block.UPDATE_CLIENTS);
                } catch (Exception ex) {
                    LogUtils.getLogger().warn("[jsn_craft] 家のブロックのデータを戻せませんでした: {}", w, ex);
                }
            }
        }
        if (!s.isAir() && t.placed % (t.fast ? 60 : 3) == 0) {
            lv.sendParticles(ParticleTypes.CLOUD, w.getX() + 0.5, w.getY() + 0.5, w.getZ() + 0.5, 1, 0.2, 0.2, 0.2, 0.01);
            if (t.placed % (t.fast ? 300 : 9) == 0) lv.playSound(null, w, s.getSoundType(lv, w, null).getPlaceSound(), SoundSource.BLOCKS, 0.6F, 1.0F);
        }
        return true;
    }

    @SubscribeEvent
    static void tick(ServerTickEvent.Post e) {
        if (TASKS.isEmpty()) return;
        for (Iterator<Task> it = TASKS.iterator(); it.hasNext(); ) {
            Task t = it.next();
            int budget = t.fast ? PER_TICK_OP : PER_TICK, steps = budget * 40;
            for (int n = 0; n < budget && steps-- > 0 && !t.done(); t.advance()) {
                if (placeNext(t)) { n++; t.placed++; }
            }
            if (t.fast && !t.done() && t.placed > 0 && e.getServer().getTickCount() % 40 == 0) {
                ServerPlayer op = e.getServer().getPlayerList().getPlayer(t.owner);
                if (op != null) op.displayClientMessage(Component.literal("§7🏗 「" + t.b.name + "」を建築中… " + (t.y * 100 / t.b.sy) + "%"), true);
            }
            if (t.done()) {
                it.remove();
                for (long key : t.forced) t.level.setChunkForced(net.minecraft.world.level.ChunkPos.getX(key), net.minecraft.world.level.ChunkPos.getZ(key), false);
                ServerPlayer p = e.getServer().getPlayerList().getPlayer(t.owner);
                if (p != null) {
                    p.sendSystemMessage(Component.literal("🏠 「" + t.b.name + "」が完成したよ！").withStyle(ChatFormatting.GREEN));
                    p.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.8F, 1.0F);
                }
            }
        }
    }

    /** サーバーを止めるとき：建てかけの家の読み込みを外す */
    @SubscribeEvent
    static void stopping(net.neoforged.neoforge.event.server.ServerStoppingEvent e) {
        for (Task t : TASKS)
            for (long key : t.forced) t.level.setChunkForced(net.minecraft.world.level.ChunkPos.getX(key), net.minecraft.world.level.ChunkPos.getZ(key), false);
        TASKS.clear();
    }

    /** キットを作る（/house give、クリエイティブのタブ） */
    public static ItemStack kit(String id, String name) {
        ItemStack s = new ItemStack(KIT.get());
        HouseKitItem.set(s, id, name);
        return s;
    }


    private Houses() {}
}
