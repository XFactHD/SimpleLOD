package io.github.xfacthd.simplelod;

import io.github.xfacthd.simplelod.compiler.LodCompiler;
import io.github.xfacthd.simplelod.generator.SpriteColorCache;
import io.github.xfacthd.simplelod.render.LodRenderPipelines;
import io.github.xfacthd.simplelod.render.LodRenderer;
import io.github.xfacthd.simplelod.storage.LodChunkStorage;
import io.github.xfacthd.simplelod.util.Config;
import io.github.xfacthd.simplelod.debug.DebugEntryLodStats;
import net.minecraft.SharedConstants;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.gui.components.debug.DebugScreenEntry;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.lifecycle.ClientStoppingEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(value = SimpleLOD.MOD_ID, dist = Dist.CLIENT)
@SuppressWarnings("UtilityClassWithPublicConstructor")
public final class SimpleLOD {
    public static final String MOD_ID = "simplelod";
    private static final DeferredRegister<DebugScreenEntry> DEBUG_SCREEN_ENTRIES = DeferredRegister.create(ClientRegistries.DEBUG_SCREEN_ENTRY, MOD_ID);
    public static final Holder<DebugScreenEntry> DEBUG_ENTRY_LOD_STATS = DEBUG_SCREEN_ENTRIES.register("lod_stats", DebugEntryLodStats::new);

    public SimpleLOD(IEventBus modBus, ModContainer modContainer) {
        modBus.addListener(LodRenderPipelines::onRegisterRenderPipelines);
        modBus.addListener(DebugEntryLodStats::onRegisterDebugEntries);
        modBus.addListener(SimpleLOD::onRegisterReloadListeners);
        DEBUG_SCREEN_ENTRIES.register(modBus);

        NeoForge.EVENT_BUS.addListener(LodChunkStorage::onLevelLoad);
        NeoForge.EVENT_BUS.addListener(LodChunkStorage::onLevelUnload);
        NeoForge.EVENT_BUS.addListener(LodChunkStorage::onClientTick);
        if (SharedConstants.DEBUG_HOTKEYS) {
            NeoForge.EVENT_BUS.addListener(LodChunkStorage::onDebugKeyInput);
        }
        NeoForge.EVENT_BUS.addListener(SimpleLOD::onGameShutdown);

        Config.init(modContainer);
    }

    private static void onRegisterReloadListeners(AddClientReloadListenersEvent event) {
        LodCompiler.setup();
        LodRenderer.setup();
        SpriteColorCache.register(event);
    }

    private static void onGameShutdown(ClientStoppingEvent ignoredEvent) {
        LodRenderer.shutdown();
        LodCompiler.shutdown();
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }
}
