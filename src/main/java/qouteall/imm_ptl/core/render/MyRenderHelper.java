package qouteall.imm_ptl.core.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.apache.commons.lang3.Validate;
import org.joml.Matrix4f;
import qouteall.imm_ptl.core.CHelper;
import qouteall.imm_ptl.core.ClientWorldLoader;
import qouteall.imm_ptl.core.miscellaneous.IPVanillaCopy;
import qouteall.imm_ptl.core.portal.Portal;
import qouteall.imm_ptl.core.render.context_management.PortalRendering;
import qouteall.imm_ptl.core.render.context_management.RenderStates;
import qouteall.imm_ptl.core.render.context_management.WorldRenderInfo;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferByte;
import java.awt.image.Raster;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.stream.IntStream;

import static org.lwjgl.opengl.GL11.GL_BACK;
import static org.lwjgl.opengl.GL11.GL_COLOR_BUFFER_BIT;
import static org.lwjgl.opengl.GL11.GL_DEPTH_COMPONENT;
import static org.lwjgl.opengl.GL11.GL_FLOAT;
import static org.lwjgl.opengl.GL11.GL_FRONT;
import static org.lwjgl.opengl.GL11.GL_RED;
import static org.lwjgl.opengl.GL11.glCullFace;
import static org.lwjgl.opengl.GL11.glReadPixels;
import static org.lwjgl.opengl.GL13.GL_TEXTURE0;
import static org.lwjgl.opengl.GL13.glActiveTexture;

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
     * In MC 26.1, this replaces the old DrawFbInAreaShader approach.
     * We bind the framebuffer texture and render the portal mesh geometry,
     * sampling from the bound texture using screen-space coordinates via GL.
     */
    public static void drawPortalAreaWithFramebuffer(
        Portal portal,
        RenderTarget textureProvider,
        Matrix4f modelViewMatrix,
        Matrix4f projectionMatrix
    ) {
        GlStateManager._colorMask(true, true, true, true);
        GlStateManager._enableDepthTest();
        GlStateManager._depthMask(true);
        GlStateManager._viewport(0, 0, textureProvider.width, textureProvider.height);

        // Bind the framebuffer's color texture
        RenderSystem.setShaderTexture(0, textureProvider.getColorTextureId());

        // Set up matrices for the portal mesh rendering
        RenderSystem.getModelViewMatrix().set(modelViewMatrix);
        RenderSystem.getProjectionMatrix().set(projectionMatrix);


        ViewAreaRenderer.buildPortalViewAreaTrianglesBuffer(
            Vec3.ZERO,
            portal,
            CHelper.getCurrentCameraPos(),
            RenderStates.getPartialTick()
        );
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
        RenderSystem.getProjectionMatrix().set(identityMatrix);


        Tesselator tessellator = Tesselator.getInstance();
        BufferBuilder bufferBuilder = tessellator
            .begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);

        bufferBuilder.addVertex(1, -1, 0).setColor(r, g, b, a);
        bufferBuilder.addVertex(1, 1, 0).setColor(r, g, b, a);
        bufferBuilder.addVertex(-1, 1, 0).setColor(r, g, b, a);

        bufferBuilder.addVertex(-1, 1, 0).setColor(r, g, b, a);
        bufferBuilder.addVertex(-1, -1, 0).setColor(r, g, b, a);
        bufferBuilder.addVertex(1, -1, 0).setColor(r, g, b, a);

        BufferUploader.draw(bufferBuilder.build());
    }

    public static void testOneTriangle(int r, int g, int b, int a) {
        Matrix4f identityMatrix = new Matrix4f();
        identityMatrix.identity();

        RenderSystem.getModelViewMatrix().set(identityMatrix);
        RenderSystem.getProjectionMatrix().set(identityMatrix);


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

        BufferUploader.draw(bufferBuilder.build());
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

        int viewportWidth = textureProvider.viewWidth;
        int viewportHeight = textureProvider.viewHeight;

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
     * In MC 26.1, ShaderInstance and the old blit shader system are removed.
     * We use direct GL texture binding and simple quad rendering instead.
     */
    @IPVanillaCopy
    public static void drawFramebufferWithCoordinatesAndDimensions(
        RenderTarget textureProvider, boolean doUseAlphaBlend, boolean doEnableModifyAlpha,
        int x, int y, int viewportWidth, int viewportHeight
    ) {
        CHelper.checkGlError();

        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.viewport(x, textureProvider.viewHeight - viewportHeight - y, viewportWidth, viewportHeight);

        if (doUseAlphaBlend) {
            RenderSystem.enableBlend();
            RenderSystem.blendFuncSeparate(
                GlStateManager.SourceFactor.ONE,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                GlStateManager.SourceFactor.ZERO,
                GlStateManager.DestFactor.ONE
            );
        }
        else {
            RenderSystem.disableBlend();
        }

        if (doEnableModifyAlpha) {
            RenderSystem.colorMask(true, true, true, true);
        }
        else {
            RenderSystem.colorMask(true, true, true, false);
        }

        // Bind the framebuffer color texture and draw a full-screen quad
        RenderSystem.setShaderTexture(0, textureProvider.getColorTextureId());

        // Use the blit_screen approach: render a quad that covers the screen
        BufferBuilder bufferBuilder = Tesselator.getInstance().begin(
            VertexFormat.Mode.QUADS, DefaultVertexFormat.BLIT_SCREEN
        );
        bufferBuilder.addVertex(0.0f, 0.0f, 0.0f);
        bufferBuilder.addVertex(1.0f, 0.0f, 0.0f);
        bufferBuilder.addVertex(1.0f, 1.0f, 0.0f);
        bufferBuilder.addVertex(0.0f, 1.0f, 0.0f);
        BufferUploader.draw(bufferBuilder.buildOrThrow());

        RenderSystem.depthMask(true);
        RenderSystem.colorMask(true, true, true, true);

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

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

        ClientWorldLoader.WORLD_RENDERER_MAP.forEach((dim, worldRenderer) -> {
            if (client().level.dimension() != dim) {
                worldRenderer.getSectionRenderDispatcher().uploadAllPendingUploads();
            }
        });
    }

    public static void applyMirrorFaceCulling() {
        glCullFace(GL_FRONT);
    }

    public static void recoverFaceCulling() {
        glCullFace(GL_BACK);
    }

    public static void clearAlphaTo1(RenderTarget mcFrameBuffer) {
        mcFrameBuffer.bindWrite(true);
        RenderSystem.colorMask(false, false, false, true);
        RenderSystem.clearColor(0, 0, 0, 1.0f);
        RenderSystem.clear(GL_COLOR_BUFFER_BIT, true);
        RenderSystem.colorMask(true, true, true, true);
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
