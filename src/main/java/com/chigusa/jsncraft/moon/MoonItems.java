package com.chigusa.jsncraft.moon;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** 月の道具っぽい素材 */
public final class MoonItems {
    /** 月骨粉・月魚粉：月の作物を、地上の昼間でも育てられる（ふつうの骨粉としても使える） */
    public static class MoonMeal extends Item {
        public MoonMeal(Properties p) { super(p); }

        @Override
        public InteractionResult useOn(UseOnContext c) {
            Level level = c.getLevel();
            BlockPos pos = c.getClickedPos();
            BlockState s = level.getBlockState(pos);
            if (s.getBlock() instanceof MoonPlants.Crop crop) {
                if (crop.isMaxAge(s)) return InteractionResult.PASS;
                if (level instanceof ServerLevel sl) {
                    crop.growCrops(sl, pos, s);
                    sl.levelEvent(1505, pos, 15);
                    c.getItemInHand().shrink(1);
                }
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
            if (BoneMealItem.growCrop(c.getItemInHand(), level, pos)) {
                if (!level.isClientSide) level.levelEvent(1505, pos, 15);
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
            return InteractionResult.PASS;
        }
    }

    /** ヘリウム結晶：飛行船の燃料（石炭4個ぶん） */
    public static class Helium extends Item {
        public Helium(Properties p) { super(p); }

        @Override
        public int getBurnTime(ItemStack stack, @Nullable RecipeType<?> type) { return 6400; }
    }

    private MoonItems() {}
}
