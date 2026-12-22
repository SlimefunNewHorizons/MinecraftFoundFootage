package com.sp.world.generation;

import com.sp.world.generation.chunk_generator.Level94Blueprint.Piece;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.registry.Registries;
import net.minecraft.state.property.Property;
import net.minecraft.util.Identifier;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Turns the block pieces of the pure layout classes (which can not touch the block registry, so they can be tested)
 * into block states.
 */
public final class PieceStates {
    private static final Map<Piece, BlockState> STATES = new ConcurrentHashMap<>();

    private PieceStates() {}

    /**
     * The block state for a piece. Unknown ids or properties are a programming error and fail loudly.
     */
    public static BlockState resolve(Piece piece) {
        return STATES.computeIfAbsent(piece, p -> {
            Identifier id = new Identifier(p.id());
            if (!Registries.BLOCK.containsId(id)) {
                throw new IllegalStateException("Layout uses an unknown block: " + id);
            }

            Block block = Registries.BLOCK.get(id);
            BlockState state = block.getDefaultState();
            if (p.properties().isEmpty()) {
                return state;
            }

            for (String pair : p.properties().split(",")) {
                String[] keyValue = pair.split("=");
                Property<?> property = block.getStateManager().getProperty(keyValue[0]);
                if (property == null) {
                    throw new IllegalStateException("Block " + id + " has no property " + keyValue[0]);
                }
                state = with(state, property, keyValue[1]);
            }
            return state;
        });
    }

    /**
     * The piece for a block state of the world (the way back of {@link #resolve}).
     */
    public static Piece toPiece(BlockState state) {
        StringBuilder properties = new StringBuilder();
        for (Property<?> property : state.getProperties()) {
            if (!properties.isEmpty()) properties.append(',');
            properties.append(property.getName()).append('=').append(name(state, property));
        }
        return Piece.of(Registries.BLOCK.getId(state.getBlock()).toString(), properties.toString());
    }

    private static <T extends Comparable<T>> String name(BlockState state, Property<T> property) {
        return property.name(state.get(property));
    }

    private static <T extends Comparable<T>> BlockState with(BlockState state, Property<T> property, String value) {
        return property.parse(value)
                .map(parsed -> state.with(property, parsed))
                .orElseThrow(() -> new IllegalStateException("Invalid value " + value + " for property " + property.getName()));
    }
}
