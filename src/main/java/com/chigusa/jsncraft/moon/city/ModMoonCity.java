package com.chigusa.jsncraft.moon.city;

import com.chigusa.jsncraft.JsnCraft;
import com.chigusa.jsncraft.moon.ModMoon;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** 月の都：構造物・部品・帰還の魔法陣・祭壇 */
public final class ModMoonCity {
    public static final DeferredRegister<StructureType<?>> STRUCTURE_TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, JsnCraft.MODID);
    public static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, JsnCraft.MODID);

    public static final DeferredHolder<StructureType<?>, StructureType<MoonCityStructure>> CITY = STRUCTURE_TYPES.register("moon_city",
            () -> () -> MoonCityStructure.CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> PIECE = PIECES.register("moon_city",
            () -> MoonCityPiece::new);

    public static final TagKey<Structure> CITIES = TagKey.create(Registries.STRUCTURE, JsnCraft.id("moon_cities"));
    public static final ResourceKey<LootTable> CHEST = ResourceKey.create(Registries.LOOT_TABLE, JsnCraft.id("chests/moon_city"));
    public static final ResourceKey<LootTable> CHEST_LARGE = ResourceKey.create(Registries.LOOT_TABLE, JsnCraft.id("chests/moon_city_large"));

    public static final DeferredBlock<MoonReturnBlock> RETURN = ModMoon.BLOCKS.register("moon_return", () -> new MoonReturnBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_YELLOW).strength(-1F, 3600000F).noCollission()
                    .noOcclusion().pushReaction(PushReaction.BLOCK).noLootTable().lightLevel(s -> 12)));
    public static final DeferredBlock<MoonAltarBlock> ALTAR = ModMoon.BLOCKS.register("moon_altar", () -> new MoonAltarBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).strength(-1F, 3600000F).sound(SoundType.AMETHYST)
                    .noOcclusion().pushReaction(PushReaction.BLOCK).noLootTable().lightLevel(s -> 10)));

    /** 都の羅針盤 */
    public static final net.neoforged.neoforge.registries.DeferredItem<MoonCityCompassItem> COMPASS =
            com.chigusa.jsncraft.npc.ModEntities.ITEMS.register("moon_city_compass",
                    () -> new MoonCityCompassItem(new net.minecraft.world.item.Item.Properties().stacksTo(1)));

    public static void register(IEventBus bus) {
        STRUCTURE_TYPES.register(bus);
        PIECES.register(bus);
    }

    private ModMoonCity() {}
}
