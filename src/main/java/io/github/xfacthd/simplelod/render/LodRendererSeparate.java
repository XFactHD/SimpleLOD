package io.github.xfacthd.simplelod.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.IndexType;
import net.minecraft.client.renderer.DynamicGpuDataStorageMapped;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

final class LodRendererSeparate extends LodRenderer {
    private final DynamicGpuDataStorageMapped<LodChunkInfo> lodChunkUniforms = new DynamicGpuDataStorageMapped<>(
            "LOD Chunk UBO", LodChunkInfo.SIZE, GpuBuffer.USAGE_UNIFORM, 2
    );

    @Override
    LodRenderer.LodChunksToRender prepare(GpuBufferSlice transformBuffer, boolean wireframe, VisibleLodChunks chunks) {
        int expectedChunkCount = chunks.chunks().size();
        List<SeparateDraw> draws = new ArrayList<>(expectedChunkCount);
        List<LodChunkInfo> chunkInfos = new ArrayList<>(expectedChunkCount);
        int maxIndexCount = chunks.forEach(chunkInfos, (mesh, baseVertex, infoIndex) -> {
            GpuBuffer vertexBuffer = Objects.requireNonNull(mesh.buffer());
            draws.add(new SeparateDraw(vertexBuffer, baseVertex, mesh.indexCount(), infoIndex));
        });
        GpuBufferSlice[] chunkUniforms = lodChunkUniforms.writeData(chunkInfos.toArray(LodChunkInfo[]::new));

        RenderPipeline pipeline = wireframe ? LodRenderPipelines.LOD_WIREFRAME : LodRenderPipelines.LOD_OPAQUE;
        return new SeparateLodChunksToRender(transformBuffer, pipeline, maxIndexCount, draws, chunkUniforms);
    }

    @Override
    void endFrame() {
        super.endFrame();
        lodChunkUniforms.endFrame();
    }

    @Override
    String getType() {
        return "naive";
    }

    @Override
    public void close() {
        super.close();
        lodChunkUniforms.close();
    }

    record SeparateDraw(GpuBuffer vertexBuffer, int baseVertex, int indexCount, int uboIndex) {}

    record SeparateLodChunksToRender(
            GpuBufferSlice transformBuffer,
            RenderPipeline pipeline,
            int maxIndexCount,
            List<SeparateDraw> draws,
            GpuBufferSlice[] chunkUniforms
    ) implements LodRenderer.LodChunksToRender {
        @Override
        public void render(RenderPass renderPass, GpuBuffer defaultIndexBuffer, IndexType defaultIndexType) {
            renderPass.setIndexBuffer(defaultIndexBuffer, defaultIndexType);
            for (SeparateDraw draw : draws) {
                renderPass.setVertexBuffer(0, draw.vertexBuffer.slice());
                renderPass.setUniform(LodRenderer.LOD_CHUNK_UBO_NAME, chunkUniforms[draw.uboIndex]);
                renderPass.drawIndexed(draw.indexCount, 1, 0, draw.baseVertex, 0);
            }
        }
    }
}
