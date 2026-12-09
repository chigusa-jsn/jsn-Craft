package com.chigusa.jsncraft.rare;

import com.chigusa.jsncraft.JsnCraft;
import com.chigusa.jsncraft.npc.ModEntities;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.EnumMap;
import java.util.Map;

/** レアなクリーパーの登録と出現（ふつうのモンスターと入れ替わりで、まれに出る） */
public final class ModRare {
    public static final Map<RareKind, DeferredHolder<EntityType<?>, EntityType<RareCreeper>>> TYPES = new EnumMap<>(RareKind.class);
    private static final int[][] EGG = {{0xF0C030, 0xFFF0A0}, {0xC8CCD8, 0x606878}, {0xB478EB, 0x46145F}, {0x5AB450, 0xF0EBDC}, {0x8C2828, 0xEBB932}, {0x825AA0, 0xEBE1B4}};

    static {
        for (RareKind k : RareKind.values()) {
            var t = ModEntities.ENTITY_TYPES.register(k.id, () -> EntityType.Builder.<RareCreeper>of((type, level) -> new RareCreeper(type, level, k), MobCategory.MONSTER)
                    .sized(0.8F, 1.6F).clientTrackingRange(10).build(k.id));
            TYPES.put(k, t);
            int[] c = EGG[k.ordinal()];
            ModEntities.ITEMS.register(k.id + "_spawn_egg", () -> new DeferredSpawnEggItem(t, c[0], c[1], new Item.Properties()));
        }
    }

    public static void init() {}

    @EventBusSubscriber(modid = JsnCraft.MODID, bus = EventBusSubscriber.Bus.MOD)
    public static final class Attrs {
        @SubscribeEvent
        public static void onAttributes(EntityAttributeCreationEvent e) {
            for (RareKind k : RareKind.values()) e.put(TYPES.get(k).get(), RareCreeper.attributes(k.xp).build());
        }
    }

    /** 自然に出るモンスターと、まれに入れ替わる：経験値のクリーパー 1/200、宝運び 1/100 */
    @EventBusSubscriber(modid = JsnCraft.MODID)
    public static final class Spawns {
        @SubscribeEvent
        public static void onSpawn(FinalizeSpawnEvent e) {
            if (e.getSpawnType() != MobSpawnType.NATURAL || !(e.getEntity() instanceof Monster)) return;
            var level = e.getLevel().getLevel();
            var dim = level.dimension();
            RareKind xp = dim == Level.NETHER ? RareKind.SILVER : dim == Level.END ? RareKind.CRYSTAL : RareKind.GOLDEN;
            RareKind carry = dim == Level.NETHER ? RareKind.GOLD_CARRIER : dim == Level.END ? RareKind.SHULKER_CARRIER : RareKind.TREASURE;
            if (!dim.location().getNamespace().equals("minecraft")) return;
            float r = level.random.nextFloat();
            RareKind pick = r < 0.005F ? xp : r < 0.015F ? carry : null;
            if (pick == null) return;
            RareCreeper c = TYPES.get(pick).get().create(level);
            if (c == null) return;
            c.moveTo(e.getX(), e.getY(), e.getZ(), level.random.nextFloat() * 360F, 0);
            level.addFreshEntity(c);
            e.setSpawnCancelled(true);
        }
    }

    private ModRare() {}
}
