package com.chigusa.jsncraft.house;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashMap;
import java.util.Map;

/**
 * 家の設計図。x=左右、y=高さ（0=床。地面と同じ高さ）、z=0 が正面（ドアの側）。
 * 正面が北を向いた形で書き、置くときに回す（{@link #rotation}）。
 */
public final class Blueprint {
    public final String id, name, description;
    public final int sx, sy, sz;
    public final BlockState[] states;   // [y][z][x] の順に並べたもの
    public final boolean builtin;
    /** ブロックについているデータ（チェストの中身・看板の文字・旗の模様など）。states と同じ番号 */
    public final Map<Integer, net.minecraft.nbt.CompoundTag> tiles = new HashMap<>();
    /** 大きさの上限（たて・よこ・高さ） */
    public static final int MAX = 128;

    Blueprint(String id, String name, String description, int sx, int sy, int sz, BlockState[] states, boolean builtin) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.sx = sx;
        this.sy = sy;
        this.sz = sz;
        this.states = states;
        this.builtin = builtin;
    }

    public BlockState at(int x, int y, int z) {
        return states[index(x, y, z)];
    }

    public int index(int x, int y, int z) {
        return (y * sz + z) * sx + x;
    }

    public int blocks() {
        int n = 0;
        for (BlockState s : states) if (!s.isAir()) n++;
        return n;
    }

    /** 置く人の向き（家が広がる向き）→ 回し方。設計図は南へ広がる形 */
    public static Rotation rotation(net.minecraft.core.Direction forward) {
        return switch (forward) {
            case WEST -> Rotation.CLOCKWISE_90;
            case NORTH -> Rotation.CLOCKWISE_180;
            case EAST -> Rotation.COUNTERCLOCKWISE_90;
            default -> Rotation.NONE;
        };
    }

    /** 設計図の中の位置 → ワールドの位置（origin = 正面の真ん中の床） */
    public BlockPos world(BlockPos origin, Rotation r, int x, int y, int z) {
        return origin.offset(new BlockPos(x - sx / 2, y, z).rotate(r));
    }

    public static Blueprint parse(String id, JsonObject o, boolean builtin) {
        JsonArray size = o.getAsJsonArray("size");
        int sx = size.get(0).getAsInt(), sy = size.get(1).getAsInt(), sz = size.get(2).getAsInt();
        if (sx < 1 || sy < 1 || sz < 1 || sx > MAX || sy > MAX || sz > MAX) throw new IllegalArgumentException("大きさがおかしい: " + sx + "x" + sy + "x" + sz);
        Map<Integer, BlockState> pal = new HashMap<>();
        JsonObject p = o.getAsJsonObject("palette");
        for (String k : p.keySet()) {
            String s = p.get(k).getAsString();
            BlockState st;
            try {
                st = BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), s, false).blockState();
            } catch (Exception e) {
                st = Blocks.AIR.defaultBlockState();   // ほかのMODのブロックが外されたときなど
            }
            pal.put(k.codePointAt(0), st);
        }
        BlockState[] states = new BlockState[sx * sy * sz];
        JsonArray layers = o.getAsJsonArray("layers");
        for (int y = 0; y < sy; y++) {
            JsonArray rows = layers.get(y).getAsJsonArray();
            for (int z = 0; z < sz; z++) {
                int[] cps = rows.get(z).getAsString().codePoints().toArray();
                for (int x = 0; x < sx; x++) {
                    BlockState st = x < cps.length ? pal.get(cps[x]) : null;
                    states[(y * sz + z) * sx + x] = st == null ? Blocks.AIR.defaultBlockState() : st;
                }
            }
        }
        String name = o.has("name") ? o.get("name").getAsString() : id;
        String desc = o.has("description") ? o.get("description").getAsString() : "";
        return new Blueprint(id, name, desc, sx, sy, sz, states, builtin);
    }

    /** 保存用の JSON（/house save） */
    public JsonObject toJson() {
        JsonObject o = new JsonObject();
        o.addProperty("name", name);
        o.addProperty("description", description);
        JsonArray size = new JsonArray();
        size.add(sx);
        size.add(sy);
        size.add(sz);
        o.add("size", size);
        Map<BlockState, String> keys = new HashMap<>();
        JsonObject pal = new JsonObject();
        String ascii = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789#$%&*+-=?@^~<>";
        JsonArray layers = new JsonArray();
        for (int y = 0; y < sy; y++) {
            JsonArray rows = new JsonArray();
            for (int z = 0; z < sz; z++) {
                StringBuilder sb = new StringBuilder();
                for (int x = 0; x < sx; x++) {
                    BlockState st = at(x, y, z);
                    String k = keys.get(st);
                    if (k == null) {
                        int i = keys.size();
                        k = st.isAir() ? "." : i < ascii.length() ? String.valueOf(ascii.charAt(i)) : new String(Character.toChars(0x4E00 + i));
                        if (st.isAir() && keys.containsValue(".")) k = ".";
                        keys.put(st, k);
                        pal.addProperty(k, BlockStateParser.serialize(st));
                    }
                    sb.append(k);
                }
                rows.add(sb.toString());
            }
            layers.add(rows);
        }
        o.add("palette", pal);
        o.add("layers", layers);
        return o;
    }

    // ---------------- 大きい設計図用：圧縮した NBT ファイル（/house save で登録した家） ----------------
    public net.minecraft.nbt.CompoundTag toNbt() {
        var t = new net.minecraft.nbt.CompoundTag();
        t.putString("name", name);
        t.putString("description", description);
        t.putIntArray("size", new int[]{sx, sy, sz});
        Map<BlockState, Integer> keys = new HashMap<>();
        var pal = new net.minecraft.nbt.ListTag();
        int[] data = new int[states.length];
        for (int i = 0; i < states.length; i++) {
            BlockState st = states[i];
            Integer k = keys.get(st);
            if (k == null) {
                k = keys.size();
                keys.put(st, k);
                pal.add(net.minecraft.nbt.NbtUtils.writeBlockState(st));
            }
            data[i] = k;
        }
        t.put("palette", pal);
        t.putIntArray("blocks", data);
        var tl = new net.minecraft.nbt.ListTag();
        for (var e : tiles.entrySet()) {
            var o = new net.minecraft.nbt.CompoundTag();
            o.putInt("i", e.getKey());
            o.put("nbt", e.getValue());
            tl.add(o);
        }
        t.put("tiles", tl);
        return t;
    }

    public static Blueprint fromNbt(String id, net.minecraft.nbt.CompoundTag t) {
        int[] size = t.getIntArray("size");
        int sx = size[0], sy = size[1], sz = size[2];
        if (sx < 1 || sy < 1 || sz < 1 || sx > MAX || sy > MAX || sz > MAX) throw new IllegalArgumentException("大きさがおかしい: " + sx + "x" + sy + "x" + sz);
        var pal = t.getList("palette", net.minecraft.nbt.Tag.TAG_COMPOUND);
        BlockState[] ps = new BlockState[pal.size()];
        for (int i = 0; i < ps.length; i++) ps[i] = net.minecraft.nbt.NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), pal.getCompound(i));
        int[] data = t.getIntArray("blocks");
        BlockState[] states = new BlockState[sx * sy * sz];
        for (int i = 0; i < states.length; i++) {
            int k = i < data.length ? data[i] : -1;
            states[i] = k >= 0 && k < ps.length ? ps[k] : Blocks.AIR.defaultBlockState();
        }
        Blueprint b = new Blueprint(id, t.getString("name"), t.getString("description"), sx, sy, sz, states, false);
        var tl = t.getList("tiles", net.minecraft.nbt.Tag.TAG_COMPOUND);
        for (int i = 0; i < tl.size(); i++) b.tiles.put(tl.getCompound(i).getInt("i"), tl.getCompound(i).getCompound("nbt"));
        return b;
    }
}
