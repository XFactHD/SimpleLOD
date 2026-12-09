package io.github.xfacthd.simplelod.debug;

import io.github.xfacthd.simplelod.SimpleLOD;
import io.github.xfacthd.simplelod.compiler.LodCompiler;
import io.github.xfacthd.simplelod.render.LodRenderer;
import io.github.xfacthd.simplelod.storage.LodChunkStorage;
import io.github.xfacthd.simplelod.util.Config;
import net.minecraft.client.gui.components.debug.DebugColumn;
import net.minecraft.client.gui.components.debug.DebugGroup;
import net.minecraft.client.gui.components.debug.DebugScreenDisplayer;
import net.minecraft.client.gui.components.debug.DebugScreenEntry;
import net.minecraft.client.gui.components.debug.DebugScreenEntryStatus;
import net.minecraft.client.gui.components.debug.DebugScreenProfile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.neoforge.client.event.AppendDebugScreenProfilesEvent;
import org.jspecify.annotations.Nullable;

public final class DebugEntryLodStats implements DebugScreenEntry {
    private static final DebugGroup LOD_RENDERER = DebugGroup.Builder.titled("SimpleLOD Renderer")
            .withPreferredColumn(DebugColumn.Side.RIGHT)
            .build();

    @Override
    public void display(DebugScreenDisplayer displayer, @Nullable Level level, @Nullable LevelChunk clientChunk, @Nullable LevelChunk serverChunk) {
        LodChunkStorage storage = LodChunkStorage.tryGet();
        if (storage == null) {
            return;
        }

        StorageStats storageStats = storage.getDebugStats();
        RendererStats rendererStats = LodRenderer.getDebugStats();
        displayer.addFactToGroup(LOD_RENDERER, "Render Distance", fact -> fact.value(Config.getRenderDistance()));
        displayer.addFactToGroup(LOD_RENDERER, "Loaded Chunks", fact -> fact.value(storageStats.loadedChunks()));
        displayer.addFactToGroup(LOD_RENDERER, "Visible Chunks", fact -> fact.value(rendererStats.visibleChunks()));
        displayer.addFactToGroup(LOD_RENDERER, "Meshing Mode", fact -> fact.value(LodCompiler.getMeshMode()));
        displayer.addFactToGroup(LOD_RENDERER, "Render Mode", fact -> fact.value(rendererStats.mode()));
        displayer.addFactToGroup(LOD_RENDERER, "Update", fact -> fact.value(Math.round(storageStats.updateTime())).text("us"));
        displayer.addFactToGroup(LOD_RENDERER, "Extract", fact -> fact.value(Math.round(rendererStats.extractTime())).text("us"));
        displayer.addFactToGroup(LOD_RENDERER, "Prepare", fact -> fact.value(Math.round(rendererStats.prepareTime())).text("us"));
        displayer.addFactToGroup(LOD_RENDERER, "Render", fact -> fact.value(Math.round(rendererStats.renderTime())).text("us"));
    }

    @Override
    public boolean isAllowed(boolean reducedDebugInfo) {
        return true;
    }

    public static void onRegisterDebugEntries(AppendDebugScreenProfilesEvent event) {
        if (!FMLLoader.getCurrent().isProduction()) {
            event.includeInProfile(SimpleLOD.DEBUG_ENTRY_LOD_STATS.key(), DebugScreenProfile.DEFAULT, DebugScreenEntryStatus.IN_OVERLAY);
        }
    }
}
