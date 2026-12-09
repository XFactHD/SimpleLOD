package io.github.xfacthd.simplelod.render;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.nio.file.Path;

final class NoiseTextureProvider implements TextureProvider<NoiseTextureProvider.NoiseTextureIntermediaryResources, TextureResources> {
    private static final String LABEL = "simplelod_noise";
    private static final GpuFormat FORMAT = GpuFormat.RGBA8_UNORM;
    private static final int SIZE = 16;
    private static final int PIXEL_SIZE = FORMAT.blockSize();
    private static final int BUFFER_SIZE = SIZE * SIZE * PIXEL_SIZE;
    private static final double MIN = 0.93;
    private static final double MAX = 1.0;
    private static final long SEED = 0L;

    @Override
    public NoiseTextureIntermediaryResources prepareState(ResourceManager resourceManager, Identifier identifier) {
        ByteBuffer buffer = MemoryUtil.memAlloc(BUFFER_SIZE);
        SimplexNoise noise = new SimplexNoise(RandomSource.create(SEED));
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                double value = noise.get(x, y);
                value = Mth.lerp(value, MIN, MAX);
                buffer.putInt((y * SIZE + x) * PIXEL_SIZE, ARGB.gray((float) value));
            }
        }
        return new NoiseTextureIntermediaryResources.Generated(buffer);
    }

    @Override
    public NoiseTextureIntermediaryResources missingState() {
        return new NoiseTextureIntermediaryResources.Missing();
    }

    @Override
    public TextureResources createTexture(NoiseTextureIntermediaryResources state, Identifier identifier) {
        GpuDevice device = RenderSystem.getDevice();
        GpuTexture texture = device.createTexture(LABEL, GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING, FORMAT, SIZE, SIZE, 1, 1);
        GpuTextureView textureView = device.createTextureView(texture);
        GpuSampler sampler = RenderSystem.getSamplerCache().getRepeat(FilterMode.NEAREST);
        state.upload(device.createCommandEncoder(), texture);
        return new TextureResources(texture, textureView, sampler);
    }

    @Override
    public void dumpContents(Identifier identifier, Path outputDirectory, TextureResources texture) {
        texture.dumpContents(identifier, outputDirectory);
    }

    @Override
    public void releaseTexture(TextureResources texture) {
        texture.close();
    }

    sealed interface NoiseTextureIntermediaryResources extends IntermediaryResources {
        void upload(CommandEncoder commandEncoder, GpuTexture texture);

        record Generated(ByteBuffer buffer) implements NoiseTextureIntermediaryResources {
            @Override
            public void upload(CommandEncoder commandEncoder, GpuTexture texture) {
                commandEncoder.writeToTexture(texture, buffer, 0, 0, 0, 0, SIZE, SIZE);
            }

            @Override
            public void close() {
                MemoryUtil.memFree(buffer);
            }
        }

        record Missing(NativeImage image) implements NoiseTextureIntermediaryResources {
            Missing() {
                this(MissingTextureAtlasSprite.generateMissingImage());
            }

            @Override
            public void upload(CommandEncoder commandEncoder, GpuTexture texture) {
                image.writeToGpuTexture(commandEncoder, texture);
            }

            @Override
            public void close() {
                image.close();
            }
        }
    }
}
