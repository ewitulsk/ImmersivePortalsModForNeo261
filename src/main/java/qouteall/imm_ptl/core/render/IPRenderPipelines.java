package qouteall.imm_ptl.core.render;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;

import java.util.Optional;

/**
 * Custom render pipelines for Immersive Portals.
 * In MC 26.1, the old shader JSON system is replaced with the RenderPipeline system.
 */
public class IPRenderPipelines {

    /**
     * Pipeline for rendering portal area mesh with POSITION_COLOR in TRIANGLES mode.
     * Uses translucent blending and depth testing (write enabled).
     * This replaces the old "portal_area" shader.
     */
    public static final RenderPipeline PORTAL_AREA = RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
        .withLocation("immersive_portals/pipeline/portal_area")
        .withVertexShader("core/position_color")
        .withFragmentShader("core/position_color")
        .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.TRIANGLES)
        .withDepthStencilState(DepthStencilState.DEFAULT)
        .withCull(true)
        .build();

    /**
     * Same as PORTAL_AREA but with no culling for rendering from both sides.
     */
    public static final RenderPipeline PORTAL_AREA_NO_CULL = RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
        .withLocation("immersive_portals/pipeline/portal_area_no_cull")
        .withVertexShader("core/position_color")
        .withFragmentShader("core/position_color")
        .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.TRIANGLES)
        .withDepthStencilState(DepthStencilState.DEFAULT)
        .withCull(false)
        .build();

    /**
     * Pipeline for screen-filling triangles with POSITION_COLOR.
     * Used by renderScreenTriangle for clearing/filling the screen with a color.
     * No depth testing, no culling.
     */
    public static final RenderPipeline SCREEN_TRIANGLE = RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET)
        .withLocation("immersive_portals/pipeline/screen_triangle")
        .withVertexShader("core/position_color")
        .withFragmentShader("core/position_color")
        .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.TRIANGLES)
        .withCull(false)
        .build();

    /**
     * Pipeline for compositing a rendered portal framebuffer onto the portal mesh.
     * The fragment shader samples the bound framebuffer texture by screen
     * position, so the portal behaves like a window instead of a textured quad.
     *
     * Uses DEFAULT depth test (LEQUAL + writeDepth) so blocks placed in front
     * of the portal occlude the composite. The portal mesh vertices are offset
     * slightly behind the portal surface to prevent z-fighting with the frame.
     */
    public static final RenderPipeline PORTAL_AREA_TEXTURED = RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET)
        .withLocation("immersive_portals/pipeline/portal_area_textured")
        .withVertexShader(Identifier.parse("immersive_portals:core/portal_draw_fb_in_area"))
        .withFragmentShader(Identifier.parse("immersive_portals:core/portal_draw_fb_in_area"))
        .withSampler("Sampler0")
        .withVertexFormat(DefaultVertexFormat.POSITION, VertexFormat.Mode.TRIANGLES)
        .withDepthStencilState(DepthStencilState.DEFAULT)
        .withCull(false)
        .build();

    /**
     * Pipeline for portal area rendering with depth test but NO depth write.
     * Used by the occlusion query so it tests visibility against terrain depth
     * without contaminating the depth buffer (which would prevent the composite's
     * depth test from working against blocks placed in front of the portal).
     */
    public static final RenderPipeline PORTAL_AREA_DEPTH_TEST_ONLY = RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
        .withLocation("immersive_portals/pipeline/portal_area_depth_test_only")
        .withVertexShader("core/position_color")
        .withFragmentShader("core/position_color")
        .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.TRIANGLES)
        .withDepthStencilState(new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, false))
        .withCull(true)
        .build();

    /**
     * RenderType for portal area mesh rendering (with depth write).
     */
    public static final RenderType PORTAL_AREA_RENDER_TYPE = RenderType.create(
        "imm_ptl_portal_area",
        RenderSetup.builder(PORTAL_AREA).createRenderSetup()
    );

    /**
     * RenderType for portal visibility testing — depth test only, no depth write.
     */
    public static final RenderType PORTAL_AREA_QUERY_RENDER_TYPE = RenderType.create(
        "imm_ptl_portal_area_query",
        RenderSetup.builder(PORTAL_AREA_DEPTH_TEST_ONLY).createRenderSetup()
    );

    /**
     * RenderType for screen triangle rendering (no depth, no cull).
     */
    public static final RenderType SCREEN_TRIANGLE_RENDER_TYPE = RenderType.create(
        "imm_ptl_screen_triangle",
        RenderSetup.builder(SCREEN_TRIANGLE).createRenderSetup()
    );
}
