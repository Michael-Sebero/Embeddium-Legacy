package org.taumc.celeritas.impl.render.terrain.compile;

//? if 1.10.2 {
//?}
import lombok.Getter;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumBlockRenderType;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import org.embeddedt.embeddium.impl.model.quad.properties.ModelQuadFacing;
import org.embeddedt.embeddium.impl.render.chunk.RenderPassConfiguration;
import org.embeddedt.embeddium.impl.render.chunk.compile.ChunkBuildBuffers;
import org.embeddedt.embeddium.impl.render.chunk.compile.ChunkBuildContext;
import org.embeddedt.embeddium.impl.render.chunk.data.MinecraftBuiltRenderSectionData;
import org.embeddedt.embeddium.impl.render.chunk.sprite.SpriteTransparencyLevel;
import org.embeddedt.embeddium.impl.render.chunk.terrain.material.Material;
import org.embeddedt.embeddium.impl.render.chunk.vertex.format.ChunkVertexEncoder;
import org.embeddedt.embeddium.impl.util.QuadUtil;
import org.lwjgl.opengl.GL11;
import org.taumc.celeritas.CeleritasVintage;
import org.taumc.celeritas.impl.extensions.TextureMapExtension;
import org.taumc.celeritas.impl.render.terrain.compile.light.LightDataCache;
import org.taumc.celeritas.impl.render.terrain.compile.pipeline.VintageBlockRenderer;
import org.taumc.celeritas.impl.world.WorldSlice;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import static org.taumc.celeritas.lwjgl.LWJGLServiceProvider.LWJGL;

public class VintageChunkBuildContext extends ChunkBuildContext {
    public static final BlockRenderLayer[] LAYERS = BlockRenderLayer.values();
    private final TextureMapExtension textureAtlas;
    private final net.minecraft.client.renderer.BufferBuilder[] worldRenderers = new net.minecraft.client.renderer.BufferBuilder[LAYERS.length];
    private final boolean[] usedWorldRenderers = new boolean[LAYERS.length];
    @Getter
    private int offX, offY, offZ;
    @Getter
    private final WorldSlice worldSlice;
    @Getter
    private final VintageBlockRenderer blockRenderer;
    private final RenderPassConfiguration<?> renderPassConfiguration;
    private final LightDataCache lightDataCache;
    private final boolean useRenderPassOptimization;

    // --- Embeddium Legacy: block context for encoders (see BlockAwareChunkVertexEncoder) ---
    private final BlockContextBroadcaster blockContext;
    /** Quads that vanilla renderers wrote into a layer's BufferBuilder while one block was being meshed. */
    private static final class VanillaSegment {
        final int firstQuad, quadCount;
        final IBlockState state;
        final BlockPos pos;
        final boolean fluid;

        VanillaSegment(int firstQuad, int quadCount, IBlockState state, BlockPos pos, boolean fluid) {
            this.firstQuad = firstQuad;
            this.quadCount = quadCount;
            this.state = state;
            this.pos = pos;
            this.fluid = fluid;
        }
    }
    @SuppressWarnings("unchecked")
    private final List<VanillaSegment>[] vanillaSegments = new List[LAYERS.length];
    private final int[] vertexCountsAtBlockStart = new int[LAYERS.length];
    private IBlockAccess currentWorld;
    private IBlockState currentBlockState;
    private BlockPos currentBlockPos;
    private boolean currentBlockFluid;
    /** The block's own context while {@link #pushBlockContext} has replaced it; null otherwise. */
    private IBlockState pushedOverState;
    private boolean pushedOverFluid;

    public VintageChunkBuildContext(WorldClient world, RenderPassConfiguration renderPassConfiguration) {
        super(renderPassConfiguration);
        this.renderPassConfiguration = renderPassConfiguration;
        this.worldSlice = new WorldSlice(world);
        this.lightDataCache = new LightDataCache(this.worldSlice);
        this.blockRenderer = new VintageBlockRenderer(this, lightDataCache);
        this.textureAtlas = (TextureMapExtension) Minecraft.getMinecraft().getTextureMapBlocks();
        this.useRenderPassOptimization = CeleritasVintage.options().performance.useRenderPassOptimization;

        this.blockContext = new BlockContextBroadcaster(renderPassConfiguration.defaultSolidMaterial().pass.vertexType().usesBlockContext());
        for (int i = 0; i < this.vanillaSegments.length; i++) {
            this.vanillaSegments[i] = new ArrayList<>();
        }
        this.buffers.setEncoderListener(this.blockContext::onEncoderCreated);
    }

    /**
     * Call before meshing a block and {@link #endBlock()} after. Does nothing unless the vertex type uses block context.
     *
     * @param pos mutable and reused by the caller; it is copied if it has to be kept
     */
    public void beginBlock(IBlockState state, IBlockAccess world, BlockPos pos) {
        if (!this.blockContext.isEnabled()) {
            return;
        }
        this.currentWorld = world;
        this.currentBlockState = state;
        this.currentBlockPos = pos;
        this.currentBlockFluid = state.getRenderType() == EnumBlockRenderType.LIQUID;
        for (int i = 0; i < LAYERS.length; i++) {
            this.vertexCountsAtBlockStart[i] = this.usedWorldRenderers[i] ? this.worldRenderers[i].getVertexCount() : 0;
        }
        this.blockContext.begin(state, world, pos, this.currentBlockFluid);
    }

    public void endBlock() {
        if (!this.blockContext.isEnabled()) {
            return;
        }
        if (this.pushedOverState != null) {
            this.popBlockContext();
        }
        this.blockContext.end();
        this.recordVanillaSegments();
        this.currentBlockState = null;
        this.currentBlockPos = null;
    }

    /**
     * Attributes what is drawn from now on, at the current block position, to {@code state} (see
     * {@link com.michaelsebero.embeddiumlegacy.api.shader.VanillaFormatBufferBuilder#pushBlockContext}).
     */
    public boolean pushBlockContext(IBlockState state, boolean fluid) {
        if (!this.blockContext.isEnabled() || this.currentBlockState == null || this.pushedOverState != null) {
            return false;
        }
        this.recordVanillaSegments();
        this.pushedOverState = this.currentBlockState;
        this.pushedOverFluid = this.currentBlockFluid;
        this.switchBlockContext(state, fluid);
        return true;
    }

    public void popBlockContext() {
        if (this.pushedOverState == null) {
            return;
        }
        this.recordVanillaSegments();
        IBlockState state = this.pushedOverState;
        this.pushedOverState = null;
        this.switchBlockContext(state, this.pushedOverFluid);
    }

    private void switchBlockContext(IBlockState state, boolean fluid) {
        this.blockContext.end();
        this.currentBlockState = state;
        this.currentBlockFluid = fluid;
        this.blockContext.begin(state, this.currentWorld, this.currentBlockPos, fluid);
    }

    /**
     * Anything a vanilla renderer added to a layer's BufferBuilder since the last call is only encoded later, so remember
     * whose it was (the current context's), and start counting anew.
     */
    private void recordVanillaSegments() {
        BlockPos immutablePos = null;
        for (int i = 0; i < LAYERS.length; i++) {
            if (!this.usedWorldRenderers[i]) {
                continue;
            }
            int before = this.vertexCountsAtBlockStart[i];
            int after = this.worldRenderers[i].getVertexCount();
            if (after > before) {
                if (immutablePos == null) {
                    immutablePos = this.currentBlockPos.toImmutable();
                }
                this.vanillaSegments[i].add(new VanillaSegment(before / 4, (after - before) / 4, this.currentBlockState, immutablePos, this.currentBlockFluid));
            }
            this.vertexCountsAtBlockStart[i] = after;
        }
    }

    public void setupTranslation(int x, int y, int z) {
        this.lightDataCache.reset(x, y, z);

        this.offX = x;
        this.offY = y;
        this.offZ = z;
    }

    public net.minecraft.client.renderer.BufferBuilder getBufferForLayer(BlockRenderLayer layer) {
        var builder = this.worldRenderers[layer.ordinal()];
        if (builder == null) {
            builder = new ChunkBufferBuilder(131072, this, layer);
            this.worldRenderers[layer.ordinal()] = builder;
        }
        if (!this.usedWorldRenderers[layer.ordinal()]) {
            builder.begin(GL11.GL_QUADS, DefaultVertexFormats.BLOCK);
            builder.setTranslation(-this.offX, -this.offY, -this.offZ);
            this.usedWorldRenderers[layer.ordinal()] = true;
        }
        return builder;
    }

    public void convertVanillaDataToCeleritasData(ChunkBuildBuffers buffers) {
        var renderers = this.worldRenderers;
        var used = this.usedWorldRenderers;
        for (int i = 0; i < renderers.length; i++) {
            if(!used[i]) {
                continue;
            }
            var bufferBuilder = Objects.requireNonNull(renderers[i]);
            bufferBuilder.finishDrawing();
            used[i] = false;
            ByteBuffer rawBuffer = bufferBuilder.getByteBuffer();
            var material = buffers.getRenderPassConfiguration().getMaterialForRenderType(LAYERS[i]);
            copyBlockData(rawBuffer, buffers, material, this.vanillaSegments[i]);
            this.vanillaSegments[i].clear();
        }
        this.currentWorld = null;
    }

    @Override
    public void cleanup() {
        super.cleanup();
        this.worldSlice.reset();
        this.currentWorld = null;
        this.pushedOverState = null;
        for (var segments : this.vanillaSegments) {
            segments.clear();
        }
        for (int i = 0; i < LAYERS.length; i++) {
            if (this.usedWorldRenderers[i]) {
                this.worldRenderers[i].finishDrawing();
                this.usedWorldRenderers[i] = false;
            }
        }
    }

    private Material selectMaterial(Material material, TextureAtlasSprite sprite) {
        if (sprite != null && sprite.getClass() == TextureAtlasSprite.class && !sprite.hasAnimationMetadata() && this.useRenderPassOptimization) {
            var transparencyLevel = ((SpriteTransparencyLevel.Holder)sprite).embeddium$getTransparencyLevel();
            if (transparencyLevel == SpriteTransparencyLevel.OPAQUE) {
                // Downgrade to solid
                return this.renderPassConfiguration.defaultSolidMaterial();
            } else if (material == this.renderPassConfiguration.defaultTranslucentMaterial() && transparencyLevel != SpriteTransparencyLevel.TRANSLUCENT) {
                // Downgrade to cutout
                return this.renderPassConfiguration.defaultCutoutMippedMaterial();
            }
        }
        return material;
    }

    private static final int BLOCK_VERTEX_FORMAT_SIZE;

    static {
        var format = DefaultVertexFormats.BLOCK;
        int size = 0;
        for (int i = 0; i < format.getElementCount(); i++) {
            size += format.getElement(i).getSize();
        }
        BLOCK_VERTEX_FORMAT_SIZE = size;
    }

    private void copyBlockData(ByteBuffer source, ChunkBuildBuffers buffers, Material material, List<VanillaSegment> segments) {
        int vsize = BLOCK_VERTEX_FORMAT_SIZE;
        int numQuads = source.limit() / (vsize * 4);
        long ptr = LWJGL.memAddress(source);
        var quad = ChunkVertexEncoder.Vertex.uninitializedQuad();
        var animatedSpritesList = ((MinecraftBuiltRenderSectionData<TextureAtlasSprite, TileEntity>)buffers.getSectionContextBundle()).animatedSprites;
        int segmentIndex = 0;
        VanillaSegment activeSegment = null;
        for(int q = 0; q < numQuads; q++) {
            // Tell block-aware encoders which block these vanilla-rendered quads came from.
            if (!segments.isEmpty()) {
                while (segmentIndex < segments.size() && segments.get(segmentIndex).firstQuad + segments.get(segmentIndex).quadCount <= q) {
                    segmentIndex++;
                }
                VanillaSegment wanted = segmentIndex < segments.size() && segments.get(segmentIndex).firstQuad <= q ? segments.get(segmentIndex) : null;
                if (wanted != activeSegment) {
                    if (activeSegment != null) {
                        this.blockContext.end();
                    }
                    if (wanted != null) {
                        this.blockContext.begin(wanted.state, this.currentWorld, wanted.pos, wanted.fluid);
                    }
                    activeSegment = wanted;
                }
            }
            float uSum = 0, vSum = 0;
            for(int v = 0; v < 4; v++) {
                var vertex = quad[v];
                vertex.x = LWJGL.memGetFloat(ptr);
                vertex.y = LWJGL.memGetFloat(ptr + 4);
                vertex.z = LWJGL.memGetFloat(ptr + 8);
                vertex.color = LWJGL.memGetInt(ptr + 12);
                vertex.u = LWJGL.memGetFloat(ptr + 16);
                vertex.v = LWJGL.memGetFloat(ptr + 20);
                uSum += vertex.u;
                vSum += vertex.v;
                vertex.light = LWJGL.memGetInt(ptr + 24);
                ptr += vsize;
            }
            TextureAtlasSprite sprite = this.textureAtlas.celeritas$findFromUV(uSum * 0.25f, vSum * 0.25f);
            if (sprite != null && sprite.hasAnimationMetadata()) {
                animatedSpritesList.add(sprite);
            }
            int trueNormal = QuadUtil.calculateNormal(quad);
            for (int v = 0; v < 4; v++) {
                var vertex = quad[v];
                vertex.vanillaNormal = trueNormal;
                vertex.trueNormal = trueNormal;
            }
            ModelQuadFacing facing = QuadUtil.findNormalFace(trueNormal);
            Material correctMaterial = selectMaterial(material, sprite);
            buffers.get(correctMaterial).getVertexBuffer(facing).push(quad, correctMaterial);
        }
        if (activeSegment != null) {
            this.blockContext.end();
        }
    }
}
