package com.chigusa.jsncraft.tower;

import com.chigusa.jsncraft.JsnCraft;
import com.chigusa.jsncraft.cooking.ModCooking;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

/** 試練の塔：構造物・部品・宝物庫 */
public final class ModTowers {
    public static final DeferredRegister<StructureType<?>> STRUCTURE_TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, JsnCraft.MODID);
    public static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, JsnCraft.MODID);

    public static final DeferredHolder<StructureType<?>, StructureType<TowerStructure>> TOWER = STRUCTURE_TYPES.register("trial_tower",
            () -> () -> TowerStructure.CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> TOWER_PIECE = PIECES.register("trial_tower",
            () -> TowerPiece::new);

    public static final DeferredBlock<TowerVaultBlock> VAULT = ModCooking.BLOCKS.register("tower_vault", () -> new TowerVaultBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(-1F, 3600000F).sound(SoundType.VAULT)
                    .noOcclusion().pushReaction(PushReaction.BLOCK).noLootTable().lightLevel(s -> 6)));
    public static final Supplier<BlockEntityType<TowerVaultBlockEntity>> VAULT_BE = ModCooking.BLOCK_ENTITIES.register("tower_vault",
            () -> BlockEntityType.Builder.of(TowerVaultBlockEntity::new, VAULT.get()).build(null));

    public static final DeferredBlock<TowerReturnBlock> RETURN = ModCooking.BLOCKS.register("tower_return", () -> new TowerReturnBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).strength(-1F, 3600000F).noCollission()
                    .noOcclusion().pushReaction(PushReaction.BLOCK).noLootTable().lightLevel(s -> 10)));

    public static void register(IEventBus bus) {
        STRUCTURE_TYPES.register(bus);
        PIECES.register(bus);
    }

    private ModTowers() {}
}
