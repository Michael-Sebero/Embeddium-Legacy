package org.taumc.celeritas.impl.render.entity;

import com.michaelsebero.embeddiumlegacy.api.world.ClientChunkApi;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.entity.Entity;
import net.minecraft.util.ClassInheritanceMultiMap;
import net.minecraft.world.chunk.Chunk;
import org.taumc.celeritas.mixin.core.terrain.ChunkAccessor;
import org.taumc.celeritas.mixin.core.terrain.ChunkProviderClientAccessor;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class EntityGatherer {
    public static final int NUM_PASSES = 2;

    private final List<Entity>[] entityLists;
    private final Consumer<Entity> addEntity;

    @SuppressWarnings("unchecked")
    public EntityGatherer() {
        this.entityLists = new List[NUM_PASSES];
        for (int i = 0; i < NUM_PASSES; i++) {
            this.entityLists[i] = new ArrayList<>();
        }
        var entityLists = this.entityLists;
        this.addEntity = entity -> {
            for (int i = 0; i < NUM_PASSES; i++) {
                if (entity.shouldRenderInPass(i)) {
                    entityLists[i].add(entity);
                }
            }
        };
    }

    public void clear() {
        for (int i = 0; i < NUM_PASSES; i++) {
            entityLists[i].clear();
        }
    }

    public List<Entity>[] getLoadedEntityList(WorldClient world) {
        Consumer<Entity> addEntity = this.addEntity;
        // Iterate directly over chunk entity lists where possible - mods may create multipart entities that are not
        // added to the main loadedEntityList.
        if (world.getChunkProvider() instanceof ChunkProviderClientAccessor provider) {
            var loadedChunks = provider.celeritas$getLoadedChunks();
            for (Chunk chunk : loadedChunks.values()) {
                addChunkEntities(chunk, addEntity);
            }
            // Embeddium Legacy: chunks other mods show outside the provider's map (Bobby Legacy's fake chunks).
            ClientChunkApi.forEachExtraChunk(world, chunk -> addChunkEntities(chunk, addEntity));
        } else {
            // Best we can do is the loaded entity list - this will miss some multipart entities
            world.loadedEntityList.forEach(addEntity);
        }
        return this.entityLists;
    }

    private static void addChunkEntities(Chunk chunk, Consumer<Entity> addEntity) {
        if (!((ChunkAccessor)chunk).celeritas$getHasEntities()) {
            return;
        }
        for (ClassInheritanceMultiMap<Entity> map : chunk.getEntityLists()) {
            // Embeddium Legacy: most of a chunk's 16 lists are empty.
            if (!map.isEmpty()) {
                map.forEach(addEntity);
            }
        }
    }
}
