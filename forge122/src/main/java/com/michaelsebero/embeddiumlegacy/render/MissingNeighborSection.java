package com.michaelsebero.embeddiumlegacy.render;

import net.minecraft.block.state.IBlockState;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import org.taumc.celeritas.impl.world.cloned.ClonedChunkSection;

/**
 * Stands in for a section of a chunk that does not exist when meshing the section beside it: every block, light value
 * and biome repeats the nearest one on the edge of the existing chunk. Against air, that edge would be drawn as a solid
 * wall of stone and water; this way its faces are culled and lit as if the terrain went on unchanged.
 */
public class MissingNeighborSection extends ClonedChunkSection {
    private final ClonedChunkSection edge;
    private final int offsetX, offsetZ;
    private final Biome[] biomes = new Biome[256];

    /** @param offsetX -1, 0 or 1: where this chunk lies, seen from the one {@code edge} belongs to; same for offsetZ */
    public MissingNeighborSection(World world, int x, int y, int z, int offsetX, int offsetZ, ClonedChunkSection edge) {
        super(world, x, y, z);
        this.edge = edge;
        this.offsetX = offsetX;
        this.offsetZ = offsetZ;
        for (int bz = 0; bz < 16; bz++) {
            for (int bx = 0; bx < 16; bx++) {
                this.biomes[bx | bz << 4] = edge.getBiomeForNoiseGen(clamp(bx, offsetX), clamp(bz, offsetZ));
            }
        }
    }

    private static int clamp(int coordinate, int offset) {
        return offset < 0 ? 0 : offset > 0 ? 15 : coordinate;
    }

    @Override
    public IBlockState getBlockState(int x, int y, int z) {
        return this.edge.getBlockState(clamp(x, this.offsetX), y, clamp(z, this.offsetZ));
    }

    @Override
    public int getLightLevel(int x, int y, int z, EnumSkyBlock type) {
        return this.edge.getLightLevel(clamp(x, this.offsetX), y, clamp(z, this.offsetZ), type);
    }

    @Override
    public Biome getBiomeForNoiseGen(int x, int z) {
        return this.biomes[x | z << 4];
    }

    @Override
    public Biome[] getBiomeData() {
        return this.biomes;
    }
}
