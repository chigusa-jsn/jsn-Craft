package com.chigusa.jsncraft.client.gacha;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.animal.Fox;
import net.minecraft.world.entity.animal.Parrot;
import net.minecraft.world.entity.animal.Rabbit;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.animal.axolotl.Axolotl;
import net.minecraft.world.entity.animal.frog.Frog;
import net.minecraft.world.item.DyeColor;

/** フィギュアの色違いを、見本のモブに付ける */
final class Variants {
    static void apply(Entity e, String v) {
        try {
            var reg = e.level().registryAccess();
            if (e instanceof Cat cat) {
                reg.registryOrThrow(Registries.CAT_VARIANT).getHolder(ResourceKey.create(Registries.CAT_VARIANT, ResourceLocation.withDefaultNamespace(v)))
                        .ifPresent(cat::setVariant);
            } else if (e instanceof Frog frog) {
                reg.registryOrThrow(Registries.FROG_VARIANT).getHolder(ResourceKey.create(Registries.FROG_VARIANT, ResourceLocation.withDefaultNamespace(v)))
                        .ifPresent(frog::setVariant);
            } else if (e instanceof Fox fox) {
                for (Fox.Type t : Fox.Type.values()) if (t.getSerializedName().equals(v)) fox.setVariant(t);
            } else if (e instanceof Axolotl ax) {
                for (Axolotl.Variant t : Axolotl.Variant.values()) if (t.getName().equals(v)) ax.setVariant(t);
            } else if (e instanceof Parrot pa) {
                for (Parrot.Variant t : Parrot.Variant.values()) if (t.getSerializedName().equals(v)) pa.setVariant(t);
            } else if (e instanceof Rabbit ra) {
                for (Rabbit.Variant t : Rabbit.Variant.values()) if (t.getSerializedName().equals(v)) ra.setVariant(t);
            } else if (e instanceof net.minecraft.world.entity.animal.Wolf wolf) {
                reg.registryOrThrow(Registries.WOLF_VARIANT).getHolder(ResourceKey.create(Registries.WOLF_VARIANT, ResourceLocation.withDefaultNamespace(v)))
                        .ifPresent(wolf::setVariant);
            } else if (e instanceof net.minecraft.world.entity.animal.Panda panda) {
                net.minecraft.world.entity.animal.Panda.Gene g = net.minecraft.world.entity.animal.Panda.Gene.byName(v);
                panda.setMainGene(g);
                panda.setHiddenGene(g);
            } else if (e instanceof net.minecraft.world.entity.animal.MushroomCow cow) {
                for (net.minecraft.world.entity.animal.MushroomCow.MushroomType t : net.minecraft.world.entity.animal.MushroomCow.MushroomType.values())
                    if (t.getSerializedName().equals(v)) cow.setVariant(t);
            } else if (e instanceof Sheep sh) {
                DyeColor c = DyeColor.byName(v, null);
                if (c != null) sh.setColor(c);
            }
        } catch (Throwable ignored) {
        }
    }

    private Variants() {}
}
