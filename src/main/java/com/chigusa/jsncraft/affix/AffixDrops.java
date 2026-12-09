package com.chigusa.jsncraft.affix;

import com.chigusa.jsncraft.JsnCraft;
import com.chigusa.jsncraft.armor.ArmorStyle;
import com.chigusa.jsncraft.job.JobService;
import com.chigusa.jsncraft.job.JobType;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

/**
 * 未鑑定の装備が手に入るところ：
 * ・モンスター：2%（ボスは必ず1つ）。段階は 地上1〜2 / ネザー2〜3 / エンド3〜4、ボスは格で3〜6
 * ・構造物の宝箱：構造物ごとの確率で1つ（Lootr でも一人ずつ）
 * あわせて、レジェンド専用「背水」の効果もここ。
 */
@EventBusSubscriber(modid = JsnCraft.MODID)
public final class AffixDrops {
    public static final float MONSTER_CHANCE = 0.02F;

    /** 場所ごとの段階 {下, 上} */
    public static int[] tiers(ResourceKey<Level> dim) {
        if (dim == Level.NETHER) return new int[]{2, 3};
        if (dim == Level.END) return new int[]{3, 4};
        if (dim.location().getNamespace().equals("partydungeon")) return new int[]{2, 4};
        return new int[]{1, 2};
    }

    public static String placeOf(ResourceKey<Level> dim) {
        if (dim == Level.NETHER) return "nether";
        if (dim == Level.END) return "end";
        if (dim.location().getNamespace().equals("partydungeon")) return "dungeon";
        return "overworld";
    }

    public static ArmorStyle favor(ServerPlayer p) {
        ResourceLocation job = JobService.data(p).getJob(JobType.COMBAT);
        if (job == null) return null;
        for (ArmorStyle s : ArmorStyle.values()) if (s.jobs.contains(job.getPath())) return s;
        return null;
    }

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent e) {
        LivingEntity dead = e.getEntity();
        if (!(e.getSource().getEntity() instanceof ServerPlayer p) || !(dead instanceof Enemy)) return;
        RandomSource r = p.getRandom();
        int[] t;
        boolean boss = false;
        String place = placeOf(dead.level().dimension());
        String ns = BuiltInRegistries.ENTITY_TYPE.getKey(dead.getType()).getNamespace();
        if (dead instanceof EnderDragon) {
            t = new int[]{5, 6};
            boss = true;
        } else if (dead instanceof WitherBoss) {
            t = new int[]{4, 5};
            boss = true;
        } else if (ns.equals("jsnboss") && dead.getMaxHealth() >= 150) {
            float hp = dead.getMaxHealth();
            t = hp < 300 ? new int[]{3, 4} : hp < 1000 ? new int[]{4, 5} : new int[]{5, 6};
            boss = true;
        } else {
            if (r.nextFloat() >= MONSTER_CHANCE + Affixes.sum(p, "hunter")) return;
            t = tiers(dead.level().dimension());
        }
        ItemStack s = Affixes.unidentified(r, boss ? "boss" : place, t[0], t[1], 0);
        if (s.isEmpty()) return;
        e.getDrops().add(new ItemEntity(dead.level(), dead.getX(), dead.getY() + 0.5, dead.getZ(), s));
        if (!boss) p.displayClientMessage(Component.literal("◆ 未鑑定の装備を見つけた！").withStyle(ChatFormatting.DARK_PURPLE), true);
    }

    /** 背水：HPが3割以下のとき、与えるダメージが上がる */
    @SubscribeEvent
    public static void onHit(LivingIncomingDamageEvent e) {
        if (!(e.getSource().getEntity() instanceof ServerPlayer p)) return;
        if (p.getHealth() > p.getMaxHealth() * 0.3F) return;
        double ls = Affixes.lastStand(p);
        if (ls > 0) e.setAmount((float) (e.getAmount() * (1 + ls)));
    }

    // ---------------- 構造物の宝箱 ----------------

    public static final DeferredRegister<MapCodec<? extends IGlobalLootModifier>> LOOT =
            DeferredRegister.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, JsnCraft.MODID);
    public static final Supplier<MapCodec<ChestGear>> CHEST_GEAR = LOOT.register("unidentified_gear", () -> ChestGear.CODEC);

    public static void register(IEventBus bus) {
        LOOT.register(bus);
    }

    /** 宝箱に未鑑定の装備を1つ入れる（構造物ごとに確率を変える） */
    public static class ChestGear extends LootModifier {
        public static final MapCodec<ChestGear> CODEC = RecordCodecBuilder.mapCodec(inst -> codecStart(inst).apply(inst, ChestGear::new));

        public ChestGear(LootItemCondition[] conditions) {
            super(conditions);
        }

        @Override
        protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext ctx) {
            ResourceLocation table = ctx.getQueriedLootTableId();
            if (table == null || !table.getPath().startsWith("chests/")) return loot;
            float chance = chance(table.getPath());
            if (chance <= 0 || ctx.getRandom().nextFloat() >= chance) return loot;
            int[] t = tiers(ctx.getLevel().dimension());
            ArmorStyle fav = ctx.getParamOrNull(net.minecraft.world.level.storage.loot.parameters.LootContextParams.THIS_ENTITY) instanceof ServerPlayer p ? favor(p) : null;
            ItemStack s = Affixes.unidentified(ctx.getRandom(), placeOf(ctx.getLevel().dimension()), t[0], t[1], 0);
            if (!s.isEmpty()) loot.add(s);
            return loot;
        }

        private static float chance(String path) {
            if (path.contains("village")) return 0.04F;
            if (path.contains("ancient_city") || path.contains("end_city") || path.contains("bastion")) return 0.25F;
            if (path.contains("stronghold") || path.contains("woodland_mansion") || path.contains("trial_chambers")) return 0.15F;
            if (path.contains("spawn_bonus")) return 0F;
            return 0.10F;
        }

        @Override
        public MapCodec<? extends IGlobalLootModifier> codec() {
            return CHEST_GEAR.get();
        }
    }

    private AffixDrops() {}
}
