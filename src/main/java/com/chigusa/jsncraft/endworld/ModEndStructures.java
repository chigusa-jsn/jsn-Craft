package com.chigusa.jsncraft.endworld;

import com.chigusa.jsncraft.JsnCraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** エンドの外側の島の建物：構造物と部品 */
public final class ModEndStructures {
    public static final DeferredRegister<StructureType<?>> STRUCTURE_TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, JsnCraft.MODID);
    public static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, JsnCraft.MODID);

    public static final DeferredHolder<StructureType<?>, StructureType<EndStructure>> END_STRUCTURE = STRUCTURE_TYPES.register("end_building",
            () -> () -> EndStructure.CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> END_PIECE = PIECES.register("end_building",
            () -> EndPiece::new);

    public static void register(IEventBus bus) {
        STRUCTURE_TYPES.register(bus);
        PIECES.register(bus);
    }

    private ModEndStructures() {}
}
