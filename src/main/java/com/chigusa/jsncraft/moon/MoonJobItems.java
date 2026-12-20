package com.chigusa.jsncraft.moon;

import com.chigusa.jsncraft.JsnCraft;
import com.chigusa.jsncraft.job.JobLevels;
import com.chigusa.jsncraft.npc.ModEntities;
import com.mojang.serialization.MapCodec;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * 第6段階：生活職業ごとの月の道具。作れるのはその職業（と上位職）だけ、使うのは誰でも。
 * 作業台の出来上がりの枠に出ても、その職業でなければ毎tick消す（＋念のため、作った瞬間にも消す）。
 */
@EventBusSubscriber(modid = JsnCraft.MODID)
public final class MoonJobItems {
    /** アイテム → [基本職, 上位職, 職業の名前] */
    public static final Map<Item, String[]> JOB = new LinkedHashMap<>();
    private static final Map<Supplier<? extends Item>, String[]> PENDING = new LinkedHashMap<>();
    public static final java.util.List<DeferredItem<? extends Item>> ALL = new java.util.ArrayList<>();

    private static <T extends Item> DeferredItem<T> job(String name, String basic, String adv, String jobName, Supplier<T> sup) {
        DeferredItem<T> d = ModEntities.ITEMS.register(name, sup);
        PENDING.put(d, new String[]{basic, adv, jobName});
        ALL.add(d);
        return d;
    }

    private static Item.Properties p() { return new Item.Properties().rarity(Rarity.UNCOMMON); }

    // ------------------------------------------------------------ 置くもの
    public static final DeferredBlock<MortarStation> MORTAR = ModMoon.BLOCKS.register("moon_mortar_station", () -> new MortarStation(
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(1.5F).sound(SoundType.WOOD).noOcclusion()));
    public static final DeferredBlock<TsukimiSet> TSUKIMI = ModMoon.BLOCKS.register("tsukimi_set", () -> new TsukimiSet(
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(1.0F).sound(SoundType.WOOD).noOcclusion().lightLevel(s -> 8)));

    // ------------------------------------------------------------ 道具
    public static final DeferredItem<Whetstone> WHETSTONE = job("moon_whetstone", "smith", "master_smith", "鍛冶師", () -> new Whetstone(p()));
    public static final DeferredItem<OreLantern> ORE_LANTERN = job("moon_ore_lantern", "miner", "vein_king", "掘り師", () -> new OreLantern(p().stacksTo(16)));
    public static final DeferredItem<PruningShears> SHEARS = job("katsura_pruning_shears", "lumberjack", "forest_master", "伐り手", () -> new PruningShears(p().durability(238)));
    public static final DeferredItem<WateringCan> WATERING_CAN = job("full_moon_watering_can", "farmer", "harvest_keeper", "耕し手", () -> new WateringCan(p().durability(128)));
    public static final DeferredItem<IceAuger> ICE_AUGER = job("ice_auger", "angler", "net_master", "釣り師", () -> new IceAuger(p().durability(96)));
    public static final DeferredItem<BlockItem> MORTAR_ITEM = job("moon_mortar_station", "chef", "grand_chef", "調理師", () -> new BlockItem(MORTAR.get(), p()));
    public static final DeferredItem<Item> MOON_HAY = job("moon_hay", "rancher", "ranch_lord", "獣飼い", () -> new Tip(p(), "月うさぎに食べさせると、ペットになってついてくる"));
    public static final DeferredItem<Elixir> ELIXIR = job("moonlight_elixir", "alchemist", "alchemy_sage", "調合師", () -> new Elixir(p().stacksTo(16)));
    public static final DeferredItem<MoonRune> RUNE = job("moon_rune", "enchanter", "rune_master", "付与術師", () -> new MoonRune(p().stacksTo(16)));
    public static final DeferredItem<Hairpin> HAIRPIN = job("moonstone_hairpin", "jeweler", "gem_master", "細工師", () -> new Hairpin(p().stacksTo(1)));
    public static final DeferredItem<BlockItem> TSUKIMI_ITEM = job("tsukimi_set", "gadabout", "grand_gadabout", "遊び人", () -> new BlockItem(TSUKIMI.get(), p()) {
        @Override
        public void appendHoverText(ItemStack s, TooltipContext c, List<Component> t, TooltipFlag f) {
            t.add(Component.literal("遊び人の宴の道具（食べ物ではありません）").withStyle(ChatFormatting.GOLD));
            t.add(Component.literal("置くと、まわり8ブロックの人に幸運と再生がつく").withStyle(ChatFormatting.GRAY));
        }
    });
    /** 月の臼と杵でついた白玉（月のだんごの材料） */
    public static final DeferredItem<Item> SHIRATAMA_MOCHI = ModEntities.ITEMS.register("shiratama_mochi", () -> new Item(new Item.Properties()));

    public static void init() {}

    private static String[] jobOf(Item item) {
        if (JOB.isEmpty() && !PENDING.isEmpty()) for (var e : PENDING.entrySet()) JOB.put(e.getKey().get(), e.getValue());
        return JOB.get(item);
    }

    private static boolean canCraft(ServerPlayer p, String[] job) {
        return p.isCreative() || JobLevels.life(p, job[0], job[1]) >= 0;
    }

    // ============================================================ 作れるのはその職業だけ
    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        Slot result = null;
        if (p.containerMenu instanceof CraftingMenu cm) result = cm.getSlot(0);
        else if (p.containerMenu instanceof InventoryMenu im) result = im.getSlot(InventoryMenu.RESULT_SLOT);
        if (result == null || !result.hasItem()) return;
        String[] job = jobOf(result.getItem().getItem());
        if (job == null || canCraft(p, job)) return;
        result.set(ItemStack.EMPTY);
        p.containerMenu.broadcastChanges();
        p.displayClientMessage(Component.literal("これは「" + job[2] + "」にしか作れない").withStyle(ChatFormatting.RED), true);
    }

    @SubscribeEvent
    public static void onCrafted(PlayerEvent.ItemCraftedEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        String[] job = jobOf(e.getCrafting().getItem());
        if (job == null || canCraft(p, job)) return;
        e.getCrafting().setCount(0);
        p.displayClientMessage(Component.literal("これは「" + job[2] + "」にしか作れない").withStyle(ChatFormatting.RED), true);
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent e) {
        String[] job = jobOf(e.getItemStack().getItem());
        if (job != null) e.getToolTip().add(Component.literal("作れる職業：" + job[2]).withStyle(ChatFormatting.DARK_AQUA));
        CustomData cd = e.getItemStack().get(DataComponents.CUSTOM_DATA);
        if (cd == null || e.getEntity() == null) return;
        var tag = cd.copyTag();
        long left = tag.getLong(WHET) - e.getEntity().level().getGameTime();
        if (left > 0) e.getToolTip().add(Component.literal("月の砥石：攻撃力 +3（あと" + (left / 1200 + 1) + "分）").withStyle(ChatFormatting.AQUA));
        if (tag.getBoolean(RUNE_TAG)) e.getToolTip().add(Component.literal("月の魔紋：月の上で強くなる").withStyle(ChatFormatting.LIGHT_PURPLE));
    }

    /** 使い方の説明つきのアイテム */
    public static class Tip extends Item {
        private final String tip;
        public Tip(Properties p, String tip) { super(p); this.tip = tip; }
        @Override
        public void appendHoverText(ItemStack s, TooltipContext c, List<Component> t, TooltipFlag f) {
            t.add(Component.literal(tip).withStyle(ChatFormatting.GRAY));
        }
    }

    private static ItemStack other(Player p, InteractionHand hand) {
        return p.getItemInHand(hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
    }

    // ============================================================ 鍛冶師：月の砥石
    static final String WHET = "jsn_moon_whet", RUNE_TAG = "jsn_moon_rune";

    public static class Whetstone extends Tip {
        public Whetstone(Properties p) { super(p, "もう片方の手に武器を持って右クリック：10分間、攻撃力 +3"); }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack me = player.getItemInHand(hand), weapon = other(player, hand);
            if (weapon.isEmpty() || !weapon.isDamageableItem()) {
                if (!level.isClientSide) player.displayClientMessage(Component.literal("もう片方の手に武器を持ってね").withStyle(ChatFormatting.GRAY), true);
                return InteractionResultHolder.fail(me);
            }
            if (!level.isClientSide) {
                long until = level.getGameTime() + 12000;
                CustomData.update(DataComponents.CUSTOM_DATA, weapon, t -> t.putLong(WHET, until));
                me.consume(1, player);
                level.playSound(null, player.blockPosition(), SoundEvents.GRINDSTONE_USE, SoundSource.PLAYERS, 1.0F, 1.2F);
                player.displayClientMessage(Component.literal("刃が月の光を帯びた（10分）").withStyle(ChatFormatting.AQUA), true);
            }
            return InteractionResultHolder.success(me);
        }
    }

    @SubscribeEvent
    public static void onHurt(LivingIncomingDamageEvent e) {
        LivingEntity victim = e.getEntity();
        if (victim.level().isClientSide) return;
        boolean moon = ModMoon.isMoon(victim.level());
        if (e.getSource().getEntity() instanceof LivingEntity att && e.getSource().getDirectEntity() == att) {
            ItemStack w = att.getMainHandItem();
            CustomData cd = w.get(DataComponents.CUSTOM_DATA);
            if (cd != null) {
                var t = cd.copyTag();
                if (t.getLong(WHET) > att.level().getGameTime()) e.setAmount(e.getAmount() + 3.0F);
                if (moon && t.getBoolean(RUNE_TAG)) e.setAmount(e.getAmount() * 1.15F);
            }
        }
        if (moon) {                                                     // 魔紋つきの防具：1つにつき -4%
            int n = 0;
            for (ItemStack a : victim.getArmorSlots()) {
                CustomData cd = a.get(DataComponents.CUSTOM_DATA);
                if (cd != null && cd.copyTag().getBoolean(RUNE_TAG)) n++;
            }
            if (n > 0) e.setAmount(e.getAmount() * (1 - 0.04F * n));
        }
    }

    // ============================================================ 掘り師：月光の鉱脈灯
    public static class OreLantern extends Tip {
        public OreLantern(Properties p) { super(p, "使うと30秒間、まわり12ブロックの鉱石が光って見える（自分だけ）。月の上では、近くの晶洞の方角もわかる"); }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack me = player.getItemInHand(hand);
            if (!level.isClientSide) {
                player.getPersistentData().putLong("jsn_ore_lantern", level.getGameTime() + 600);
                if (ModMoon.isMoon(level) && level instanceof ServerLevel sl) {              // 近く（64ブロック）の晶洞の気配
                    String[] names = {"霜の晶洞", "水晶の晶洞"};
                    StringBuilder sb = new StringBuilder();
                    for (int k = 0; k < 2; k++) {
                        BlockPos g = Geodes.nearest(sl, player.blockPosition(), 64, k);
                        if (g == null) continue;
                        int dx = g.getX() - player.getBlockX(), dz = g.getZ() - player.getBlockZ(), dy = g.getY() - player.getBlockY();
                        String dir = Math.abs(dx) > Math.abs(dz) ? (dx > 0 ? "東" : "西") : (dz > 0 ? "南" : "北");
                        sb.append(sb.isEmpty() ? "" : "　").append(names[k]).append("：").append(dir).append("へ約")
                                .append((int) Math.sqrt(dx * dx + dz * dz)).append("・").append(dy < 0 ? "下へ" + (-dy) : "上へ" + dy);
                        // 方角に光の粒を並べる
                        net.minecraft.world.phys.Vec3 dirV = new net.minecraft.world.phys.Vec3(dx, dy, dz).normalize();
                        for (int i = 2; i < 14; i++) {
                            var q = player.getEyePosition().add(dirV.scale(i * 0.8));
                            sl.sendParticles((ServerPlayer) player, k == 0 ? ParticleTypes.SNOWFLAKE : ParticleTypes.END_ROD, true, q.x, q.y, q.z, 1, 0, 0, 0, 0);
                        }
                    }
                    player.displayClientMessage(Component.literal(sb.isEmpty() ? "近くに晶洞の気配はない" : sb.toString()).withStyle(ChatFormatting.AQUA), false);
                }
                me.consume(1, player);
                level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.0F, 1.4F);
            }
            return InteractionResultHolder.success(me);
        }
    }

    @SubscribeEvent
    public static void onLanternTick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || p.tickCount % 10 != 0) return;
        if (p.getPersistentData().getLong("jsn_ore_lantern") < p.level().getGameTime()) return;
        ServerLevel sl = p.serverLevel();
        BlockPos c = p.blockPosition();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int shown = 0;
        for (int dx = -12; dx <= 12 && shown < 60; dx++) for (int dy = -8; dy <= 8 && shown < 60; dy++) for (int dz = -12; dz <= 12 && shown < 60; dz++) {
            BlockState s = sl.getBlockState(m.set(c.getX() + dx, c.getY() + dy, c.getZ() + dz));
            if (!isOre(s)) continue;
            sl.sendParticles(p, ParticleTypes.END_ROD, true, m.getX() + 0.5, m.getY() + 0.5, m.getZ() + 0.5, 2, 0.25, 0.25, 0.25, 0);
            shown++;
        }
    }

    private static boolean isOre(BlockState s) {
        return s.is(ModMoon.GEPPAKU_ORE.get()) || s.is(ModMoon.FULL_MOON_VEIN.get()) || s.is(ModMoon.SILENCE_ORE.get())
                || s.is(ModMoon.METEORITE.get()) || s.is(net.neoforged.neoforge.common.Tags.Blocks.ORES);
    }

    // ============================================================ 伐り手：桂の剪定ばさみ
    public static class PruningShears extends ShearsItem {
        public PruningShears(Properties p) { super(p); }
        @Override
        public void appendHoverText(ItemStack s, TooltipContext c, List<Component> t, TooltipFlag f) {
            t.add(Component.literal("桂の葉を切ると、月りんご・桂の苗がよく落ちる").withStyle(ChatFormatting.GRAY));
        }
    }

    @SubscribeEvent
    public static void onDrops(BlockDropsEvent e) {
        if (!e.getState().is(ModMoon.KATSURA_LEAVES.get()) || !e.getTool().is(SHEARS.get())) return;
        RandomSource r = e.getLevel().random;
        BlockPos p = e.getPos();
        if (r.nextFloat() < 0.3F) e.getDrops().add(new net.minecraft.world.entity.item.ItemEntity(e.getLevel(), p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, new ItemStack(ModMoon.MOON_APPLE.get())));
        if (r.nextFloat() < 0.2F) e.getDrops().add(new net.minecraft.world.entity.item.ItemEntity(e.getLevel(), p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, new ItemStack(ModMoon.KATSURA_SAPLING.get())));
    }

    // ============================================================ 耕し手：満月の如雨露
    public static class WateringCan extends Tip {
        public WateringCan(Properties p) { super(p, "作物に使うと、まわり3×3の作物が育つ（月の作物も昼に育つ）"); }

        @Override
        public InteractionResult useOn(UseOnContext c) {
            Level level = c.getLevel();
            if (!(level instanceof ServerLevel sl)) return InteractionResult.SUCCESS;
            BlockPos o = c.getClickedPos();
            int grown = 0;
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) for (int dy = -1; dy <= 1; dy++) {
                BlockPos q = o.offset(dx, dy, dz);
                BlockState s = sl.getBlockState(q);
                if (s.getBlock() instanceof CropBlock crop && !crop.isMaxAge(s)) {
                    crop.growCrops(sl, q, s);
                    sl.sendParticles(ParticleTypes.SPLASH, q.getX() + 0.5, q.getY() + 0.6, q.getZ() + 0.5, 6, 0.3, 0.1, 0.3, 0);
                    grown++;
                }
            }
            if (grown == 0) return InteractionResult.PASS;
            sl.playSound(null, o, SoundEvents.BUCKET_EMPTY, SoundSource.PLAYERS, 0.6F, 1.6F);
            if (c.getPlayer() != null) c.getItemInHand().hurtAndBreak(1, c.getPlayer(), LivingEntity.getSlotForHand(c.getHand()));
            return InteractionResult.SUCCESS;
        }
    }

    // ============================================================ 釣り師：氷穴の錐
    public static class IceAuger extends Tip {
        public IceAuger(Properties p) { super(p, "月の氷に使うと「氷の穴」が開く（5分で凍る）。穴で月の魚が釣れる"); }

        @Override
        public InteractionResult useOn(UseOnContext c) {
            Level level = c.getLevel();
            BlockPos pos = c.getClickedPos();
            if (!IceHoles.isIce(level.getBlockState(pos))) return InteractionResult.PASS;
            if (!level.getBlockState(pos.above()).isAir()) return InteractionResult.PASS;
            if (level instanceof ServerLevel sl) {
                IceHoles.open(sl, pos);
                sl.playSound(null, pos, SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 0.8F, 1.4F);
                sl.sendParticles(ParticleTypes.SNOWFLAKE, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 12, 0.3, 0.1, 0.3, 0.02);
                if (c.getPlayer() != null) c.getItemInHand().hurtAndBreak(1, c.getPlayer(), LivingEntity.getSlotForHand(c.getHand()));
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }

    // ============================================================ 調理師：月の臼と杵（白玉粉 2 → 白玉 3）
    public static class MortarStation extends HorizontalDirectionalBlock {
        public static final MapCodec<MortarStation> CODEC = simpleCodec(MortarStation::new);
        private static final VoxelShape SHAPE = Block.box(2, 0, 2, 14, 14, 14);

        public MortarStation(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(FACING, net.minecraft.core.Direction.NORTH));
        }

        @Override protected MapCodec<? extends HorizontalDirectionalBlock> codec() { return CODEC; }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }
        @Override public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext ctx) {
            return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
        }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHAPE; }

        @Override
        protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                                  InteractionHand hand, BlockHitResult hit) {
            if (!stack.is(ModMoon.SHIRATAMA_FLOUR.get())) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            if (stack.getCount() < 2) {
                if (!level.isClientSide) player.displayClientMessage(Component.literal("白玉粉が2つ要る").withStyle(ChatFormatting.GRAY), true);
                return ItemInteractionResult.FAIL;
            }
            if (!level.isClientSide) {
                stack.consume(2, player);
                ItemStack out = new ItemStack(SHIRATAMA_MOCHI.get(), 3);
                if (!player.getInventory().add(out)) player.drop(out, false);
                level.playSound(null, pos, SoundEvents.WOOD_HIT, SoundSource.BLOCKS, 1.0F, 0.8F);
                ((ServerLevel) level).sendParticles(ParticleTypes.POOF, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 6, 0.2, 0.1, 0.2, 0.01);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
    }

    // ============================================================ 調合師：月光の秘薬
    public static class Elixir extends Tip {
        public Elixir(Properties p) { super(p, "飲むと3分間、地球でも月の低重力（大ジャンプ・落下ダメージ半分）"); }
        @Override public UseAnim getUseAnimation(ItemStack s) { return UseAnim.DRINK; }
        @Override public int getUseDuration(ItemStack s, LivingEntity e) { return 32; }
        @Override public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand h) {
            p.startUsingItem(h);
            return InteractionResultHolder.consume(p.getItemInHand(h));
        }
        @Override
        public ItemStack finishUsingItem(ItemStack s, Level level, LivingEntity e) {
            if (!level.isClientSide) {
                e.getPersistentData().putLong(MoonEvents.LOW_GRAVITY, level.getGameTime() + 3600);
                if (e instanceof Player p) p.displayClientMessage(Component.literal("体がふわっと軽くなった（3分）").withStyle(ChatFormatting.AQUA), true);
            }
            if (e instanceof Player p && !p.getAbilities().instabuild) {
                s.shrink(1);
                ItemStack bottle = new ItemStack(net.minecraft.world.item.Items.GLASS_BOTTLE);
                if (s.isEmpty()) return bottle;
                if (!p.getInventory().add(bottle)) p.drop(bottle, false);
            }
            return s;
        }
    }

    // ============================================================ 付与術師：月の魔紋
    public static class MoonRune extends Tip {
        public MoonRune(Properties p) { super(p, "もう片方の手に月銀・星銀の装備を持って右クリック：月の上で武器 +15%・防具1つにつき被ダメージ -4%"); }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack me = player.getItemInHand(hand), gear = other(player, hand);
            String id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(gear.getItem()).getPath();
            boolean moonGear = id.contains("moon_silver") || id.contains("star_silver")
                    || gear.getItem() instanceof com.chigusa.jsncraft.armor.JobArmorItem ja && ja.tier >= 6            // 職業防具：6月銀・7星銀
                    || gear.getItem() instanceof com.chigusa.jsncraft.weapon.evo.EvoItem ev && ev.node().tier() >= 6;  // 進化武器：6・7段目
            if (gear.isEmpty() || !moonGear) {
                if (!level.isClientSide) player.displayClientMessage(Component.literal("もう片方の手に月銀か星銀の装備を持ってね").withStyle(ChatFormatting.GRAY), true);
                return InteractionResultHolder.fail(me);
            }
            CustomData cd = gear.get(DataComponents.CUSTOM_DATA);
            if (cd != null && cd.copyTag().getBoolean(RUNE_TAG)) {
                if (!level.isClientSide) player.displayClientMessage(Component.literal("もう魔紋がついている").withStyle(ChatFormatting.GRAY), true);
                return InteractionResultHolder.fail(me);
            }
            if (!level.isClientSide) {
                CustomData.update(DataComponents.CUSTOM_DATA, gear, t -> t.putBoolean(RUNE_TAG, true));
                me.consume(1, player);
                level.playSound(null, player.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.0F, 1.2F);
                player.displayClientMessage(Component.literal("月の魔紋を刻んだ").withStyle(ChatFormatting.LIGHT_PURPLE), true);
            }
            return InteractionResultHolder.success(me);
        }
    }

    // ============================================================ 細工師：月長の髪飾り（チャームの枠）
    public static class Hairpin extends Tip implements ICurioItem {
        public Hairpin(Properties p) { super(p, "チャームの枠につける：夜と月の上で、移動速度 +10%・暗視"); }

        @Override
        public void curioTick(SlotContext ctx, ItemStack stack) {
            LivingEntity e = ctx.entity();
            if (e.level().isClientSide || e.tickCount % 20 != 0) return;
            boolean night = !e.level().isDay() || ModMoon.isMoon(e.level());
            if (!night) return;
            e.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 300, 0, true, false, true));
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 40, 0, true, false, true));
        }

        @Override
        public boolean canEquipFromUse(SlotContext ctx, ItemStack stack) { return true; }
    }

    // ============================================================ 遊び人：お月見セット（まわり8ブロックに幸運と回復）
    public static class TsukimiSet extends HorizontalDirectionalBlock {
        public static final MapCodec<TsukimiSet> CODEC = simpleCodec(TsukimiSet::new);
        private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 12, 15);

        public TsukimiSet(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(FACING, net.minecraft.core.Direction.NORTH));
        }

        @Override protected MapCodec<? extends HorizontalDirectionalBlock> codec() { return CODEC; }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }
        @Override public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext ctx) {
            return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
        }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHAPE; }

        @Override
        protected void onPlace(BlockState s, Level level, BlockPos pos, BlockState old, boolean moving) {
            if (!level.isClientSide) level.scheduleTick(pos, this, 20);
        }

        @Override
        protected void tick(BlockState s, ServerLevel level, BlockPos pos, RandomSource r) {
            for (Player p : level.getEntitiesOfClass(Player.class, new net.minecraft.world.phys.AABB(pos).inflate(8))) {
                p.addEffect(new MobEffectInstance(MobEffects.LUCK, 220, 0, true, true, true));
                p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 120, 0, true, true, true));
            }
            level.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 3, 0.3, 0.3, 0.3, 0.01);
            level.scheduleTick(pos, this, 100);
        }
    }
}
