package com.chigusa.jsncraft.casino;

import com.chigusa.jsncraft.cooking.ModCooking;
import com.chigusa.jsncraft.npc.ModEntities;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

import java.util.List;

/** カジノ：チップ、両替機、ゲーム台 */
public final class ModCasino {

    public static final List<DeferredItem<ChipItem>> CHIPS = List.of(
            chip(1, Rarity.COMMON), chip(10, Rarity.COMMON), chip(100, Rarity.UNCOMMON), chip(1000, Rarity.RARE),
            chip(10000, Rarity.EPIC), chip(100000, Rarity.EPIC));

    private static DeferredItem<ChipItem> chip(int value, Rarity rarity) {
        return ModEntities.ITEMS.register("casino_chip_" + value, () -> new ChipItem(new Item.Properties().rarity(rarity), value));
    }

    public static final DeferredBlock<CasinoBlock> EXCHANGER = block("chip_exchanger", CasinoGame.EXCHANGE);
    public static final DeferredBlock<CasinoBlock> SLOT_MACHINE = block("slot_machine", CasinoGame.SLOT);
    public static final DeferredBlock<TallCasinoBlock> PACHI_CROWN = tall("pachislot_crown", CasinoGame.PACHI_CROWN);
    public static final DeferredBlock<TallCasinoBlock> PACHI_TROPICAL = tall("pachislot_tropical", CasinoGame.PACHI_TROPICAL);
    public static final DeferredItem<BlockItem> PACHI_CROWN_ITEM = ModEntities.ITEMS.registerSimpleBlockItem(PACHI_CROWN);
    public static final DeferredItem<BlockItem> PACHI_TROPICAL_ITEM = ModEntities.ITEMS.registerSimpleBlockItem(PACHI_TROPICAL);
    public static final DeferredBlock<TallCasinoBlock> PACHI_TEMPLE = tall("pachislot_temple", CasinoGame.PACHI_TEMPLE);
    public static final DeferredItem<BlockItem> PACHI_TEMPLE_ITEM = ModEntities.ITEMS.registerSimpleBlockItem(PACHI_TEMPLE);
    public static final DeferredBlock<CasinoBlock> ROULETTE = block("roulette_table", CasinoGame.ROULETTE);
    public static final DeferredBlock<CasinoBlock> BLACKJACK = block("blackjack_table", CasinoGame.BLACKJACK);
    public static final DeferredItem<BlockItem> ROULETTE_ITEM = ModEntities.ITEMS.registerSimpleBlockItem(ROULETTE);
    public static final DeferredItem<BlockItem> BLACKJACK_ITEM = ModEntities.ITEMS.registerSimpleBlockItem(BLACKJACK);
    public static final DeferredBlock<CasinoBlock> POKER = block("video_poker", CasinoGame.POKER);
    public static final DeferredBlock<CasinoBlock> CHINCHIRO = block("chinchiro_table", CasinoGame.CHINCHIRO);
    public static final DeferredItem<BlockItem> POKER_ITEM = ModEntities.ITEMS.registerSimpleBlockItem(POKER);
    public static final DeferredItem<BlockItem> CHINCHIRO_ITEM = ModEntities.ITEMS.registerSimpleBlockItem(CHINCHIRO);
    public static final DeferredBlock<TallCasinoBlock> PACHINKO = tall("pachinko", CasinoGame.PACHINKO);
    public static final DeferredItem<BlockItem> PACHINKO_ITEM = ModEntities.ITEMS.registerSimpleBlockItem(PACHINKO);
    public static final DeferredItem<BlockItem> EXCHANGER_ITEM = ModEntities.ITEMS.registerSimpleBlockItem(EXCHANGER);
    public static final DeferredItem<BlockItem> SLOT_MACHINE_ITEM = ModEntities.ITEMS.registerSimpleBlockItem(SLOT_MACHINE);

    public static final DeferredBlock<CasinoBlock> LOTTERY = block("garapon", CasinoGame.LOTTERY);
    public static final DeferredItem<BlockItem> LOTTERY_ITEM = ModEntities.ITEMS.registerSimpleBlockItem(LOTTERY);
    public static final DeferredBlock<CasinoBlock> HIGHLOW = block("highlow_table", CasinoGame.HIGHLOW);
    public static final DeferredItem<BlockItem> HIGHLOW_ITEM = ModEntities.ITEMS.registerSimpleBlockItem(HIGHLOW);

    public static final DeferredBlock<com.chigusa.jsncraft.casino.game.CraneBlock> CRANE = ModCooking.BLOCKS.register("crane_game",
            () -> new com.chigusa.jsncraft.casino.game.CraneBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PINK)
                    .strength(2.5F).sound(SoundType.METAL).lightLevel(s -> 8).noOcclusion()));
    public static final java.util.function.Supplier<net.minecraft.world.level.block.entity.BlockEntityType<com.chigusa.jsncraft.casino.game.CraneBlockEntity>> CRANE_BE =
            ModCooking.BLOCK_ENTITIES.register("crane_game", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder
                    .of(com.chigusa.jsncraft.casino.game.CraneBlockEntity::new, CRANE.get()).build(null));
    public static final DeferredItem<BlockItem> CRANE_ITEM = ModEntities.ITEMS.registerSimpleBlockItem(CRANE);

    public static final DeferredBlock<com.chigusa.jsncraft.casino.holdem.HoldemTableBlock> HOLDEM = ModCooking.BLOCKS.register("holdem_table",
            () -> new com.chigusa.jsncraft.casino.holdem.HoldemTableBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN)
                    .strength(2F).sound(SoundType.WOOD).noOcclusion()));
    public static final DeferredItem<BlockItem> HOLDEM_ITEM = ModEntities.ITEMS.registerSimpleBlockItem(HOLDEM);
    public static final java.util.function.Supplier<net.minecraft.world.level.block.entity.BlockEntityType<com.chigusa.jsncraft.casino.holdem.HoldemTableBlockEntity>> HOLDEM_BE =
            ModCooking.BLOCK_ENTITIES.register("holdem_table", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder
                    .of(com.chigusa.jsncraft.casino.holdem.HoldemTableBlockEntity::new, HOLDEM.get()).build(null));

    public static final DeferredBlock<com.chigusa.jsncraft.casino.mahjong.MahjongTableBlock> MAHJONG = ModCooking.BLOCKS.register("mahjong_table",
            () -> new com.chigusa.jsncraft.casino.mahjong.MahjongTableBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN)
                    .strength(2F).sound(SoundType.WOOD).noOcclusion()));
    public static final DeferredItem<BlockItem> MAHJONG_ITEM = ModEntities.ITEMS.registerSimpleBlockItem(MAHJONG);
    public static final java.util.function.Supplier<net.minecraft.world.level.block.entity.BlockEntityType<com.chigusa.jsncraft.casino.mahjong.MahjongTableBlockEntity>> MAHJONG_BE =
            ModCooking.BLOCK_ENTITIES.register("mahjong_table", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder
                    .of(com.chigusa.jsncraft.casino.mahjong.MahjongTableBlockEntity::new, MAHJONG.get()).build(null));

    public static final DeferredBlock<com.chigusa.jsncraft.casino.prize.PrizeCounterBlock> PRIZE = ModCooking.BLOCKS.register("prize_counter",
            () -> new com.chigusa.jsncraft.casino.prize.PrizeCounterBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED)
                    .strength(2F).sound(SoundType.WOOD).noOcclusion()));
    public static final DeferredItem<BlockItem> PRIZE_ITEM = ModEntities.ITEMS.registerSimpleBlockItem(PRIZE);
    public static final java.util.function.Supplier<net.minecraft.world.level.block.entity.BlockEntityType<com.chigusa.jsncraft.casino.prize.PrizeCounterBlockEntity>> PRIZE_BE =
            ModCooking.BLOCK_ENTITIES.register("prize_counter", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder
                    .of(com.chigusa.jsncraft.casino.prize.PrizeCounterBlockEntity::new, PRIZE.get()).build(null));

    private static DeferredBlock<CasinoBlock> block(String id, CasinoGame game) {
        return ModCooking.BLOCKS.register(id, () -> new CasinoBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED)
                .strength(2.5F).sound(SoundType.METAL).lightLevel(s -> 6).noOcclusion(), game));
    }

    private static DeferredBlock<TallCasinoBlock> tall(String id, CasinoGame game) {
        return ModCooking.BLOCKS.register(id, () -> new TallCasinoBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED)
                .strength(2.5F).sound(SoundType.METAL).lightLevel(s -> 8).noOcclusion(), game));
    }

    public static void init() {}

    private ModCasino() {}
}
