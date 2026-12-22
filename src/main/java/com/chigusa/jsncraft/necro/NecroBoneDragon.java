package com.chigusa.jsncraft.necro;

import com.chigusa.jsncraft.beast.PetDragon;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.Level;

/**
 * 骨竜：ネクロマンサーの奥義で呼ぶ、骨の竜。動きは獣使いの影刃竜と同じ（空を飛び、主人は背中に乗れる）。
 * 見た目は同じ形の骨の色の絵（textures/entity/bone_dragon.png）。
 */
public class NecroBoneDragon extends PetDragon {
    public NecroBoneDragon(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    @Override
    protected boolean shouldDropLoot() {
        return false;
    }
}
