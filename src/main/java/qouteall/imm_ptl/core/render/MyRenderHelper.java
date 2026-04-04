package qouteall.imm_ptl.core.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.opengl.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.apache.commons.lang3.Validate;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.opengl.GL11;
import qouteall.imm_ptl.core.CHelper;
import qouteall.imm_ptl.core.ClientWorldLoader;
import qouteall.imm_ptl.core.miscellaneous.IPVanillaCopy;
import qouteall.imm_ptl.core.portal.Portal;
import qouteall.imm_ptl.core.render.context_management.PortalRendering;
import qouteall.imm_ptl.core.render.context_management.RenderStates;
import qouteall.imm_ptl.core.render.context_management.WorldRenderInfo;
import qouteall.q_misc_util.my_util.TriangleConsumer;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferByte;
import java.awt.image.Raster;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.stream.IntStream;

import static org.lwjgl.opengl.GL11.GL_BACK;
import static org.lwjgl.opengl.GL11.GL_COLOR_BUFFER_BIT;
import static org.lwjgl.opengl.GL11.GL_DEPTH_COMPONENT;
import static org.lwjgl.opengl.GL11.GL_FLOAT;
import static org.lwjgl.opengl.GL11.GL_FRONT;
import static org.lwjgl.opengl.GL11.GL_RED;
import static org.lwjgl.opengl.GL11.glCullFace;
import static org.lwjgl.opengl.GL11.glReadPixels;

public class MyRenderHelper {

    // Lazy-initialized: Minecraft instance may not exist during mod loading in MC 26.1
    public static Minecraft client() { return Minecraft.getInstance(); }

    public static void init() {
        // In MC 26.1, core shader JSONs and ShaderInstance are removed.
        // Custom shaders are now handled via RenderPipeline/RenderType definitions
        // defined in IPRenderPipelines. No shader loading signal needed.
    }

    /**
     * Draws the portal area with the framebuffer content sampled from screen coordinates.
     * The portal mesh only provides the visible mask; the fragment shader samples the
     * remote framebuffer by gl_FragCoord so the portal keeps correct window-like parallax.
     */
    public static void drawPortalAreaWithFramebuffer(
        Portal portal,
        RenderTarget textureProvider,
        Matrix4f modelViewMatrix,
        Matrix4f projectionMatrix
    ) {
        if (textureProvider.getColorTextureView() == null) {
            return;
        }

        MeshData meshData = buildPortalAreaMesh(portal);
        if (meshData == null) {
            return;
        }

        // Set the model-view matrix into RenderSystem so the RenderType.draw()
        // path picks it up via RenderSystem.getModelViewMatrix().
        RenderSystem.getModelViewMatrix().set(modelViewMatrix);

        var pipeline = IPRenderPipelines.PORTAL_AREA_TEXTURED;

        // Resolve render targets exactly as RenderType.draw() does —
        // check outputColorTextureOverride/outputDepthTextureOverride first,
        // then fall back to the main render target. This ensures depth testing
        // uses the same depth buffer the frame graph wrote terrain depth into.
        com.mojang.blaze3d.pipeline.RenderTarget renderTarget =
            net.minecraft.client.Minecraft.getInstance().getMainRenderTarget();
        com.mojang.blaze3d.textures.GpuTextureView colorTexture =
            RenderSystem.outputColorTextureOverride != null
                ? RenderSystem.outputColorTextureOverride
                : renderTarget.getColorTextureView();
        com.mojang.blaze3d.textures.GpuTextureView depthTexture =
            renderTarget.useDepth
                ? (RenderSystem.outputDepthTextureOverride != null
                    ? RenderSystem.outputDepthTextureOverride
                    : renderTarget.getDepthTextureView())
                : null;

        var dynamicTransforms = RenderSystem.getDynamicUniforms().writeTransform(
            RenderSystem.getModelViewMatrix(),
            new Vector4f(1.0F, 1.0F, 1.0F, 1.0F),
            new Vector3f(),
            new Matrix4f()
        );

        try (meshData) {
            var vertexBuffer = pipeline.getVertexFormat()
                .uploadImmediateVertexBuffer(meshData.vertexBuffer());

            try (RenderPass renderPass = RenderSystem.getDevice()
                .createCommandEncoder()
                .createRenderPass(
                    () -> "Immersive Portals portal composite",
                    colorTexture,
                    OptionalInt.empty(),
                    depthTexture,
                    OptionalDouble.empty()
                )) {
                renderPass.setPipeline(pipeline);
                RenderSystem.bindDefaultUniforms(renderPass);
                renderPass.setUniform("DynamicTransforms", dynamicTransforms);
                renderPass.bindTexture(
                    "Sampler0",
                    textureProvider.getColorTextureView(),
                    RenderSystem.getSamplerCache().getClampToEdge(com.mojang.blaze3d.textures.FilterMode.LINEAR)
                );
                renderPass.setVertexBuffer(0, vertexBuffer);
                renderPass.draw(0, meshData.drawState().vertexCount());
            }
        }
    }

    private static MeshData buildPortalAreaMesh(Portal portal) {
        Tesselator tessellator = Tesselator.getInstance();
        BufferBuilder bufferBuilder = tessellator.begin(
            VertexFormat.Mode.TRIANGLES,
            DefaultVertexFormat.POSITION
        );

        Vec3 cameraPos = CHelper.getCurrentCameraPos();
        Vec3 originRelativeToCamera = portal.getOriginPos().subtract(cameraPos);

        TriangleConsumer triangleConsumer = (p0x, p0y, p0z, p1x, p1y, p1z, p2x, p2y, p2z) -> {
            bufferBuilder.addVertex((float) p0x, (float) p0y, (float) p0z);
            bufferBuilder.addVertex((float) p1x, (float) p1y, (float) p1z);
            bufferBuilder.addVertex((float) p2x, (float) p2y, (float) p2z);
        };

        portal.renderViewAreaMesh(originRelativeToCamera, triangleConsumer);

        return bufferBuilder.build();
    }

    public static void renderScreenTriangle() {
        renderScreenTriangle(255, 255, 255, 255);
    }

    public static void renderScreenTriangle(Vec3 color) {
        renderScreenTriangle(
            (int) (color.x * 255),
            (int) (color.y * 255),
            (int) (color.z * 255),
            255
        );
    }

    /**
     * {@link RenderTarget#blitToScreen(int, int)}
     */
    @IPVanillaCopy
    public static void renderScreenTriangle(int r, int g, int b, int a) {
        Matrix4f identityMatrix = new Matrix4f();
        identityMatrix.identity();

        RenderSystem.getModelViewMatrix().set(identityMatrix);

        Tesselator tessellator = Tesselator.getInstance();
        BufferBuilder bufferBuilder = tessellator
            .begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);

        bufferBuilder.addVertex(1, -1, 0).setColor(r, g, b, a);
        bufferBuilder.addVertex(1, 1, 0).setColor(r, g, b, a);
        bufferBuilder.addVertex(-1, 1, 0).setColor(r, g, b, a);

        bufferBuilder.addVertex(-1, 1, 0).setColor(r, g, b, a);
        bufferBuilder.addVertex(-1, -1, 0).setColor(r, g, b, a);
        bufferBuilder.addVertex(1, -1, 0).setColor(r, g, b, a);

        MeshData meshData = bufferBuilder.build();
        if (meshData != null) {
            IPRenderPipelines.SCREEN_TRIANGLE_RENDER_TYPE.draw(meshData);
        }
    }

    public static void testOneTriangle(int r, int g, int b, int a) {
        Matrix4f identityMatrix = new Matrix4f();
        identityMatrix.identity();

        RenderSystem.getModelViewMatrix().set(identityMatrix);

        Tesselator tessellator = Tesselator.getInstance();
        BufferBuilder bufferBuilder = tessellator
            .begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);

        // down triangle
        bufferBuilder.addVertex(-1, 1, 0).setColor(r, g, b, a);
        bufferBuilder.addVertex(-1, -1, 0).setColor(r, g, b, a);
        bufferBuilder.addVertex(1, -1, 0).setColor(r, g, b, a);

        bufferBuilder.addVertex(1, 0, 0).setColor(r, g, b, a);
        bufferBuilder.addVertex(0, 1, 0).setColor(r, g, b, a);
        bufferBuilder.addVertex(-1, 0, 0).setColor(r, g, b, a);

        MeshData meshData = bufferBuilder.build();
        if (meshData != null) {
            IPRenderPipelines.SCREEN_TRIANGLE_RENDER_TYPE.draw(meshData);
        }
    }

    /**
     * {@link RenderTarget#blitToScreen(int, int)}
     */
    public static void drawScreenFrameBuffer(
        RenderTarget textureProvider,
        boolean doUseAlphaBlend,
        boolean doEnableModifyAlpha
    ) {
        int x = 0;
        int y = 0;

        int viewportWidth = textureProvider.width;
        int viewportHeight = textureProvider.height;

        drawFramebufferWithCoordinatesAndDimensions(
            textureProvider, doUseAlphaBlend, doEnableModifyAlpha,
            x, y, viewportWidth, viewportHeight
        );
    }

    public static void drawFramebuffer(
        RenderTarget textureProvider, boolean doUseAlphaBlend, boolean doEnableModifyAlpha,
        float xMin, float xMax, float yMin, float yMax
    ) {
        drawFramebufferWithCoordinatesAndDimensions(
            textureProvider,
            doUseAlphaBlend, doEnableModifyAlpha,
            0, 0,
            client().getWindow().getWidth(),
            client().getWindow().getHeight()
        );
    }

    public static void drawFramebufferWithViewport(
        RenderTarget textureProvider, boolean doUseAlphaBlend, boolean doEnableModifyAlpha,
        float left, float right, float bottom, float up,
        int viewportWidth, int viewportHeight
    ) {
        drawFramebufferWithCoordinatesAndDimensions(
            textureProvider,
            doUseAlphaBlend, doEnableModifyAlpha,
            0, 0,
            viewportWidth, viewportHeight
        );
    }

    public static void drawFramebufferWithBounds(
        RenderTarget textureProvider, boolean doUseAlphaBlend, boolean doEnableModifyAlpha,
        int xMin, int xMax, int yMin, int yMax
    ) {
        drawFramebufferWithCoordinatesAndDimensions(
            textureProvider,
            doUseAlphaBlend, doEnableModifyAlpha,
            xMin, yMin,
            Mth.abs(xMax - xMin),
            Mth.abs(yMax - yMin)
        );
    }

    /**
     * {@link RenderTarget#blitToScreen(int, int)}
     * In MC 26.1, framebuffer blitting is done via RenderPass with a blit pipeline.
     * The source framebuffer's color texture is bound as a sampler and drawn as a
     * fullscreen triangle onto the destination render target.
     */
    @IPVanillaCopy
    public static void drawFramebufferWithCoordinatesAndDimensions(
        RenderTarget textureProvider, boolean doUseAlphaBlend, boolean doEnableModifyAlpha,
        int x, int y, int viewportWidth, int viewportHeight
    ) {
        CHelper.checkGlError();

        if (textureProvider.getColorTextureView() == null) {
            return;
        }

        // In MC 26.1, use the RenderTarget's blitAndBlendToTexture to blit the
        // source framebuffer onto the main render target.
        RenderTarget mainTarget = client().getMainRenderTarget();
        if (mainTarget.getColorTextureView() != null) {
            textureProvider.blitAndBlendToTexture(mainTarget.getColorTextureView());
        }

        CHelper.checkGlError();
    }

    // it will remove the light sections that are marked to be removed
    // if not, light data will cause minor memory leak
    // and wrongly remove the light data when the chunks get reloaded to client
    // this should not run before world rendering or the smooth lighting may become abnormal in section edge
    public static void lateUpdateLight() {
        if (!ClientWorldLoader.getIsInitialized()) {
            return;
        }

        ClientWorldLoader.getClientWorlds().forEach(world -> {
            if (!RenderStates.isDimensionRendered(world.dimension())) {
                world.getChunkSource().getLightEngine().runLightUpdates();
            }
        });
    }

    /**
     * If we don't do this
     * the future created in {@link SectionRenderDispatcher#uploadSectionLayer}
     * may never complete
     */
    public static void earlyRemoteUpload() {
        if (!ClientWorldLoader.getIsInitialized()) {
            return;
        }

        // In MC 26.1, section upload is handled automatically by the SectionRenderDispatcher
        // No manual uploadAllPendingUploads() call is needed
    }

    public static void applyMirrorFaceCulling() {
        glCullFace(GL_FRONT);
    }

    public static void recoverFaceCulling() {
        glCullFace(GL_BACK);
    }

    public static void clearAlphaTo1(RenderTarget mcFrameBuffer) {
        // In MC 26.1, RenderTarget no longer has bindWrite/clearColor/clear.
        // Clearing alpha is handled differently with the new GPU texture-based framebuffers.
        // This is a no-op for now as the new rendering pipeline handles alpha differently.
        GlStateManager._colorMask(8); // alpha only
        GL11.glClearColor(0, 0, 0, 1.0f);
        GlStateManager._clear(GL_COLOR_BUFFER_BIT);
        GlStateManager._colorMask(15); // R|G|B|A
    }

    public static void restoreViewPort() {
        Minecraft client = Minecraft.getInstance();
        GlStateManager._viewport(
            0,
            0,
            client().getWindow().getWidth(),
            client().getWindow().getHeight()
        );
    }

    public static float transformFogDistance(float value) {
        if (!WorldRenderInfo.isFogEnabled()) {
            return value * 23333;
        }

        // just disable fog for fuse-view portals for now
        if (PortalRendering.isRendering()) {
            Portal renderingPortal = PortalRendering.getRenderingPortal();

            if (renderingPortal.isFuseView()) {
                return value * 23333;
            }
        }

        return value;
    }

    private static boolean debugEnabled = false;

    public static void debugFramebufferDepth() {
        if (!debugEnabled) {
            return;
        }
        debugEnabled = false;

        int width = client().getMainRenderTarget().width;
        int height = client().getMainRenderTarget().height;

        ByteBuffer directBuffer = ByteBuffer.allocateDirect(width * height * 4).order(ByteOrder.LITTLE_ENDIAN);

        FloatBuffer floatBuffer = directBuffer.asFloatBuffer();

        glReadPixels(
            0, 0, width, height,
            GL_DEPTH_COMPONENT, GL_FLOAT, floatBuffer
        );

        float[] data = new float[width * height];

        floatBuffer.rewind();
        floatBuffer.get(data);

        float maxValue = (float) IntStream.range(0, data.length)
            .mapToDouble(i -> data[i]).max().getAsDouble();
        float minValue = (float) IntStream.range(0, data.length)
            .mapToDouble(i -> data[i]).min().getAsDouble();

        byte[] grayData = new byte[width * height];
        for (int i = 0; i < data.length; i++) {
            float datum = data[i];

            datum = (datum - minValue) / (maxValue - minValue);

            grayData[i] = (byte) (datum * 255);
        }

        BufferedImage bufferedImage =
            new BufferedImage(width, height, BufferedImage.TYPE_BYTE_GRAY);

        bufferedImage.setData(
            Raster.createRaster(
                bufferedImage.getSampleModel(),
                new DataBufferByte(grayData, grayData.length), new Point()
            )
        );

        System.out.println("oops");
    }

    public static void debugFramebufferColorRed() {
        if (!debugEnabled) {
            return;
        }
        debugEnabled = false;

        int width = client().getMainRenderTarget().width;
        int height = client().getMainRenderTarget().height;

        ByteBuffer directBuffer = ByteBuffer.allocateDirect(width * height * 4).order(ByteOrder.LITTLE_ENDIAN);

        FloatBuffer floatBuffer = directBuffer.asFloatBuffer();

        glReadPixels(
            0, 0, width, height,
            GL_RED, GL_FLOAT, floatBuffer
        );

        float[] data = new float[width * height];

        floatBuffer.rewind();
        floatBuffer.get(data);

        float maxValue = (float) IntStream.range(0, data.length)
            .mapToDouble(i -> data[i]).max().getAsDouble();
        float minValue = (float) IntStream.range(0, data.length)
            .mapToDouble(i -> data[i]).min().getAsDouble();

        byte[] grayData = new byte[width * height];
        for (int i = 0; i < data.length; i++) {
            float datum = data[i];

            datum = (datum - minValue) / (maxValue - minValue);

            grayData[i] = (byte) (datum * 255);
        }

        BufferedImage bufferedImage =
            new BufferedImage(width, height, BufferedImage.TYPE_BYTE_GRAY);

        bufferedImage.setData(
            Raster.createRaster(
                bufferedImage.getSampleModel(),
                new DataBufferByte(grayData, grayData.length), new Point()
            )
        );

        System.out.println("oops");
    }
}
