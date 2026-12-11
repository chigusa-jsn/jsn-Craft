package com.chigusa.jsncraft.moon.city;

import com.chigusa.jsncraft.moon.ModMoon;
import com.chigusa.jsncraft.moon.MoonPlants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * 月の都を組み立てる部品。四角い城壁（東西南北に門）、十字の大通り、まん中に餅つき広場（臼と鐘）、
 * 南の通りに帰還の魔法陣、北東に竹の庭、残りの三方に家（宝箱）。
 * 大きな都は、町の北にかぐや姫の祭壇がある広い庭。
 * 乱数は都ごとの seed で決めるので、どのチャンクから組み立てても同じ形になる。
 */
public class MoonCityPiece extends StructurePiece {
    static final int FOUND = 24, UP = 18, TOWN = 20;
    private final BlockPos o;
    private final boolean large;
    private final long seed;

    public MoonCityPiece(BlockPos origin, boolean large, long seed) {
        super(ModMoonCity.PIECE.get(), 0, box(origin, large));
        this.o = origin;
        this.large = large;
        this.seed = seed;
    }

    public MoonCityPiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(ModMoonCity.PIECE.get(), tag);
        this.o = new BlockPos(tag.getInt("ox"), tag.getInt("oy"), tag.getInt("oz"));
        this.large = tag.getBoolean("large");
        this.seed = tag.getLong("seed");
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        tag.putInt("ox", o.getX());
        tag.putInt("oy", o.getY());
        tag.putInt("oz", o.getZ());
        tag.putBoolean("large", large);
        tag.putLong("seed", seed);
    }

    private static int half(boolean large) { return large ? 30 : 20; }

    private static BoundingBox box(BlockPos o, boolean large) {
        int h = half(large);
        return new BoundingBox(o.getX() - h, o.getY() - FOUND, o.getZ() - h, o.getX() + h, o.getY() + UP, o.getZ() + h);
    }

    public BlockPos origin() { return o; }
    public boolean large() { return large; }
    /** 町（広場）のまん中 */
    public BlockPos town() { return large ? o.offset(0, 0, 9) : o; }
    /** 祭壇の場所（大きな都だけ） */
    public BlockPos altar() { return o.offset(0, 3, -22); }

    /** 都の中（城壁の内側と城壁そのもの、土台から屋根の上まで）か */
    public boolean isCityBlock(BlockPos p) {
        int h = half(large);
        return Math.abs(p.getX() - o.getX()) <= h && Math.abs(p.getZ() - o.getZ()) <= h
                && p.getY() >= o.getY() - FOUND && p.getY() <= o.getY() + UP;
    }

    // ------------------------------------------------------------ 組み立て
    private WorldGenLevel lv;
    private BoundingBox ck;

    private void put(int x, int y, int z, BlockState s) {
        BlockPos p = new BlockPos(x, y, z);
        if (ck.isInside(p)) lv.setBlock(p, s, 2);
    }

    private static BlockState b(net.neoforged.neoforge.registries.DeferredBlock<?> d) {
        return d.get().defaultBlockState();
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator gen, RandomSource ignored,
                            BoundingBox chunk, ChunkPos chunkPos, BlockPos pivot) {
        this.lv = level;
        this.ck = chunk;
        int h = half(large), cx = o.getX(), cz = o.getZ(), y0 = o.getY();
        BlockPos t = town();
        int tx = t.getX(), tz = t.getZ();

        // 土台・床・上を空ける
        for (int dx = -h; dx <= h; dx++) {
            for (int dz = -h; dz <= h; dz++) {
                int x = cx + dx, z = cz + dz;
                for (int y = y0 - 1; y >= y0 - FOUND; y--) {
                    BlockPos p = new BlockPos(x, y, z);
                    if (!chunk.isInside(p)) continue;
                    BlockState here = level.getBlockState(p);
                    if (!here.isAir() && here.getFluidState().isEmpty() && !here.canBeReplaced()) break;
                    level.setBlock(p, b(ModMoon.ROCK), 2);
                }
                put(x, y0, z, floorAt(dx, dz, x - tx, z - tz));
                for (int y = y0 + 1; y <= y0 + UP; y++) put(x, y, z, Blocks.AIR.defaultBlockState());
            }
        }
        walls(h, cx, cz, y0);
        plaza(tx, tz, y0);
        garden(tx, tz, y0);
        RandomSource r = RandomSource.create(seed);
        house(tx - 10, tz - 10, y0, true, r);
        house(tx - 10, tz + 10, y0, large, r);
        house(tx + 10, tz + 10, y0, true, r);
        if (large) courtyard(h, cx, cz, y0);
    }

    private BlockState floorAt(int dx, int dz, int ex, int ez) {
        double d = Math.sqrt(ex * ex + ez * ez);
        if (Math.abs(ex) <= TOWN && Math.abs(ez) <= TOWN) {
            if (d <= 6.5) return b(ModMoon.POLISHED_ROCK);
            if (d <= 7.5) return b(ModMoon.BASALT);
            if (ex >= 4 && ex <= TOWN - 3 && ez <= -4 && ez >= -(TOWN - 3)) return b(ModMoon.REGOLITH);   // 竹の庭
        }
        if (Math.abs(ex) <= 1 || Math.abs(ez) <= 1 || Math.abs(dx) <= 1) return b(ModMoon.POLISHED_ROCK);   // 大通り
        return b(ModMoon.ROCK_BRICKS);
    }

    private void walls(int h, int cx, int cz, int y0) {
        BlockState slab = b(ModMoon.ROCK_BRICK_SLAB);
        for (int dx = -h; dx <= h; dx++) {
            for (int dz = -h; dz <= h; dz++) {
                if (Math.abs(dx) != h && Math.abs(dz) != h) continue;
                int gz = large ? 9 : 0;                                            // 東西の門は町の横の大通りに合わせる
                boolean gate = (Math.abs(dz) == h && Math.abs(dx) <= 1) || (Math.abs(dx) == h && Math.abs(dz - gz) <= 1);
                int x = cx + dx, z = cz + dz;
                if (gate) {
                    put(x, y0 + 4, z, b(ModMoon.ROCK_BRICKS));                     // 門の上
                    put(x, y0 + 5, z, b(ModMoon.MOONLIGHT_STONE));
                    continue;
                }
                boolean corner = Math.abs(dx) == h && Math.abs(dz) == h;
                for (int y = y0 + 1; y <= y0 + (corner ? 6 : 4); y++) put(x, y, z, b(corner ? ModMoon.POLISHED_ROCK : ModMoon.ROCK_BRICKS));
                if (corner) put(x, y0 + 7, z, b(ModMoon.MOONLIGHT_STONE));
                else if (((dx + dz) & 1) == 0) put(x, y0 + 5, z, slab);
            }
        }
    }

    private void lamp(int x, int z, int y0) {
        put(x, y0 + 1, z, b(ModMoon.KATSURA_FENCE));
        put(x, y0 + 2, z, b(ModMoon.KATSURA_FENCE));
        put(x, y0 + 3, z, b(ModMoon.MOONLIGHT_STONE));
    }

    /** 餅つき広場：臼（大釜）と鐘、四すみに灯り。南の通りに帰還の魔法陣 */
    private void plaza(int tx, int tz, int y0) {
        put(tx, y0 + 1, tz, Blocks.CAULDRON.defaultBlockState());
        put(tx + 3, y0 + 1, tz, Blocks.BELL.defaultBlockState());
        for (int sx : new int[]{-5, 5}) for (int sz : new int[]{-5, 5}) lamp(tx + sx, tz + sz, y0);
        put(tx, y0 + 1, tz + 11, b(ModMoonCity.RETURN));
        lamp(tx - 2, tz + 13, y0);
        lamp(tx + 2, tz + 13, y0);
    }

    /** 北東の竹の庭 */
    private void garden(int tx, int tz, int y0) {
        RandomSource g = RandomSource.create(seed ^ 0xBA3B00L);
        BlockState bamboo = ModMoon.MOON_BAMBOO.get().defaultBlockState().setValue(MoonPlants.Bamboo.AGE, 15);
        BlockState shining = ModMoon.SHINING_BAMBOO.get().defaultBlockState().setValue(MoonPlants.Bamboo.AGE, 15);
        for (int ex = 4; ex <= TOWN - 3; ex++) {
            for (int ez = -(TOWN - 3); ez <= -4; ez++) {
                int x = tx + ex, z = tz + ez;
                boolean path = ex == 10 || ez == -10;
                if (path) { put(x, y0, z, b(ModMoon.POLISHED_ROCK)); continue; }
                int k = g.nextInt(100);
                if (k < 28) {
                    int hgt = 3 + g.nextInt(5);
                    BlockState s = g.nextInt(100) < 18 ? shining : bamboo;
                    for (int y = 1; y <= hgt; y++) put(x, y0 + y, z, s);
                } else if (k < 40) {
                    put(x, y0 + 1, z, b(ModMoon.WILD_GRASS));
                }
            }
        }
        put(tx + 10, y0 + 1, tz - 10, b(ModMoon.MOONLIGHT_STONE));
    }

    /** 7×7 の家。chest が true なら奥に宝箱 */
    private void house(int hx, int hz, int y0, boolean chest, RandomSource r) {
        int toStreet = Integer.signum(townX() - hx);                       // 町のまん中の縦の大通りの方に戸口
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                int x = hx + dx, z = hz + dz;
                boolean edge = Math.abs(dx) == 3 || Math.abs(dz) == 3;
                boolean corner = Math.abs(dx) == 3 && Math.abs(dz) == 3;
                put(x, y0, z, b(ModMoon.KATSURA_PLANKS));
                for (int y = y0 + 1; y <= y0 + 4; y++) {
                    BlockState s = !edge ? Blocks.AIR.defaultBlockState()
                            : corner ? b(ModMoon.KATSURA_LOG) : b(ModMoon.POLISHED_ROCK);
                    put(x, y, z, s);
                }
                put(x, y0 + 5, z, b(ModMoon.KATSURA_PLANKS));
            }
        }
        // ひさし
        BlockState slab = ModMoon.KATSURA_SLAB.get().defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
        for (int dx = -4; dx <= 4; dx++) for (int dz = -4; dz <= 4; dz++)
            if (Math.abs(dx) == 4 || Math.abs(dz) == 4) put(hx + dx, y0 + 5, hz + dz, slab);
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) put(hx + dx, y0 + 6, hz + dz, slab);
        put(hx, y0 + 5, hz, b(ModMoon.MOONLIGHT_STONE));                       // 天井の灯り
        // 戸口と窓
        int dxDoor = hx + toStreet * 3;
        put(dxDoor, y0 + 1, hz, Blocks.AIR.defaultBlockState());
        put(dxDoor, y0 + 2, hz, Blocks.AIR.defaultBlockState());
        put(hx, y0 + 2, hz - 3, Blocks.GLASS_PANE.defaultBlockState());
        put(hx, y0 + 2, hz + 3, Blocks.GLASS_PANE.defaultBlockState());
        if (chest) {
            BlockPos cp = new BlockPos(hx - toStreet * 2, y0 + 1, hz);
            Direction face = toStreet > 0 ? Direction.EAST : Direction.WEST;
            if (ck.isInside(cp))
                createChest(lv, ck, r, cp, large ? ModMoonCity.CHEST_LARGE : ModMoonCity.CHEST,
                        Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, face));
        }
    }

    private int townX() { return town().getX(); }

    /** 大きな都：北の庭とかぐや姫の祭壇 */
    private void courtyard(int h, int cx, int cz, int y0) {
        BlockState shining = ModMoon.SHINING_BAMBOO.get().defaultBlockState().setValue(MoonPlants.Bamboo.AGE, 15);
        int zMin = cz - h + 1, zMax = cz - 12;
        for (int x = cx - h + 1; x <= cx + h - 1; x++) {
            for (int z = zMin; z <= zMax; z++) {
                int dx = x - cx;
                boolean pattern = ((x + z) & 3) == 0;
                put(x, y0, z, pattern ? b(ModMoon.MOONLIGHT_STONE) : b(ModMoon.POLISHED_ROCK));
                // 庭のふちに光る竹（土の上に）
                boolean rim = (Math.abs(dx) == h - 2 || z == zMin + 1) && ((x + z) & 1) == 0;
                if (rim) {
                    put(x, y0, z, b(ModMoon.REGOLITH));
                    for (int y = 1; y <= 5; y++) put(x, y0 + y, z, shining);
                }
            }
        }
        // 祭壇：7×7 → 5×5 と2段、まん中に祭壇
        BlockPos a = altar();
        for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) {
            put(a.getX() + dx, y0 + 1, a.getZ() + dz, b(ModMoon.ROCK_BRICKS));
            if (Math.abs(dx) <= 2 && Math.abs(dz) <= 2) put(a.getX() + dx, y0 + 2, a.getZ() + dz, b(ModMoon.POLISHED_ROCK));
        }
        put(a.getX(), a.getY(), a.getZ(), b(ModMoonCity.ALTAR));
        for (int sx : new int[]{-3, 3}) for (int sz : new int[]{-3, 3}) {
            put(a.getX() + sx, y0 + 2, a.getZ() + sz, b(ModMoon.KATSURA_FENCE));
            put(a.getX() + sx, y0 + 3, a.getZ() + sz, b(ModMoon.MOONLIGHT_STONE));
        }
    }
}
