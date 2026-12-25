package org.taumc.celeritas.impl.render.terrain;

import com.michaelsebero.embeddiumlegacy.api.shader.ShaderModApi;
import com.michaelsebero.embeddiumlegacy.api.world.ClientChunkApi;
import lombok.Getter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.chunk.Chunk;
import org.embeddedt.embeddium.impl.gl.device.CommandList;
import org.embeddedt.embeddium.impl.gl.device.RenderDevice;
import org.embeddedt.embeddium.impl.render.chunk.occlusion.VisibilityEncoding;
import org.embeddedt.embeddium.impl.render.chunk.*;
import org.embeddedt.embeddium.impl.render.chunk.compile.ChunkBuildOutput;
import org.embeddedt.embeddium.impl.render.chunk.compile.tasks.ChunkBuilderTask;
import org.embeddedt.embeddium.impl.render.chunk.fog.FogService;
import org.embeddedt.embeddium.impl.render.chunk.data.BuiltRenderSectionData;
import org.embeddedt.embeddium.impl.render.chunk.data.MinecraftBuiltRenderSectionData;
import org.embeddedt.embeddium.impl.render.chunk.lists.SectionTicker;
import org.embeddedt.embeddium.impl.render.chunk.occlusion.AsyncOcclusionMode;
import org.embeddedt.embeddium.impl.render.chunk.shader.ChunkShaderInterface;
import org.embeddedt.embeddium.impl.render.chunk.shader.ChunkShaderTextureSlot;
import org.embeddedt.embeddium.impl.render.chunk.sprite.GenericSectionSpriteTicker;
import org.embeddedt.embeddium.impl.render.chunk.vertex.format.ChunkVertexType;
import org.embeddedt.embeddium.impl.render.viewport.Viewport;
import org.embeddedt.embeddium.impl.util.position.SectionPos;
import org.jetbrains.annotations.Nullable;
import org.taumc.celeritas.impl.render.terrain.fog.GLStateManagerFogService;
import org.taumc.celeritas.CeleritasVintage;
import org.taumc.celeritas.impl.render.terrain.compile.VintageChunkBuildContext;
import org.taumc.celeritas.impl.render.terrain.compile.task.ChunkBuilderMeshingTask;
import org.taumc.celeritas.impl.render.terrain.sprite.SpriteUtil;
import org.taumc.celeritas.impl.world.WorldSlice;
import org.taumc.celeritas.impl.world.cloned.ChunkRenderContext;
import org.taumc.celeritas.impl.world.cloned.ClonedChunkSectionCache;

import java.util.List;

public class VintageRenderSectionManager extends RenderSectionManager {
    private final WorldClient world;
    @Getter
    private final ClonedChunkSectionCache sectionCache;

    private static final BuiltRenderSectionData ENCLOSED_DATA = new BuiltRenderSectionData();

    static {
        ENCLOSED_DATA.visibilityData = VisibilityEncoding.NULL;
    }

    public VintageRenderSectionManager(RenderPassConfiguration<?> configuration, WorldClient world, int renderDistance, CommandList commandList, int minSection, int maxSection) {
        // A shader mod gets its own render lists for the shadow pass: a shadow map needs sections the player cannot
        // see (off screen, behind hills), so reusing the player's culled lists makes shadows pop in and out.
        super(configuration, () -> new VintageChunkBuildContext(world, configuration), ChunkRenderer::new, renderDistance, commandList, minSection, maxSection, CeleritasVintage.options().performance.chunkBuilderThreads, ShaderModApi.isShaderModPresent());
        this.world = world;
        this.sectionCache = new ClonedChunkSectionCache(world);
    }

    public static VintageRenderSectionManager create(ChunkVertexType vertexType, WorldClient world, int renderDistance, CommandList commandList) {
        // Embeddium Legacy: follow the world's height instead of assuming 16 sections, so mods that raise the build
        // limit (Extended Build Height) get every section rendered. Vanilla worlds still report 256, i.e. 16 sections.
        return new VintageRenderSectionManager(VintageRenderPassConfigurationBuilder.build(vertexType), world, renderDistance, commandList, 0, world.getHeight() >> 4);
    }

    @Override
    public boolean isInShadowPass() {
        return ShaderModApi.isRenderingShadowPass();
    }

    @Override
    protected AsyncOcclusionMode getAsyncOcclusionMode() {
        return CeleritasVintage.options().performance.asyncOcclusionMode;
    }

    @Override
    protected boolean shouldRespectUpdateTaskQueueSizeLimit() {
        return true;
    }

    @Override
    protected boolean useRasterOcclusionCulling() {
        return false;
    }

    @Override
    public FogService getFogService() {
        return GLStateManagerFogService.INSTANCE;
    }

    @Override
    protected boolean useFogOcclusion() {
        return CeleritasVintage.options().performance.useFogOcclusion;
    }

    @Override
    protected boolean shouldUseOcclusionCulling(Viewport positionedViewport, boolean spectator) {
        final boolean useOcclusionCulling;
        var camBlockPos = positionedViewport.getBlockCoord();
        BlockPos origin = new BlockPos(camBlockPos.x(), camBlockPos.y(), camBlockPos.z());

        if (spectator && this.world.getBlockState(origin).isOpaqueCube())
        {
            useOcclusionCulling = false;
        } else {
            useOcclusionCulling = Minecraft.getMinecraft().renderChunksMany;
        }

        return useOcclusionCulling;
    }

    @Override
    protected boolean isSectionVisuallyEmpty(int x, int y, int z) {
        Chunk chunk = this.world.getChunk(x, z);
        if (chunk.isEmpty()) {
            return true;
        }
        var array = chunk.getBlockStorageArray();
        if (y < 0 || y >= array.length) {
            return true;
        }
        return array[y] == Chunk.NULL_BLOCK_STORAGE || array[y].isEmpty();
    }

    @Override
    protected @Nullable ChunkBuilderTask<ChunkBuildOutput> createRebuildTask(RenderSection render, int buildId) {
        // Embeddium Legacy: see getDataWithoutTask and isWaitingForNeighbor.
        if (ClientChunkApi.isSectionEnclosed(this.world, render.getChunkX(), render.getChunkY(), render.getChunkZ())
                || this.isWaitingForNeighbor(render.getChunkX(), render.getChunkZ())) {
            return null;
        }

        ChunkRenderContext context = WorldSlice.prepare(this.world, new SectionPos(render.getChunkX(), render.getChunkY(), render.getChunkZ()), this.sectionCache);

        if (context == null) {
            return null;
        }

        return new ChunkBuilderMeshingTask(render, context, buildId, this.cameraPosition);
    }

    /** Embeddium Legacy: solid rock inside solid rock has nothing to draw, but it does block the view. */
    @Override
    protected BuiltRenderSectionData getDataWithoutTask(RenderSection section) {
        return ClientChunkApi.isSectionEnclosed(this.world, section.getChunkX(), section.getChunkY(), section.getChunkZ())
                ? ENCLOSED_DATA : super.getDataWithoutTask(section);
    }

    /**
     * Embeddium Legacy: a section next to a position with no chunk at all would be meshed against air, drawing every
     * block on that edge as a wall (water and stone at the horizon). Mods that show terrain past the server's view
     * distance report positions that have no data yet; the sections beside one are left empty until it settles, see
     * {@link #onChunkSettled}. Next to a position known to stay empty they are built, with the edge closed
     * (MissingNeighborSection).
     */
    private boolean isWaitingForNeighbor(int chunkX, int chunkZ) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if ((dx != 0 || dz != 0) && this.world.getChunk(chunkX + dx, chunkZ + dz).isEmpty()
                        && !ClientChunkApi.isChunkMissing(this.world, chunkX + dx, chunkZ + dz)) {
                    return true;
                }
            }
        }
        return false;
    }

    private void invalidateColumn(int chunkX, int chunkZ) {
        // One past either end: slices of the top and bottom sections read those too.
        for (int y = -1; y <= this.world.getHeight() >> 4; y++) {
            this.sectionCache.invalidate(chunkX, y, chunkZ);
        }
    }

    /** Embeddium Legacy: see {@code ClientChunkApi.rebuildChunk}. */
    public void rebuildChunk(int chunkX, int chunkZ) {
        for (int x = chunkX - 1; x <= chunkX + 1; x++) {
            for (int z = chunkZ - 1; z <= chunkZ + 1; z++) {
                this.invalidateColumn(x, z);
            }
        }
        this.buildColumn(chunkX, chunkZ);
    }

    private void buildColumn(int chunkX, int chunkZ) {
        for (int y = 0; y < this.world.getHeight() >> 4; y++) {
            if (this.isSectionVisuallyEmpty(chunkX, y, chunkZ) || ClientChunkApi.isSectionEnclosed(this.world, chunkX, y, chunkZ)) {
                this.finishWithoutTask(chunkX, y, chunkZ); // it may still show what was there before
            } else {
                this.scheduleBuildInOrder(chunkX, y, chunkZ);
            }
        }
    }

    /** Embeddium Legacy: see {@code ClientChunkApi.onChunkSettled}. */
    public void onChunkSettled(int chunkX, int chunkZ) {
        this.invalidateColumn(chunkX, chunkZ);
        for (int x = chunkX - 1; x <= chunkX + 1; x++) {
            for (int z = chunkZ - 1; z <= chunkZ + 1; z++) {
                if (!this.world.getChunk(x, z).isEmpty() && !this.isWaitingForNeighbor(x, z)) {
                    this.buildColumn(x, z);
                }
            }
        }
    }

    @Override
    protected boolean allowImportantRebuilds() {
        return !CeleritasVintage.options().performance.alwaysDeferChunkUpdates;
    }

    @Override
    protected void scheduleSectionForRebuild(int x, int y, int z, boolean important) {
        this.sectionCache.invalidate(x, y, z);
        super.scheduleSectionForRebuild(x, y, z, important);
    }

    @Override
    public void updateChunks(boolean updateImmediately) {
        this.sectionCache.cleanup();
        super.updateChunks(updateImmediately);
    }

    /**
     * This ridiculous workaround is needed because some mods rely on side effects of calling getRenderBoundingBox
     * to initialize tile entity state. It can be removed if we start using getRenderBoundingBox for TE rendering
     * again.
     */
    @SuppressWarnings("unchecked")
    private static void retrieveBBForList(List<?> blockEntities) {
        if (!blockEntities.isEmpty()) {
            for (var be : (List<TileEntity>)blockEntities) {
                be.getRenderBoundingBox();
            }
        }
    }

    @Override
    protected boolean updateSectionInfo(RenderSection render, @Nullable BuiltRenderSectionData info) {
        if (info instanceof MinecraftBuiltRenderSectionData<?,?> mcData) {
            retrieveBBForList(mcData.culledBlockEntities);
            retrieveBBForList(mcData.globalBlockEntities);
        }
        return super.updateSectionInfo(render, info);
    }

    @Override
    protected @Nullable SectionTicker createSectionTicker() {
        return new GenericSectionSpriteTicker<>(SpriteUtil::markSpriteActive);
    }

    private static class ChunkRenderer extends DefaultChunkRenderer {

        public ChunkRenderer(RenderDevice device, RenderPassConfiguration<?> renderPassConfiguration) {
            super(device, renderPassConfiguration, GLStateManagerFogService.INSTANCE, GLStateManagerGlStateService.INSTANCE);
        }

        /** Stands for the shader pack's shadow camera; see {@link #getRenderView()}. */
        private static final Object SHADOW_VIEW = new Object();

        @Override
        public boolean useBlockFaceCulling(){
            // Embeddium Legacy: face culling is relative to the player camera. A shadow map is rendered from the sun, so
            // culling against the player would drop faces that cast shadows and make them depend on where you stand.
            return !ShaderModApi.isRenderingShadowPass() && CeleritasVintage.options().performance.useBlockFaceCulling;
        }

        @Override
        protected Object getRenderView() {
            return ShaderModApi.isRenderingShadowPass() ? SHADOW_VIEW : DEFAULT_VIEW;
        }

        @Override
        protected void configureShaderInterface(ChunkShaderInterface shader) {
            shader.setTextureSlot(ChunkShaderTextureSlot.BLOCK, 0);
            shader.setTextureSlot(ChunkShaderTextureSlot.LIGHT, 1);
            shader.setTextureSlot(ChunkShaderTextureSlot.ATLAS_EDGE_MASK, VintageRenderPassConfigurationBuilder.ATLAS_EDGE_MASK_TEXTURE_UNIT);
        }
    }
}
