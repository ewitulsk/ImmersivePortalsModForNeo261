package qouteall.imm_ptl.core.render;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderPipeline;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.Identifier;
import qouteall.imm_ptl.core.McHelper;

/**
 * Defines RenderPipeline instances that replace the old core shader JSON files.
 * In MC 26.1, core shader JSONs are removed and replaced with in-code RenderPipeline definitions.
 *
 * The old shaders were:
 * - blit_screen_noblend: Blits a framebuffer texture to screen without alpha blending,
 *   forcing alpha to 1.0. Used for drawing portal framebuffer content.
 * - portal_area: Renders the portal area mesh with position+color, using model/projection matrices.
 *   Used for stencil marking and depth operations.
 * - portal_draw_fb_in_area: Renders framebuffer content within the portal area mesh shape,
 *   sampling from the framebuffer texture using screen-space coordinates.
 * - clear_iris_gbuffer: Clears Iris G-buffer attachments with a uniform color.
 *
 * Since the new RenderPipeline system handles shader compilation and state internally,
 * these pipelines are defined as RenderType instances that can be used with BufferUploader.
 */
public class IPRenderPipelines {

    /**
     * RenderType for the portal area mesh.
     * Uses POSITION_COLOR format with model/projection matrix transforms.
     * This is equivalent to the old portal_area shader.
     */
    public static final RenderType PORTAL_AREA = RenderType.create(
        "immersive_portals_portal_area",
        DefaultVertexFormat.POSITION_COLOR,
        VertexFormat.Mode.TRIANGLES,
        1536,
        false, false,
        RenderType.CompositeState.builder()
            .setShaderState(RenderType.POSITION_COLOR_SHADER)
            .setDepthTestState(RenderType.LEQUAL_DEPTH_TEST)
            .setWriteMaskState(RenderType.COLOR_DEPTH_WRITE)
            .setCullState(RenderType.CULL)
            .createCompositeState(false)
    );

    /**
     * RenderType for drawing a framebuffer's content as a screen-filling quad without blending.
     * This is equivalent to the old blit_screen_noblend shader.
     * The alpha value is forced to 1.0.
     */
    public static final RenderType BLIT_SCREEN_NOBLEND = RenderType.create(
        "immersive_portals_blit_screen_noblend",
        DefaultVertexFormat.BLIT_SCREEN,
        VertexFormat.Mode.QUADS,
        256,
        false, false,
        RenderType.CompositeState.builder()
            .setShaderState(RenderType.BLIT_SCREEN_SHADER)
            .setDepthTestState(RenderType.NO_DEPTH_TEST)
            .setWriteMaskState(RenderType.COLOR_WRITE)
            .createCompositeState(false)
    );

    /**
     * RenderType for rendering the screen triangle with position+color.
     * Used for clearing depth, stencil operations, and fog color rendering.
     */
    public static final RenderType SCREEN_TRIANGLE = RenderType.create(
        "immersive_portals_screen_triangle",
        DefaultVertexFormat.POSITION_COLOR,
        VertexFormat.Mode.TRIANGLES,
        256,
        false, false,
        RenderType.CompositeState.builder()
            .setShaderState(RenderType.POSITION_COLOR_SHADER)
            .setDepthTestState(RenderType.NO_DEPTH_TEST)
            .setWriteMaskState(RenderType.COLOR_DEPTH_WRITE)
            .createCompositeState(false)
    );
}
