package com.chigusa.jsncraft.tower;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

import java.util.List;

/**
 * 試練の塔を組み立てる部品。丸い筒を何階か積み、各階にトライアルスポナー・はしご・窓・明かり、屋上に宝物庫。
 * 乱数は塔ごとの seed で決めるので、どのチャンクから組み立てても同じ形になる。
 */
public class TowerPiece extends StructurePiece {
    private final BlockPos origin;
    private final String theme;
    private final int size;
    private final long seed;
    /** 半径と1階の高さ（塔ごとに保存。昔の塔は 7 / 6 のまま、新しい塔は広い） */
    private final int rad, fh;

    static final int[] FLOORS = {3, 5, 8};
    static final int NEW_RADIUS = 9, NEW_FLOOR_H = 8;
    private static final int OLD_RADIUS = 7, OLD_FLOOR_H = 6;
    private static final int FOUNDATION = 14;

    public TowerPiece(BlockPos origin, String theme, int size, long seed) {
        super(ModTowers.TOWER_PIECE.get(), 0, box(origin, size, NEW_RADIUS, NEW_FLOOR_H));
        this.origin = origin;
        this.theme = theme;
        this.size = size;
        this.seed = seed;
        this.rad = NEW_RADIUS;
        this.fh = NEW_FLOOR_H;
    }

    public TowerPiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(ModTowers.TOWER_PIECE.get(), tag);
        this.origin = new BlockPos(tag.getInt("ox"), tag.getInt("oy"), tag.getInt("oz"));
        this.theme = tag.getString("theme");
        this.size = tag.getInt("size");
        this.seed = tag.getLong("seed");
        this.rad = tag.contains("rad") ? tag.getInt("rad") : OLD_RADIUS;
        this.fh = tag.contains("fh") ? tag.getInt("fh") : OLD_FLOOR_H;
    }

    public BlockPos origin() { return origin; }
    public String theme() { return theme; }
    public int floors() { return FLOORS[size]; }
    public int floorHeight() { return fh; }
    public int radius() { return rad; }

    private static BoundingBox box(BlockPos o, int size, int radius, int floorH) {
        int r = radius + 1;
        int h = FLOORS[size] * floorH + 4;
        // 南は入口の通り道（ENTRY ブロック先まで掘る）のぶん広め
        return new BoundingBox(o.getX() - r, o.getY() - FOUNDATION, o.getZ() - r, o.getX() + r, o.getY() + h, o.getZ() + r + ENTRY);
    }

    /** 入口の前を掘る長さ */
    private static final int ENTRY = 6;

    /** 塔そのもの（丸い壁の内側と土台）か。外側の地面などは壊せるようにするため */
    public boolean isTowerBlock(BlockPos p) {
        int dx = p.getX() - origin.getX(), dz = p.getZ() - origin.getZ();
        if (dist(dx, dz) > rad + 0.5) return false;
        int top = origin.getY() + FLOORS[size] * fh;
        return p.getY() >= origin.getY() - FOUNDATION && p.getY() <= top + 2;
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        tag.putInt("ox", origin.getX());
        tag.putInt("oy", origin.getY());
        tag.putInt("oz", origin.getZ());
        tag.putString("theme", theme);
        tag.putInt("size", size);
        tag.putLong("seed", seed);
        tag.putInt("rad", rad);
        tag.putInt("fh", fh);
    }

    // ---------------- 見た目（テーマ） ----------------

    private BlockState wall(RandomSource r) {
        int x = r.nextInt(100);
        return switch (theme) {
            case "nether" -> x < 70 ? Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState()
                    : x < 90 ? Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS.defaultBlockState()
                    : x < 95 ? Blocks.GILDED_BLACKSTONE.defaultBlockState() : Blocks.BLACKSTONE.defaultBlockState();
            case "end" -> x < 70 ? Blocks.PURPUR_BLOCK.defaultBlockState() : Blocks.END_STONE_BRICKS.defaultBlockState();
            default -> x < 70 ? Blocks.STONE_BRICKS.defaultBlockState()
                    : x < 90 ? Blocks.MOSSY_STONE_BRICKS.defaultBlockState() : Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
        };
    }

    private BlockState accent() {
        return switch (theme) {
            case "nether" -> Blocks.CHISELED_POLISHED_BLACKSTONE.defaultBlockState();
            case "end" -> Blocks.PURPUR_PILLAR.defaultBlockState();
            default -> Blocks.CHISELED_STONE_BRICKS.defaultBlockState();
        };
    }

    private BlockState floor() {
        return switch (theme) {
            case "nether" -> Blocks.CRIMSON_PLANKS.defaultBlockState();
            case "end" -> Blocks.END_STONE_BRICKS.defaultBlockState();
            default -> Blocks.MUD_BRICKS.defaultBlockState();   // 木の床は燃えて消せなくなるので、燃えないレンガに
        };
    }

    private BlockState window() {
        return switch (theme) {
            case "nether" -> Blocks.AIR.defaultBlockState();
            case "end" -> Blocks.PURPLE_STAINED_GLASS.defaultBlockState();
            default -> Blocks.GLASS.defaultBlockState();
        };
    }

    private BlockState light() {
        return switch (theme) {
            case "nether" -> Blocks.SOUL_LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
            case "end" -> Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
            default -> Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
        };
    }

    // ---------------- 組み立て ----------------

    private void put(WorldGenLevel level, BoundingBox chunk, int x, int y, int z, BlockState s) {
        BlockPos p = new BlockPos(x, y, z);
        if (chunk.isInside(p)) level.setBlock(p, s, 2);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator gen, RandomSource ignored,
                            BoundingBox chunk, ChunkPos chunkPos, BlockPos pivot) {
        RandomSource r = RandomSource.create(seed);
        int cx = origin.getX(), y0 = origin.getY(), cz = origin.getZ();
        int rad = this.rad, floors = FLOORS[size], fh = this.fh;
        int top = y0 + floors * fh;
        int ladderX = cx + rad - 1;

        // 土台：地面まで埋める
        for (int dx = -rad; dx <= rad; dx++) {
            for (int dz = -rad; dz <= rad; dz++) {
                if (dist(dx, dz) > rad + 0.5) continue;
                for (int y = y0 - 1; y >= y0 - FOUNDATION; y--) {
                    BlockPos p = new BlockPos(cx + dx, y, cz + dz);
                    if (!chunk.isInside(p)) continue;
                    BlockState here = level.getBlockState(p);
                    if (!here.isAir() && here.getFluidState().isEmpty() && !here.canBeReplaced()) break;
                    level.setBlock(p, wall(r), 2);
                }
            }
        }

        for (int f = 0; f < floors; f++) {
            int yb = y0 + f * fh;
            RandomSource fr = RandomSource.create(seed + f * 31L);
            for (int dx = -rad; dx <= rad; dx++) {
                for (int dz = -rad; dz <= rad; dz++) {
                    double d = dist(dx, dz);
                    if (d > rad + 0.5) continue;
                    int x = cx + dx, z = cz + dz;
                    boolean wallRing = d > rad - 0.5;
                    // 床
                    if (!wallRing) {
                        boolean hole = f > 0 && x == ladderX && z == cz;
                        put(level, chunk, x, yb, z, hole ? ladder() : (f == 0 ? accent() : floor()));
                    }
                    for (int y = yb + (wallRing ? 0 : 1); y < yb + fh; y++) {
                        if (wallRing) {
                            BlockState w = (y == yb) ? accent() : wall(fr);
                            put(level, chunk, x, y, z, w);
                        } else {
                            put(level, chunk, x, y, z, Blocks.AIR.defaultBlockState());
                        }
                    }
                }
            }
            // 窓（ランダムな向きに3〜4つ）
            int wins = 3 + fr.nextInt(2);
            for (int i = 0; i < wins; i++) {
                double a = fr.nextDouble() * Math.PI * 2;
                int wx = cx + (int) Math.round(Math.cos(a) * rad), wz = cz + (int) Math.round(Math.sin(a) * rad);
                if (wx == ladderX + 1 && wz == cz) continue;
                for (int y = yb + 2; y <= yb + Math.min(4, fh - 2); y++) put(level, chunk, wx, y, wz, window());
            }
            // はしご（東の壁ぞい）
            for (int y = yb + 1; y < yb + fh; y++) put(level, chunk, ladderX, y, cz, ladder());
            // 明かり
            put(level, chunk, cx, yb + fh - 1, cz, light());
            // 牢獄の塔：鉄格子の牢屋
            if (size == 2) {
                for (int dx = -rad; dx <= rad; dx++) {
                    for (int dz = -rad; dz <= rad; dz++) {
                        double d = dist(dx, dz);
                        if (d < rad - 2.5 || d > rad - 1.5) continue;
                        if (Math.abs(dx) <= 1 || Math.abs(dz) <= 1) continue;   // 十字の通り道
                        for (int y = yb + 1; y <= yb + 3; y++) put(level, chunk, cx + dx, y, cz + dz, Blocks.IRON_BARS.defaultBlockState());
                    }
                }
            }
            // トライアルスポナー（部屋のまん中から少しずらす）
            BlockPos sp = new BlockPos(cx - 1, yb + 1, cz - 1);
            if (chunk.isInside(sp)) {
                level.setBlock(sp, Blocks.TRIAL_SPAWNER.defaultBlockState(), 2);
                BlockEntity be = level.getBlockEntity(sp);
                if (be != null) be.loadCustomOnly(TowerMobs.spawnerTag(theme, size, f, floors), level.registryAccess());
            }
        }
        // 入口（南）
        for (int y = y0 + 1; y <= y0 + 2; y++) put(level, chunk, cx, y, cz + rad, Blocks.AIR.defaultBlockState());
        // 入口の前が埋まっていたら掘る（幅3・高さ3）。足もとが空いていたら道を敷く
        RandomSource er = RandomSource.create(seed ^ 0xE47L);
        for (int dz = rad + 1; dz <= rad + ENTRY; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                int x = cx + dx, z = cz + dz;
                for (int y = y0 + 1; y <= y0 + 3; y++) {
                    BlockPos p = new BlockPos(x, y, z);
                    if (chunk.isInside(p) && !level.getBlockState(p).isAir()) level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
                }
                BlockPos fp = new BlockPos(x, y0, z);
                if (chunk.isInside(fp)) {
                    BlockState under = level.getBlockState(fp);
                    if (under.isAir() || under.canBeReplaced() || !under.getFluidState().isEmpty()) level.setBlock(fp, wall(er), 2);
                }
            }
        }
        // 屋上
        for (int dx = -rad; dx <= rad; dx++) {
            for (int dz = -rad; dz <= rad; dz++) {
                double d = dist(dx, dz);
                if (d > rad + 0.5) continue;
                int x = cx + dx, z = cz + dz;
                boolean hole = x == ladderX && z == cz;
                put(level, chunk, x, top, z, hole ? ladder() : accent());
                if (d > rad - 0.5) {
                    boolean merlon = ((dx + dz) & 1) == 0 && r.nextInt(5) != 0;   // ところどころ崩れている
                    if (merlon) put(level, chunk, x, top + 1, z, wall(r));
                }
            }
        }
        // 宝物庫
        BlockPos vp = new BlockPos(cx, top + 1, cz);
        if (chunk.isInside(vp)) {
            level.setBlock(vp, ModTowers.VAULT.get().defaultBlockState(), 2);
            if (level.getBlockEntity(vp) instanceof TowerVaultBlockEntity v) v.setup(theme, size);
        }
        // 帰還の魔法陣（宝物庫の西。3×3 の絵、乗ると入口へ）
        put(level, chunk, cx - 4, top + 1, cz, ModTowers.RETURN.get().defaultBlockState());
        // 地上の塔はツタ
        if (theme.equals("overworld")) {
            RandomSource vr = RandomSource.create(seed ^ 0x5EED);
            for (int i = 0; i < 40; i++) {
                double a = vr.nextDouble() * Math.PI * 2;
                int x = cx + (int) Math.round(Math.cos(a) * (rad + 1)), z = cz + (int) Math.round(Math.sin(a) * (rad + 1));
                int y = y0 + vr.nextInt(Math.max(1, floors * fh));
                Direction toWall = Math.abs(Math.cos(a)) > Math.abs(Math.sin(a)) ? (Math.cos(a) > 0 ? Direction.WEST : Direction.EAST)
                        : (Math.sin(a) > 0 ? Direction.NORTH : Direction.SOUTH);
                BlockPos p = new BlockPos(x, y, z);
                if (!chunk.isInside(p) || !level.getBlockState(p).isAir()) continue;
                level.setBlock(p, Blocks.VINE.defaultBlockState().setValue(VineBlock.getPropertyForFace(toWall), true), 2);
            }
        }
    }

    private static BlockState ladder() {
        return Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.WEST);
    }

    private static double dist(int dx, int dz) {
        return Math.sqrt(dx * dx + dz * dz);
    }

    static ListTag list() {
        return new ListTag();
    }

    static List<String> none() {
        return List.of();
    }
}
