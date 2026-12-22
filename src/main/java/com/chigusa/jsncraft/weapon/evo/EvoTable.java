package com.chigusa.jsncraft.weapon.evo;

import com.chigusa.jsncraft.cooking.ModCooking;
import com.chigusa.jsncraft.dex.MonsterDex;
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
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

import java.util.ArrayList;
import java.util.List;

/**
 * 進化台：武器を置いて、鉱石と素材で次の武器へ進化させる（刀・大盾・騎士剣・三叉槍の分岐ツリー）。
 * まだ自分が作ったことのない武器の名前は「？？？」（ほかの人が作っても自分には見えない）。
 */
@net.neoforged.fml.common.EventBusSubscriber(modid = com.chigusa.jsncraft.JsnCraft.MODID)
public final class EvoTable {

    public static final List<DeferredItem<EvoKatanaItem>> KATANAS = new ArrayList<>();
    public static final List<DeferredItem<EvoShieldItem>> SHIELDS = new ArrayList<>();
    public static final List<DeferredItem<EvoSwordItem>> SWORDS = new ArrayList<>();
    public static final List<DeferredItem<EvoTridentItem>> TRIDENTS = new ArrayList<>();
    public static final List<DeferredItem<EvoAxeItem>> AXES = new ArrayList<>();
    public static final List<DeferredItem<EvoSpearItem>> SPEARS = new ArrayList<>();
    public static final List<DeferredItem<EvoDaggerItem>> DAGGERS = new ArrayList<>();
    public static final List<DeferredItem<EvoGauntletItem>> GAUNTLETS = new ArrayList<>();
    public static final List<DeferredItem<EvoWhipItem>> WHIPS = new ArrayList<>();
    public static final List<DeferredItem<EvoCardsItem>> CARDS = new ArrayList<>();
    public static final List<DeferredItem<EvoBowItem>> BOWS = new ArrayList<>();
    public static final List<DeferredItem<EvoStaffItem>> STAFFS = new ArrayList<>();
    public static final List<DeferredItem<EvoGrimoireItem>> GRIMOIRES = new ArrayList<>();
    public static final List<DeferredItem<EvoHolyStaffItem>> HOLY_STAFFS = new ArrayList<>();
    /** ネクロマンサーの大鎌（はじまりの錆びた大鎌も、ここで作る） */
    public static final List<DeferredItem<EvoScytheItem>> SCYTHES = new ArrayList<>();
    /** 分岐ツリーの武器ぜんぶ */
    public static final List<DeferredItem<? extends Item>> ALL = new ArrayList<>();

    static {
        for (EvoTree.Node n : EvoTree.NODES.values()) {
            if (n.kind() == EvoTree.Kind.START) {   // はじまりは今ある武器（石刀・木の大盾・石の騎士剣・海神の三叉槍）
                if (n.w() == EvoTree.W.SCYTHE) SCYTHES.add(ModEntities.ITEMS.register(n.id(), () -> new EvoScytheItem(n)));   // 錆びた大鎌は新しく作る
                continue;
            }
            switch (n.w()) {
                case KATANA -> KATANAS.add(ModEntities.ITEMS.register(n.id(), () -> new EvoKatanaItem(n)));
                case SHIELD -> SHIELDS.add(ModEntities.ITEMS.register(n.id(), () -> new EvoShieldItem(n)));
                case SWORD -> SWORDS.add(ModEntities.ITEMS.register(n.id(), () -> new EvoSwordItem(n)));
                case TRIDENT -> TRIDENTS.add(ModEntities.ITEMS.register(n.id(), () -> new EvoTridentItem(n)));
                case AXE -> AXES.add(ModEntities.ITEMS.register(n.id(), () -> new EvoAxeItem(n)));
                case SPEAR -> SPEARS.add(ModEntities.ITEMS.register(n.id(), () -> new EvoSpearItem(n)));
                case DAGGER -> DAGGERS.add(ModEntities.ITEMS.register(n.id(), () -> new EvoDaggerItem(n)));
                case GAUNTLET -> GAUNTLETS.add(ModEntities.ITEMS.register(n.id(), () -> new EvoGauntletItem(n)));
                case WHIP -> WHIPS.add(ModEntities.ITEMS.register(n.id(), () -> new EvoWhipItem(n)));
                case CARDS -> CARDS.add(ModEntities.ITEMS.register(n.id(), () -> new EvoCardsItem(n)));
                case BOW -> BOWS.add(ModEntities.ITEMS.register(n.id(), () -> new EvoBowItem(n)));
                case STAFF -> STAFFS.add(ModEntities.ITEMS.register(n.id(), () -> new EvoStaffItem(n)));
                case GRIMOIRE -> GRIMOIRES.add(ModEntities.ITEMS.register(n.id(), () -> new EvoGrimoireItem(n)));
                case HOLY -> HOLY_STAFFS.add(ModEntities.ITEMS.register(n.id(), () -> new EvoHolyStaffItem(n)));
                case SCYTHE -> SCYTHES.add(ModEntities.ITEMS.register(n.id(), () -> new EvoScytheItem(n)));
            }
        }
        ALL.addAll(KATANAS);
        ALL.addAll(SHIELDS);
        ALL.addAll(SWORDS);
        ALL.addAll(TRIDENTS);
        ALL.addAll(AXES);
        ALL.addAll(SPEARS);
        ALL.addAll(DAGGERS);
        ALL.addAll(GAUNTLETS);
        ALL.addAll(WHIPS);
        ALL.addAll(CARDS);
        ALL.addAll(BOWS);
        ALL.addAll(STAFFS);
        ALL.addAll(GRIMOIRES);
        ALL.addAll(HOLY_STAFFS);
        ALL.addAll(SCYTHES);
    }

    /** 同じ武器・同じ段階の分岐ツリーの武器 */
    public static List<Item> sameTier(EvoTree.W w, int tier) {
        List<Item> out = new ArrayList<>();
        for (var d : ALL) if (d.get() instanceof EvoItem e && e.node().w() == w && e.node().tier() == tier) out.add(d.get());
        return out;
    }

    public static final DeferredBlock<TableBlock> TABLE = ModCooking.BLOCKS.register("evolution_table",
            () -> new TableBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(3.5F, 1200.0F).sound(SoundType.ANVIL)));
    public static final DeferredItem<BlockItem> TABLE_ITEM = ModEntities.ITEMS.registerSimpleBlockItem(TABLE);
    public static final DeferredHolder<MenuType<?>, MenuType<EvoTableMenu>> MENU = ModCooking.MENUS.register("evolution_table",
            () -> new MenuType<>(EvoTableMenu::new, FeatureFlags.DEFAULT_FLAGS));

    public static void init() {}

    public static class TableBlock extends Block {
        public static final MapCodec<TableBlock> CODEC = simpleCodec(TableBlock::new);

        public TableBlock(Properties p) {
            super(p);
        }

        @Override
        protected MapCodec<? extends Block> codec() {
            return CODEC;
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (level.isClientSide) return InteractionResult.SUCCESS;
            player.openMenu(new SimpleMenuProvider((id, inv, pl) -> new EvoTableMenu(id, inv, ContainerLevelAccess.create(level, pos)),
                    Component.literal("進化台")));
            return InteractionResult.CONSUME;
        }
    }

    // ---------------- 見つけた武器（自分だけ） ----------------

    public static boolean known(ServerPlayer p, String id) {
        return MonsterDex.data(p).knows("evo|" + id);
    }

    private static void learn(ServerPlayer p, String id) {
        if (MonsterDex.data(p).learn("evo|" + id)) sendKnown(p);
    }

    /** 作ったことのある武器を本人に送る（JEI・スマホの図鑑用） */
    public static void sendKnown(ServerPlayer p) {
        List<String> ids = new ArrayList<>();
        for (EvoTree.Node n : EvoTree.NODES.values()) if ((n.kind() != EvoTree.Kind.START || n.w().secret()) && known(p, n.id())) ids.add(n.id());
        net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(p, new com.chigusa.jsncraft.network.EvoKnownPayload(ids));
    }

    @net.neoforged.bus.api.SubscribeEvent
    public static void onLogin(net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) sendKnown(p);
    }

    // ---------------- 必要なものの数え方 ----------------

    /** 素材の欄（1〜8）に、その物が何個あるか */
    public static int count(List<ItemStack> mats, Item item) {
        int n = 0;
        for (ItemStack s : mats) if (!s.isEmpty() && s.is(item)) n += s.getCount();
        return n;
    }

    public static boolean enough(List<ItemStack> mats, EvoTree.Node n, boolean migrate) {
        if (migrate) return true;
        for (EvoTree.Need need : n.needs()) {
            Item it = need.resolve();
            if (it == net.minecraft.world.item.Items.AIR || count(mats, it) < need.count()) return false;
        }
        return true;
    }

    /** 進化する（サーバー）。成功したら true */
    static boolean evolve(ServerPlayer p, EvoTableMenu menu, int index) {
        ItemStack weapon = menu.weapon();
        EvoTree.Choices ch = EvoTree.choices(weapon, p);
        if (index < 0 || index >= ch.list().size()) return false;
        EvoTree.Node to = ch.list().get(index);
        List<ItemStack> mats = menu.materials();
        if (!enough(mats, to, ch.migrate())) {
            p.displayClientMessage(Component.literal("素材が足りない").withStyle(ChatFormatting.RED), true);
            return false;
        }
        Item target = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(com.chigusa.jsncraft.JsnCraft.id(to.id()));
        if (target == net.minecraft.world.item.Items.AIR) return false;
        if (!ch.migrate()) {
            for (EvoTree.Need need : to.needs()) {
                Item it = need.resolve();
                int left = need.count();
                for (int i = 1; i <= 8 && left > 0; i++) {
                    ItemStack s = menu.getSlot(i).getItem();
                    if (s.isEmpty() || !s.is(it)) continue;
                    int take = Math.min(left, s.getCount());
                    s.shrink(take);
                    left -= take;
                    menu.getSlot(i).setChanged();
                }
            }
        }
        ItemStack result = weapon.transmuteCopy(target, 1);   // 魔紋・強化・エンチャントはそのまま
        result.remove(DataComponents.DAMAGE);                  // 進化したら新品に
        com.chigusa.jsncraft.smithing.SmithData.fixName(result);   // 「+7 野太刀」の名前を新しい刀の名前に
        menu.getSlot(0).set(result);
        boolean first = !known(p, to.id());
        learn(p, to.id());
        ServerLevel level = p.serverLevel();
        menu.access().execute((lv, pos) -> {
            level.playSound(null, pos, SoundEvents.SMITHING_TABLE_USE, SoundSource.BLOCKS, 1.0F, 1.0F);
            level.playSound(null, pos, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.7F, 1.4F);
            level.sendParticles(ParticleTypes.ENCHANT, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 30, 0.4, 0.3, 0.4, 0.4);
            level.sendParticles(ParticleTypes.FLAME, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 10, 0.3, 0.1, 0.3, 0.02);
        });
        p.sendSystemMessage(Component.literal(ch.migrate() ? "⚒ 乗り換え：" : "⚒ 進化：").withStyle(ChatFormatting.GOLD)
                .append(Component.literal("「" + to.name() + "」").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD))
                .append(Component.literal(first ? "　（新しい" + to.w().label + "を見つけた！）" : "").withStyle(ChatFormatting.AQUA)));
        menu.broadcastChanges();
        return true;
    }

    private EvoTable() {}
}
