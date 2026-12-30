package org.taumc.celeritas.impl.world.cloned;

import it.unimi.dsi.fastutil.shorts.Short2ObjectMap;
import it.unimi.dsi.fastutil.shorts.Short2ObjectOpenHashMap;
import lombok.Getter;
import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.BiomeProvider;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.NibbleArray;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;
import net.minecraft.world.gen.structure.StructureBoundingBox;
import org.embeddedt.embeddium.impl.util.position.SectionPos;
import org.taumc.celeritas.impl.compat.fluidlogged.FluidStateStorage;
import org.taumc.celeritas.impl.compat.fluidlogged.FluidloggedCompat;

import java.lang.reflect.Method;
import java.util.Map;

public class ClonedChunkSection {
    private static final ExtendedBlockStorage EMPTY_SECTION = new ExtendedBlockStorage(0, false);

    private static final ClassValue<Boolean> PROVIDER_HAS_OWN_BIOMES = new ClassValue<Boolean>() {
        @Override
        protected Boolean computeValue(Class<?> provider) {
            for (Class<?> c = provider; c != null && c != WorldProvider.class; c = c.getSuperclass()) {
                for (Method method : c.getDeclaredMethods()) {
                    // Added by Forge, so it has the same name in a release environment.
                    if (method.getName().equals("getBiomeForCoords")) {
                        return true;
                    }
                }
            }
            return false;
        }
    };

    private final Short2ObjectMap<TileEntity> blockEntities;
    private final World world;
    /** Embeddium Legacy: the live chunk, for {@code SourceChunkAccess}. */
    private final Chunk chunk;

    private final ExtendedBlockStorage data;
    @Getter
    private final FluidStateStorage fluidData;

    private final Biome[] biomeData;

    private byte[][] lightData;

    /** Embeddium Legacy: for a section the chunk doesn't have, the height each column sees the sky from (z << 4 | x); null if it has it. */
    private final int[] skyHeights;

    private long lastUsedTimestamp = Long.MAX_VALUE;

    private final SectionPos sectionPos;

    // Embeddium Legacy: protected for MissingNeighborSection
    protected ClonedChunkSection(World world, int x, int y, int z) {
        this.world = world;
        this.blockEntities = new Short2ObjectOpenHashMap<>();
        this.sectionPos = new SectionPos(x, y, z);

        Chunk chunk = world.getChunk(x, z);

        if (chunk == null) {
            throw new RuntimeException(String.format("Couldn't retrieve chunk at %d, %d", x, z));
        }
        this.chunk = chunk;

        ExtendedBlockStorage section = getChunkSection(chunk, y);

        if (section == Chunk.NULL_BLOCK_STORAGE/*ChunkSection.isEmpty(section)*/) {
            section = EMPTY_SECTION;
        }

        this.data = section;
        this.skyHeights = section == EMPTY_SECTION ? chunk.getHeightMap().clone() : null;
        if (FluidloggedCompat.IS_LOADED) {
            this.fluidData = new FluidStateStorage(chunk, y << 4);
        } else {
            this.fluidData = null;
        }
        this.biomeData = new Biome[chunk.getBiomeArray().length];

        if (!chunk.getTileEntityMap().isEmpty()) {
            StructureBoundingBox box = new StructureBoundingBox(this.sectionPos.minX(), this.sectionPos.minY(), this.sectionPos.minZ(),
                    this.sectionPos.maxX(), this.sectionPos.maxY(), this.sectionPos.maxZ());

            for (Map.Entry<BlockPos, TileEntity> entry : chunk.getTileEntityMap().entrySet()) {
                BlockPos entityPos = entry.getKey();

                if (box.isVecInside(entityPos)) {
                    this.blockEntities.put(packLocal(entityPos.getX() & 15, entityPos.getY() & 15, entityPos.getZ() & 15), entry.getValue());
                }
            }
        }

        populateBiomeData(x, y, z, world);

    }

    private void populateBiomeData(int chunkX, int chunkY, int chunkZ, World world) {
        BlockPos.MutableBlockPos biomePos = new BlockPos.MutableBlockPos();

        chunkX *= 16;
        chunkZ *= 16;
        // Embeddium Legacy: sampled in this section rather than at a fixed y=100. Vanilla biomes are the same at every height,
        // but mods that stack dimensions in one column (OpenTerrainGenerator's dimension layers) give each its own biomes,
        // and the tints of a section must be those of the layer it is in.
        int sampleY = (chunkY << 4) + 8;
        // Embeddium Legacy: World.getBiome looks the chunk up twice for each of the 256 blocks. Asking the chunk gives the
        // same answer unless the dimension has its own idea of biomes.
        boolean askChunk = !PROVIDER_HAS_OWN_BIOMES.get(world.provider.getClass());
        BiomeProvider biomeProvider = world.provider.getBiomeProvider();
        // Fill biome data
        for(int z = 0; z < 16; z++) {
            for(int x = 0; x < 16; x++) {
                biomePos.setPos(chunkX + x, sampleY, chunkZ + z);
                this.biomeData[((z & 15) << 4) | (x & 15)] =
                        askChunk ? this.chunk.getBiome(biomePos, biomeProvider) : world.getBiome(biomePos);
            }
        }
    }

    public IBlockState getBlockState(int x, int y, int z) {
        return data.get(x, y, z);
    }

    public Biome getBiomeForNoiseGen(int x, int z) {
        return this.biomeData[x | z << 4];
    }

    public Biome[] getBiomeData() {
        return this.biomeData;
    }

    public TileEntity getBlockEntity(int x, int y, int z) {
        return this.blockEntities.get(packLocal(x, y, z));
    }

    public Chunk getChunk() {
        return this.chunk;
    }

    public SectionPos getPosition() {
        return this.sectionPos;
    }

    public int getLightLevel(int x, int y, int z, EnumSkyBlock type) {
        // Embeddium Legacy: as Chunk.getLightFor has it. An absent section isn't always in the open: a big cave can hold one.
        if (this.skyHeights != null) {
            return type == EnumSkyBlock.SKY && this.sectionPos.minY() + y >= this.skyHeights[z << 4 | x] ? type.defaultLightValue : 0;
        }
        NibbleArray lightArray = type == EnumSkyBlock.BLOCK ? this.data.getBlockLight() : this.data.getSkyLight();
        return lightArray != null ? lightArray.get(x, y, z) : type.defaultLightValue;
    }

    private static ExtendedBlockStorage getChunkSection(Chunk chunk, int y) {
        ExtendedBlockStorage section = null;

        var storageArray = chunk.getBlockStorageArray();

        if (y >= 0 && y < storageArray.length) {
            section = storageArray[y];
        }

        return section;
    }

    public long getLastUsedTimestamp() {
        return this.lastUsedTimestamp;
    }

    public void setLastUsedTimestamp(long timestamp) {
        this.lastUsedTimestamp = timestamp;
    }

    /**
     * @param x The local x-coordinate
     * @param y The local y-coordinate
     * @param z The local z-coordinate
     * @return An index which can be used to key entities or blocks within a chunk
     */
    private static short packLocal(int x, int y, int z) {
        return (short) (x << 8 | z << 4 | y);
    }
}
