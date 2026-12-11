package com.chigusa.jsncraft.moon;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.function.Supplier;

/** 月の植物・結晶のブロックたち */
public final class MoonPlants {
    /** 月の土（植物が根を張れる） */
    static boolean moonSoil(BlockState s) {
        return s.is(ModMoon.REGOLITH.get()) || s.is(ModMoon.DARK_REGOLITH.get()) || s.is(BlockTags.DIRT) || s.is(Blocks.FARMLAND);
    }

    // ---------------- 月光草の株：キラキラの雫が付いたら右クリックで取れる ----------------
    public static class WildGrass extends BushBlock {
        public static final MapCodec<WildGrass> CODEC = simpleCodec(WildGrass::new);
        public static final BooleanProperty DEW = BooleanProperty.create("dew");
        private static final VoxelShape SHAPE = Block.box(3, 0, 3, 13, 10, 13);

        public WildGrass(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(DEW, false));
        }

        @Override
        protected MapCodec<? extends BushBlock> codec() { return CODEC; }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(DEW); }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHAPE; }

        @Override
        protected boolean mayPlaceOn(BlockState s, BlockGetter l, BlockPos p) { return moonSoil(s); }

        @Override
        protected boolean isRandomlyTicking(BlockState s) { return !s.getValue(DEW); }

        @Override
        protected void randomTick(BlockState s, ServerLevel level, BlockPos pos, RandomSource r) {
            boolean moon = ModMoon.isMoon(level);
            int chance = moon ? (ModMoon.earthPhase(level) == 0 ? 3 : 6) : (level.isNight() ? 20 : 0);
            if (chance > 0 && r.nextInt(chance) == 0) level.setBlock(pos, s.setValue(DEW, true), 3);
        }

        @Override
        public void animateTick(BlockState s, Level level, BlockPos pos, RandomSource r) {
            if (s.getValue(DEW) && r.nextInt(3) == 0)
                level.addParticle(ParticleTypes.END_ROD, pos.getX() + 0.3 + r.nextDouble() * 0.4, pos.getY() + 0.4 + r.nextDouble() * 0.4, pos.getZ() + 0.3 + r.nextDouble() * 0.4, 0, 0.01, 0);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState s, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!s.getValue(DEW)) return InteractionResult.PASS;
            if (!level.isClientSide) {
                popResource(level, pos, new ItemStack(ModMoon.MOONLIGHT_DROP.get()));
                level.setBlock(pos, s.setValue(DEW, false), 3);
                level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1F, 1.4F);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }

    // ---------------- 育つ結晶のもと（月の氷 → 永夜の霜、月のクリスタルの芽生え → 月のクリスタル） ----------------
    public static class Budding extends Block {
        private final Supplier<? extends Block>[] stages;
        private final boolean moonAndDarkOnly;

        @SafeVarargs
        public Budding(Properties p, boolean moonAndDarkOnly, Supplier<? extends Block>... stages) {
            super(p);
            this.stages = stages;
            this.moonAndDarkOnly = moonAndDarkOnly;
        }

        @Override
        protected boolean isRandomlyTicking(BlockState s) { return true; }

        @Override
        protected void randomTick(BlockState s, ServerLevel level, BlockPos pos, RandomSource r) {
            if (r.nextInt(5) != 0) return;
            if (moonAndDarkOnly && !ModMoon.isMoon(level)) return;
            Direction dir = Direction.getRandom(r);
            BlockPos t = pos.relative(dir);
            if (moonAndDarkOnly && level.getMaxLocalRawBrightness(t) > 7) return;   // 太陽の当たらない暗い所だけ
            BlockState there = level.getBlockState(t);
            BlockState next = null;
            if (there.isAir()) next = stages[0].get().defaultBlockState();
            else for (int i = 0; i < stages.length - 1; i++)
                if (there.is(stages[i].get()) && there.getValue(BlockStateProperties.FACING) == dir) next = stages[i + 1].get().defaultBlockState();
            if (next == null) return;
            level.setBlockAndUpdate(t, next.setValue(BlockStateProperties.FACING, dir).setValue(BlockStateProperties.WATERLOGGED, false));
        }
    }

    public static AmethystClusterBlock bud(int stage, net.minecraft.world.level.block.state.BlockBehaviour.Properties p) {
        float[][] dims = {{3, 4}, {4, 3}, {5, 3}, {7, 3}};
        return new AmethystClusterBlock(dims[stage][0], dims[stage][1], p);
    }

    // ---------------- 月の作物：月なら昼も夜も育つ。地上では夜だけ（月骨粉・月魚粉なら昼でも） ----------------
    public static class Crop extends CropBlock {
        private final Supplier<? extends ItemLike> seed;

        public Crop(Properties p, Supplier<? extends ItemLike> seed) {
            super(p);
            this.seed = seed;
        }

        @Override
        protected ItemLike getBaseSeedId() { return seed.get(); }

        @Override
        protected boolean mayPlaceOn(BlockState s, BlockGetter l, BlockPos p) {
            return s.is(Blocks.FARMLAND) || s.is(ModMoon.REGOLITH.get()) || s.is(ModMoon.DARK_REGOLITH.get());
        }

        @Override
        protected void randomTick(BlockState s, ServerLevel level, BlockPos pos, RandomSource r) {
            if (!ModMoon.isMoon(level) && level.isDay()) return;
            super.randomTick(s, level, pos, r);
        }

        /** ふつうの骨粉は月の上でだけ効く */
        @Override
        public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState s) {
            return !isMaxAge(s) && level instanceof Level l && ModMoon.isMoon(l);
        }
    }

    // ---------------- 月の桂の苗木（月の砂にも植えられる） ----------------
    public static class Sapling extends SaplingBlock {
        public Sapling(TreeGrower g, Properties p) { super(g, p); }

        @Override
        protected boolean mayPlaceOn(BlockState s, BlockGetter l, BlockPos p) { return moonSoil(s); }
    }

    // ---------------- きのこ（暗い所でも明るい所でも、固い地面なら置ける。増えない） ----------------
    public static class Mushroom extends BushBlock {
        public static final MapCodec<Mushroom> CODEC = simpleCodec(Mushroom::new);
        private static final VoxelShape SHAPE = Block.box(5, 0, 5, 11, 7, 11);

        public Mushroom(Properties p) { super(p); }

        @Override
        protected MapCodec<? extends BushBlock> codec() { return CODEC; }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHAPE; }

        @Override
        protected boolean mayPlaceOn(BlockState s, BlockGetter l, BlockPos p) { return s.isSolidRender(l, p); }
    }

    // ---------------- 月光の筍：しばらくすると竹になる ----------------
    public static class Shoot extends BushBlock {
        public static final MapCodec<Shoot> CODEC = simpleCodec(Shoot::new);
        private static final VoxelShape SHAPE = Block.box(5, 0, 5, 11, 8, 11);

        public Shoot(Properties p) { super(p); }

        @Override
        protected MapCodec<? extends BushBlock> codec() { return CODEC; }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHAPE; }

        @Override
        protected boolean mayPlaceOn(BlockState s, BlockGetter l, BlockPos p) { return moonSoil(s); }

        @Override
        protected boolean isRandomlyTicking(BlockState s) { return true; }

        @Override
        protected void randomTick(BlockState s, ServerLevel level, BlockPos pos, RandomSource r) {
            if (r.nextInt(6) == 0) level.setBlockAndUpdate(pos, ModMoon.MOON_BAMBOO.get().defaultBlockState());
        }
    }

    // ---------------- 月光の竹：サトウキビのように上へ伸びる（6本まで）。まれに光る竹が伸びる ----------------
    public static class Bamboo extends Block {
        public static final IntegerProperty AGE = BlockStateProperties.AGE_15;
        private static final VoxelShape SHAPE = Block.box(5, 0, 5, 11, 16, 11);

        public Bamboo(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(AGE, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(AGE); }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHAPE; }

        @Override
        protected boolean canSurvive(BlockState s, LevelReader l, BlockPos p) {
            BlockState below = l.getBlockState(p.below());
            return below.getBlock() instanceof Bamboo || moonSoil(below);
        }

        @Override
        protected BlockState updateShape(BlockState s, Direction d, BlockState n, LevelAccessor l, BlockPos p, BlockPos np) {
            if (!s.canSurvive(l, p)) l.scheduleTick(p, this, 1);
            return super.updateShape(s, d, n, l, p, np);
        }

        @Override
        protected void tick(BlockState s, ServerLevel level, BlockPos pos, RandomSource r) {
            if (!s.canSurvive(level, pos)) level.destroyBlock(pos, true);
        }

        @Override
        protected boolean isRandomlyTicking(BlockState s) { return true; }

        @Override
        protected void randomTick(BlockState s, ServerLevel level, BlockPos pos, RandomSource r) {
            if (!level.isEmptyBlock(pos.above())) return;
            int h = 1;
            while (level.getBlockState(pos.below(h)).getBlock() instanceof Bamboo) h++;
            if (h >= 6) return;
            int age = s.getValue(AGE);
            if (age < 15) {
                level.setBlock(pos, s.setValue(AGE, age + 1), 4);
                return;
            }
            Block next = r.nextInt(30) == 0 ? ModMoon.SHINING_BAMBOO.get() : ModMoon.MOON_BAMBOO.get();
            level.setBlockAndUpdate(pos.above(), next.defaultBlockState());
            level.setBlock(pos, s.setValue(AGE, 0), 4);
        }
    }

    private MoonPlants() {}
}
