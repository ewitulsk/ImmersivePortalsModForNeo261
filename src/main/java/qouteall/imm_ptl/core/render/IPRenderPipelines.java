package qouteall.imm_ptl.core.render;

/**
 * In MC 26.1, core shader JSON files are removed and replaced with the RenderPipeline system.
 * The mod's custom shaders (portal_area, portal_draw_fb_in_area, blit_screen_noblend,
 * clear_iris_gbuffer) have been converted to use direct GL state management and
 * standard RenderType/RenderSystem APIs instead of custom ShaderInstance objects.
 *
 * The old shaders' functionality is now handled as follows:
 *
 * - blit_screen_noblend: Blits a framebuffer texture to screen without alpha blending.
 *   Now handled by MyRenderHelper.drawFramebufferWithCoordinatesAndDimensions()
 *   using direct RenderSystem calls with blend disabled.
 *
 * - portal_area: Renders the portal area mesh with position+color using model/projection matrices.
 *   Now handled by ViewAreaRenderer using direct RenderSystem matrix setup.
 *
 * - portal_draw_fb_in_area: Draws framebuffer content within the portal area mesh shape.
 *   Now handled by MyRenderHelper.drawPortalAreaWithFramebuffer() using
 *   direct texture binding and matrix setup.
 *
 * - clear_iris_gbuffer: Clears Iris G-buffer attachments with a uniform color.
 *   This is specific to Iris integration and is handled by IrisInterface.
 */
public class IPRenderPipelines {
    // Marker class. All rendering functionality has been moved to use direct
    // RenderSystem/GL state management in the respective rendering classes.
    // See MyRenderHelper, ViewAreaRenderer, and FrontClipping.
}
