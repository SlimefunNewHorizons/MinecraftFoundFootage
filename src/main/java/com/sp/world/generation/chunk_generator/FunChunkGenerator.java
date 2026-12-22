package com.sp.world.generation.chunk_generator;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.sp.world.fun.FunLobbyLayout;
import com.sp.world.generation.PieceStates;
import com.sp.world.generation.chunk_generator.Level94Blueprint.Piece;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.biome.source.BiomeSource;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.gen.StructureAccessor;
import net.minecraft.world.gen.chunk.Blender;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import net.minecraft.world.gen.chunk.ChunkGeneratorSettings;
import net.minecraft.world.gen.noise.NoiseConfig;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/**
 * Level FUN: only the party lobby ({@link FunLobbyLayout}) and void. The maze, the slides and their views are
 * built while playing, a new one every round (see FunWorldBuilder).
 */
public class FunChunkGenerator extends BackroomsChunkGenerator {

    public static final Codec<FunChunkGenerator> CODEC = RecordCodecBuilder.create(
            instance -> instance.group(
                            BiomeSource.CODEC.fieldOf("biome_source").forGetter(generator -> generator.biomeSource),
                            ChunkGeneratorSettings.REGISTRY_CODEC.fieldOf("settings").forGetter(generator -> generator.settings)
                    )
                    .apply(instance, instance.stable(FunChunkGenerator::new))
    );

    private final RegistryEntry<ChunkGeneratorSettings> settings;

    public FunChunkGenerator(BiomeSource biomeSource, RegistryEntry<ChunkGeneratorSettings> settings) {
        super(biomeSource, 1);
        this.settings = settings;
    }

    @Override
    public CompletableFuture<Chunk> populateNoise(Executor executor, Blender blender, NoiseConfig noiseConfig, StructureAccessor structureAccessor, Chunk chunk) {
        int minX = chunk.getPos().getStartX();
        int minZ = chunk.getPos().getStartZ();
        if (FunLobbyLayout.contains(new BlockPos(minX, FunLobbyLayout.FLOOR_Y, minZ))
                || FunLobbyLayout.contains(new BlockPos(minX + 15, FunLobbyLayout.FLOOR_Y, minZ + 15))
                || FunLobbyLayout.contains(new BlockPos(minX, FunLobbyLayout.FLOOR_Y, minZ + 15))
                || FunLobbyLayout.contains(new BlockPos(minX + 15, FunLobbyLayout.FLOOR_Y, minZ))) {
            BlockPos.Mutable mutable = new BlockPos.Mutable();
            FunLobbyLayout.write(new Level94Blueprint.Sink() {
                @Override
                public boolean contains(int x, int z) {
                    return x >= minX && x < minX + 16 && z >= minZ && z < minZ + 16;
                }

                @Override
                public void set(int x, int y, int z, Piece piece) {
                    if (contains(x, z)) {
                        chunk.setBlockState(mutable.set(x, y, z), PieceStates.resolve(piece), false);
                    }
                }
            });
        }
        return CompletableFuture.completedFuture(chunk);
    }

    @Override
    public void generate(StructureWorldAccess world, Chunk chunk) {
    }

    @Override
    protected Codec<? extends ChunkGenerator> getCodec() {
        return CODEC;
    }
}
