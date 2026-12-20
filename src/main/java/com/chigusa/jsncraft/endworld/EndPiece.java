package com.chigusa.jsncraft.endworld;

import com.chigusa.jsncraft.JsnCraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * エンドの建物を組み立てる部品。紫（プルパー）と白（エンドストーンレンガ）の和風の建物。
 * 乱数は建物ごとの seed で決めるので、どのチャンクから組み立てても同じ形になる。
 */
public class EndPiece extends StructurePiece {
    private final BlockPos origin;
    private final String kind;
    private final long seed;

    static final int PAGODA_FLOORS = 5, PAGODA_FH = 9;
    private static final int FOUNDATION = 16;

    public EndPiece(BlockPos origin, String kind, long seed) {
        super(ModEndStructures.END_PIECE.get(), 0, box(origin, kind));
        this.origin = origin;
        this.kind = kind;
        this.seed = seed;
    }

    public EndPiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(ModEndStructures.END_PIECE.get(), tag);
        this.origin = new BlockPos(tag.getInt("ox"), tag.getInt("oy"), tag.getInt("oz"));
        this.kind = tag.getString("kind");
        this.seed = tag.getLong("seed");
    }

    public BlockPos origin() { return origin; }
    public String kind() { return kind; }

    private static BoundingBox box(BlockPos o, String kind) {
        int h = EndStructure.half(kind) + 3;
        int top = switch (kind) {
            case "pagoda" -> PAGODA_FLOORS * PAGODA_FH + 22;
            case "fort" -> 12;
            case "garden" -> 12;
            case "grove" -> 16;
            default -> 10;
        };
        return new BoundingBox(o.getX() - h, o.getY() - FOUNDATION, o.getZ() - h, o.getX() + h, o.getY() + top, o.getZ() + h);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        tag.putInt("ox", origin.getX());
        tag.putInt("oy", origin.getY());
        tag.putInt("oz", origin.getZ());
        tag.putString("kind", kind);
        tag.putLong("seed", seed);
    }

    // ---------------- 材料 ----------------

    private static final BlockState BRICK = Blocks.END_STONE_BRICKS.defaultBlockState();
    private static final BlockState PURPUR = Blocks.PURPUR_BLOCK.defaultBlockState();
    private static final BlockState PILLAR = Blocks.PURPUR_PILLAR.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();

    private static BlockState slab(boolean top) {
        return Blocks.PURPUR_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, top ? SlabType.TOP : SlabType.BOTTOM);
    }

    private static BlockState stair(Direction facing) {
        return Blocks.PURPUR_STAIRS.defaultBlockState().setValue(StairBlock.FACING, facing);
    }

    private static BlockState glow() {
        return ModEnd.UTSURO_STONE.get().defaultBlockState();
    }

    private static BlockState lantern(boolean hanging) {
        return Blocks.SOUL_LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, hanging);
    }

    static ResourceKey<LootTable> loot(String name) {
        return ResourceKey.create(Registries.LOOT_TABLE, JsnCraft.id("chests/" + name));
    }

    // ---------------- 道具 ----------------

    private WorldGenLevel level;
    private BoundingBox chunk;

    private void put(int x, int y, int z, BlockState s) {
        BlockPos p = new BlockPos(x, y, z);
        if (chunk.isInside(p)) level.setBlock(p, s, 2);
    }

    private void fill(int x0, int y0, int z0, int x1, int y1, int z1, BlockState s) {
        for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++)
            for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++)
                for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) put(x, y, z, s);
    }

    /** 足もとが空いていたら、地面まで埋める */
    private void foundation(int x, int z, int y0, BlockState s) {
        for (int y = y0 - 1; y >= y0 - FOUNDATION; y--) {
            BlockPos p = new BlockPos(x, y, z);
            if (!chunk.isInside(p)) continue;
            BlockState here = level.getBlockState(p);
            if (!here.isAir() && here.getFluidState().isEmpty() && !here.canBeReplaced()) break;
            level.setBlock(p, s, 2);
        }
    }

    /** 封印：プレイヤーが range ブロックまで近づくと、一度だけ mob（jsnboss の id）が up ブロック上に出る */
    private void seal(int x, int y, int z, String mob, int range, int up) {
        BlockPos p = new BlockPos(x, y, z);
        if (!chunk.isInside(p)) return;
        level.setBlock(p, ModEnd.SEAL.get().defaultBlockState(), 2);
        if (level.getBlockEntity(p) instanceof EndSealBlockEntity be) be.setup(mob, range, up);
    }

    private void chest(RandomSource r, int x, int y, int z, Direction facing, String table) {
        BlockPos p = new BlockPos(x, y, z);
        if (!chunk.isInside(p)) return;
        createChest(level, chunk, r, p, loot(table), Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, facing));
    }

    /** 石灯籠 */
    private void stoneLantern(int x, int y, int z) {
        put(x, y, z, Blocks.END_STONE_BRICK_WALL.defaultBlockState());
        put(x, y + 1, z, Blocks.END_STONE_BRICK_WALL.defaultBlockState());
        put(x, y + 2, z, lantern(false));
        put(x, y + 3, z, slab(false));
    }

    /** 鳥居（x を中心に、z の位置に横向き） */
    private void torii(int cx, int y, int z, int halfW, int h) {
        for (int s : new int[]{-1, 1}) fill(cx + s * halfW, y, z, cx + s * halfW, y + h - 1, z, PILLAR);
        fill(cx - halfW + 1, y + h - 2, z, cx + halfW - 1, y + h - 2, z, slab(true));   // 貫
        fill(cx - halfW - 1, y + h, z, cx + halfW + 1, y + h, z, PURPUR);                 // 笠木
        put(cx - halfW - 2, y + h, z, stair(Direction.EAST));
        put(cx + halfW + 2, y + h, z, stair(Direction.WEST));
        put(cx, y + h - 1, z, glow());                                                   // 額
    }

    /** 松（トウヒの幹と葉） */
    private void pine(int x, int y, int z, int h) {
        BlockState leaf = Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        for (int i = 0; i < h; i++) put(x, y + i, z, Blocks.SPRUCE_LOG.defaultBlockState());
        for (int k = 0; k < 3; k++) {
            int ly = y + h - 3 + k, r = 2 - k / 2;
            for (int dx = -r; dx <= r; dx++)
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.abs(dx) + Math.abs(dz) > r + 1 || (dx == 0 && dz == 0 && k < 2)) continue;
                    BlockPos p = new BlockPos(x + dx, ly, z + dz);
                    if (chunk.isInside(p) && level.getBlockState(p).isAir()) level.setBlock(p, leaf, 2);
                }
        }
        put(x, y + h, z, leaf);
    }

    // ---------------- 組み立て ----------------

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator gen, RandomSource ignored,
                            BoundingBox chunk, ChunkPos chunkPos, BlockPos pivot) {
        this.level = level;
        this.chunk = chunk;
        RandomSource r = RandomSource.create(seed);
        switch (kind) {
            case "garden" -> garden(r);
            case "fort" -> fort(r);
            case "pagoda" -> pagoda(r);
            case "grove" -> grove(r);
            default -> shrine(r);
        }
    }

    /** 虚ろの社：鳥居と小さなお宮。中にお供えの宝箱 */
    private void shrine(RandomSource r) {
        int cx = origin.getX(), y0 = origin.getY(), cz = origin.getZ();
        for (int dx = -4; dx <= 4; dx++)
            for (int dz = -5; dz <= 4; dz++) {
                foundation(cx + dx, cz + dz, y0, BRICK);
                put(cx + dx, y0, cz + dz, (Math.abs(dx) <= 1 && dz > 0) ? glow() : BRICK);
                fill(cx + dx, y0 + 1, cz + dz, cx + dx, y0 + 6, cz + dz, AIR);
            }
        // お宮
        for (int[] c : new int[][]{{-2, -5}, {2, -5}, {-2, -1}, {2, -1}}) fill(cx + c[0], y0 + 1, cz + c[1], cx + c[0], y0 + 4, cz + c[1], PILLAR);
        fill(cx - 2, y0 + 1, cz - 5, cx + 2, y0 + 3, cz - 5, BRICK);   // 奥の壁
        put(cx - 2, y0 + 1, cz - 3, BRICK); put(cx - 2, y0 + 2, cz - 3, BRICK);
        put(cx + 2, y0 + 1, cz - 3, BRICK); put(cx + 2, y0 + 2, cz - 3, BRICK);
        put(cx - 2, y0 + 3, cz - 3, Blocks.PURPLE_STAINED_GLASS_PANE.defaultBlockState());
        put(cx + 2, y0 + 3, cz - 3, Blocks.PURPLE_STAINED_GLASS_PANE.defaultBlockState());
        // 屋根（3段）
        fill(cx - 3, y0 + 5, cz - 6, cx + 3, y0 + 5, cz, slab(false));
        fill(cx - 2, y0 + 5, cz - 5, cx + 2, y0 + 5, cz - 1, PURPUR);
        fill(cx - 2, y0 + 6, cz - 5, cx + 2, y0 + 6, cz - 1, slab(false));
        fill(cx - 1, y0 + 6, cz - 4, cx + 1, y0 + 6, cz - 2, PURPUR);
        fill(cx, y0 + 7, cz - 5, cx, y0 + 7, cz - 1, slab(false));
        put(cx, y0 + 4, cz - 3, lantern(true));
        chest(r, cx, y0 + 1, cz - 4, Direction.SOUTH, "end_shrine");
        torii(cx, y0 + 1, cz + 4, 2, 5);
        stoneLantern(cx - 4, y0 + 1, cz + 1);
        stoneLantern(cx + 4, y0 + 1, cz + 1);
    }

    /** 浮き庭：苔の庭、泉、松、石灯籠。敵はいない */
    private void garden(RandomSource r) {
        int cx = origin.getX(), y0 = origin.getY(), cz = origin.getZ();
        for (int dx = -7; dx <= 7; dx++)
            for (int dz = -7; dz <= 7; dz++) {
                if (dx * dx + dz * dz > 50) continue;
                foundation(cx + dx, cz + dz, y0, Blocks.END_STONE.defaultBlockState());
                put(cx + dx, y0, cz + dz, r.nextInt(6) == 0 ? Blocks.MOSSY_COBBLESTONE.defaultBlockState() : Blocks.MOSS_BLOCK.defaultBlockState());
                fill(cx + dx, y0 + 1, cz + dz, cx + dx, y0 + 8, cz + dz, AIR);
            }
        // 泉（底が光る）
        for (int dx = -3; dx <= 3; dx++)
            for (int dz = -3; dz <= 3; dz++) {
                int d = dx * dx + dz * dz;
                if (d > 10) continue;
                int x = cx + 2 + dx, z = cz + dz;
                if (d > 6) { put(x, y0, z, Blocks.END_STONE_BRICKS.defaultBlockState()); continue; }
                put(x, y0 - 2, z, glow());
                put(x, y0 - 1, z, Blocks.WATER.defaultBlockState());
                put(x, y0, z, Blocks.WATER.defaultBlockState());
            }
        put(cx + 2, y0 - 1, cz, Blocks.SEA_PICKLE.defaultBlockState());
        // 飛び石
        for (int i = 0; i < 4; i++) put(cx - 5 + i * 2, y0, cz + 5 - i, Blocks.END_STONE_BRICKS.defaultBlockState());
        pine(cx - 4, y0 + 1, cz - 3, 6);
        pine(cx - 3, y0 + 1, cz + 4, 5);
        stoneLantern(cx + 6, y0 + 1, cz - 3);
        stoneLantern(cx - 6, y0 + 1, cz + 1);
        // 縁台
        put(cx + 1, y0 + 1, cz + 5, Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH));
        put(cx + 2, y0 + 1, cz + 5, Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH));
        put(cx + 5, y0 + 1, cz + 3, ModEnd.UTSURO_CLUSTER.get().defaultBlockState());
    }

    /** 虚ろの砦：高い壁と四すみの櫓。奥の広間（中ボスの間）と宝箱 */
    private void fort(RandomSource r) {
        int cx = origin.getX(), y0 = origin.getY(), cz = origin.getZ();
        int R = 12, H = 6;
        for (int dx = -R; dx <= R; dx++)
            for (int dz = -R; dz <= R; dz++) {
                foundation(cx + dx, cz + dz, y0, BRICK);
                put(cx + dx, y0, cz + dz, BRICK);
                boolean wall = Math.abs(dx) == R || Math.abs(dz) == R;
                if (wall) {
                    fill(cx + dx, y0 + 1, cz + dz, cx + dx, y0 + H, cz + dz, r.nextInt(8) == 0 ? Blocks.END_STONE.defaultBlockState() : BRICK);
                    if (((dx + dz) & 1) == 0) put(cx + dx, y0 + H + 1, cz + dz, Blocks.END_STONE_BRICK_WALL.defaultBlockState());
                } else fill(cx + dx, y0 + 1, cz + dz, cx + dx, y0 + H + 2, cz + dz, AIR);
            }
        // 門（南）
        fill(cx - 1, y0 + 1, cz + R, cx + 1, y0 + 4, cz + R, AIR);
        torii(cx, y0 + 1, cz + R + 2, 2, 5);
        // 四すみの櫓
        for (int sx : new int[]{-1, 1})
            for (int sz : new int[]{-1, 1}) {
                int tx = cx + sx * (R - 1), tz = cz + sz * (R - 1);
                fill(tx - 1, y0 + 1, tz - 1, tx + 1, y0 + H + 3, tz + 1, BRICK);
                fill(tx - 2, y0 + H + 4, tz - 2, tx + 2, y0 + H + 4, tz + 2, slab(false));
                put(tx, y0 + H + 4, tz, PURPUR);
                put(tx, y0 + H + 5, tz, lantern(false));
            }
        // 奥の広間（中ボスの間）
        int ax0 = cx - 6, ax1 = cx + 6, az0 = cz - 9, az1 = cz + 1;
        fill(ax0, y0, az0, ax1, y0, az1, PURPUR);
        for (int x = ax0; x <= ax1; x += 3) for (int z = az0; z <= az1; z += 5) put(x, y0, z, glow());
        for (int[] c : new int[][]{{ax0, az0}, {ax1, az0}, {ax0, az1}, {ax1, az1}}) {
            fill(c[0], y0 + 1, c[1], c[0], y0 + 5, c[1], PILLAR);
            put(c[0], y0 + 6, c[1], lantern(false));
        }
        // 広間のまん中：中ボス「虚ろの大将」の封印
        fill(cx - 1, y0, cz - 5, cx + 1, y0, cz - 3, glow());
        seal(cx, y0, cz - 4, "utsuro_taisho", 8, 1);
        chest(r, ax0 + 1, y0 + 1, az0 + 1, Direction.SOUTH, "end_fort");
        chest(r, ax1 - 1, y0 + 1, az0 + 1, Direction.SOUTH, "end_fort");
        // 中庭の石灯籠
        stoneLantern(cx - 5, y0 + 1, cz + 6);
        stoneLantern(cx + 5, y0 + 1, cz + 6);
    }

    /** 天空の塔：紫と白の五重塔。各階に宝箱、まん中の心柱にはしご、てっぺんに相輪 */
    private void pagoda(RandomSource r) {
        int cx = origin.getX(), y0 = origin.getY(), cz = origin.getZ();
        // 基壇
        int base = 15;
        for (int dx = -base; dx <= base; dx++)
            for (int dz = -base; dz <= base; dz++) {
                foundation(cx + dx, cz + dz, y0, BRICK);
                put(cx + dx, y0, cz + dz, (Math.abs(dx) == base || Math.abs(dz) == base) ? Blocks.END_STONE_BRICK_SLAB.defaultBlockState() : BRICK);
                fill(cx + dx, y0 + 1, cz + dz, cx + dx, y0 + 3, cz + dz, AIR);
            }
        // 各階の広さ（まん中から壁まで）。ボスと戦えるように広め
        int[] half = {11, 10, 10, 9, 9};
        int top = y0 + 1 + PAGODA_FLOORS * PAGODA_FH;
        for (int f = 0; f < PAGODA_FLOORS; f++) {
            int w = half[f], yb = y0 + 1 + f * PAGODA_FH;
            RandomSource fr = RandomSource.create(seed + f * 131L);
            // 床と壁
            for (int dx = -w; dx <= w; dx++)
                for (int dz = -w; dz <= w; dz++) {
                    int x = cx + dx, z = cz + dz;
                    boolean edge = Math.abs(dx) == w || Math.abs(dz) == w;
                    boolean hole = f > 0 && dx == 1 && dz == 0;
                    put(x, yb, z, hole ? ladder() : (edge ? BRICK : PURPUR));
                    for (int y = yb + 1; y < yb + PAGODA_FH; y++) {
                        if (!edge) { put(x, y, z, AIR); continue; }
                        boolean corner = Math.abs(dx) == w && Math.abs(dz) == w;
                        int along = Math.abs(Math.abs(dx) == w ? dz : dx);   // 壁にそって、まん中から何マス目か
                        boolean window = !corner && y >= yb + 2 && y <= yb + 4 && (along <= 1 || along % 4 == 0 && along < w - 1);
                        put(x, y, z, corner ? PILLAR : window ? Blocks.PURPLE_STAINED_GLASS_PANE.defaultBlockState()
                                : y == yb + PAGODA_FH - 1 ? PURPUR : BRICK);
                    }
                }
            // 庇（ひさし）：外へ2マス、端が少し反る
            int ey = yb + PAGODA_FH - 1;
            for (int dx = -w - 2; dx <= w + 2; dx++)
                for (int dz = -w - 2; dz <= w + 2; dz++) {
                    int m = Math.max(Math.abs(dx), Math.abs(dz));
                    if (m <= w) continue;
                    boolean corner = Math.abs(dx) == Math.abs(dz);
                    if (m == w + 1) put(cx + dx, ey, cz + dz, PURPUR);
                    else put(cx + dx, corner ? ey + 1 : ey, cz + dz, slab(!corner));
                }
            // 心柱とはしご
            for (int y = yb + 1; y < yb + PAGODA_FH; y++) {
                put(cx, y, cz, PILLAR);
                put(cx + 1, y, cz, ladder());
            }
            // 明かりと宝箱
            for (int[] c : new int[][]{{-1, -1}, {1, 1}, {-1, 1}, {1, -1}})
                put(cx + c[0] * (w - 1), yb + PAGODA_FH - 2, cz + c[1] * (w - 1), lantern(true));
            for (int[] c : new int[][]{{-4, -4}, {4, 4}, {-4, 4}, {4, -4}, {0, -6}, {0, 6}, {-6, 0}, {6, 0}})
                put(cx + c[0], yb, cz + c[1], glow());
            chest(fr, cx - w + 1, yb + 1, cz - w + 1, Direction.SOUTH, f == PAGODA_FLOORS - 1 ? "end_tower_top" : "end_tower_floor");
            // 3階：中ボス「大灯籠」、5階（いちばん上）：ボス「常世の守り人」
            if (f == 2) seal(cx - 4, yb, cz + 4, "oo_tourou", 8, 1);
            if (f == PAGODA_FLOORS - 1) seal(cx - 4, yb, cz + 4, "tokoyo_mamoribito", 8, 1);
        }
        // 入口（南）
        fill(cx - 1, y0 + 2, cz + half[0], cx + 1, y0 + 4, cz + half[0], AIR);
        torii(cx, y0 + 1, cz + 14, 2, 5);
        stoneLantern(cx - 4, y0 + 1, cz + 14);
        stoneLantern(cx + 4, y0 + 1, cz + 14);
        // 屋根と相輪
        int w = half[PAGODA_FLOORS - 1];
        for (int k = 0; k <= w; k++) fill(cx - w + k, top + k, cz - w + k, cx + w - k, top + k, cz + w - k, k == w ? PURPUR : slab(false));
        put(cx + 1, top, cz, ladder());
        for (int y = top + w + 1; y <= top + w + 6; y++) put(cx, y, cz, y % 2 == 0 ? Blocks.END_ROD.defaultBlockState() : PILLAR);
        put(cx, top + w + 7, cz, glow());
    }

    /** 紫晶の森：虚晶の大きな柱がにょきにょき生えた丸い広場。まん中に中ボス「紫晶の女王」の封印 */
    private void grove(RandomSource r) {
        int cx = origin.getX(), y0 = origin.getY(), cz = origin.getZ();
        int R = 12;
        BlockState cl = ModEnd.UTSURO_CLUSTER.get().defaultBlockState();
        BlockState am = Blocks.AMETHYST_BLOCK.defaultBlockState();
        BlockState gl = Blocks.PURPLE_STAINED_GLASS.defaultBlockState();
        for (int dx = -R; dx <= R; dx++)
            for (int dz = -R; dz <= R; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d > R + 0.5) continue;
                int x = cx + dx, z = cz + dz;
                foundation(x, z, y0, Blocks.END_STONE.defaultBlockState());
                int k = r.nextInt(10);
                put(x, y0, z, d < 3 ? glow() : k < 2 ? am : k < 3 ? glow() : Blocks.END_STONE.defaultBlockState());
                fill(x, y0 + 1, z, x, y0 + 12, z, AIR);
                if (d > 3.5 && r.nextInt(7) == 0) put(x, y0 + 1, z, cl);
            }
        // 大きな虚晶の柱（ななめのものもある）
        for (int i = 0; i < 9; i++) {
            double a = i * (Math.PI * 2 / 9) + r.nextDouble() * 0.4;
            double dist = 6 + r.nextDouble() * 4.5;
            int bx = cx + (int) Math.round(Math.cos(a) * dist), bz = cz + (int) Math.round(Math.sin(a) * dist);
            int h = 4 + r.nextInt(6);
            int lx = r.nextInt(3) - 1, lz = r.nextInt(3) - 1;
            for (int y = 0; y < h; y++) {
                int ox = bx + (lx * y) / 3, oz = bz + (lz * y) / 3;
                put(ox, y0 + 1 + y, oz, y == h - 1 ? gl : am);
                if (y < h / 2) {
                    put(ox + 1, y0 + 1 + y, oz, am);
                    put(ox, y0 + 1 + y, oz + 1, y % 2 == 0 ? glow() : am);
                }
            }
            put(bx + (lx * h) / 3, y0 + 1 + h, bz + (lz * h) / 3, cl);
        }
        // まん中：封印と、まわりの小さな結晶
        seal(cx, y0, cz, "shishou_joou", 9, 1);
        for (int[] c : new int[][]{{-3, 0}, {3, 0}, {0, -3}, {0, 3}}) put(cx + c[0], y0 + 1, cz + c[1], cl);
        chest(r, cx + 5, y0 + 1, cz - 6, Direction.SOUTH, "end_grove");
        stoneLantern(cx - 2, y0 + 1, cz + R - 1);
        stoneLantern(cx + 2, y0 + 1, cz + R - 1);
    }

    private static BlockState ladder() {
        return Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.EAST);
    }
}
