package qouteall.imm_ptl.core.render;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import qouteall.imm_ptl.core.CHelper;
import qouteall.imm_ptl.core.compat.iris_compatibility.IrisInterface;
import qouteall.imm_ptl.core.portal.Portal;
import qouteall.imm_ptl.core.portal.nether_portal.BreakablePortalEntity;
import qouteall.imm_ptl.core.render.context_management.RenderStates;

//@OnlyIn(Dist.CLIENT)
public class OverlayRendering {

    public static boolean shouldRenderOverlay(Portal portal) {
        if (portal instanceof BreakablePortalEntity breakablePortalEntity) {
            if (breakablePortalEntity.getActualOverlay() != null) {
                return breakablePortalEntity.isInFrontOfPortal(CHelper.getCurrentCameraPos());
            }
        }
        return false;
    }
    
    private static boolean shaderOverlayWarned = false;
    
    public static void onRenderPortalEntity(
        Portal portal,
        PoseStack matrixStack,
        MultiBufferSource vertexConsumerProvider
    ) {
        if (IrisInterface.invoker.isShaders()) {
            if (!shaderOverlayWarned) {
                shaderOverlayWarned = true;
                CHelper.printChat("[Immersive Portals] Portal overlay cannot be rendered with shaders");
            }

            return;
        }
        
        if (portal instanceof BreakablePortalEntity) {
            renderBreakablePortalOverlay(
                ((BreakablePortalEntity) portal),
                RenderStates.getPartialTick(),
                matrixStack,
                vertexConsumerProvider
            );
        }
    }
    
    /**
     * Renders a semi-transparent colored overlay on breakable portals.
     * In MC 26.1, the old BlockRenderDispatcher/ResolvedModel/BakedQuad API is removed.
     * Instead of rendering the full block model, we render a simple colored quad
     * that matches the overlay block's map color, with the configured opacity.
     * This provides a visual indication of the portal overlay without depending
     * on the removed block model rendering APIs.
     *
     * {@link net.minecraft.client.renderer.entity.FallingBlockRenderer}
     */
    private static void renderBreakablePortalOverlay(
        BreakablePortalEntity portal,
        float partialTick,
        PoseStack matrixStack,
        MultiBufferSource vertexConsumerProvider
    ) {
        BreakablePortalEntity.OverlayInfo overlayInfo = portal.getActualOverlay();
        if (overlayInfo == null) {
            return;
        }

        BlockState overlayBlock = overlayInfo.blockState();
        float opacity = (float) overlayInfo.opacity();
        double offset = overlayInfo.offset();

        if (opacity <= 0.001f) {
            return;
        }

        // Derive color from the overlay block's map color
        int mapColor = overlayBlock.getMapColor(
            Minecraft.getInstance().level, BlockPos.ZERO
        ).col;
        float r = ((mapColor >> 16) & 0xFF) / 255.0f;
        float g = ((mapColor >> 8) & 0xFF) / 255.0f;
        float b = (mapColor & 0xFF) / 255.0f;
        float a = opacity;

        // Render a colored mesh covering the portal face, offset slightly
        // along the portal's normal direction.
        Vec3 cameraPos = CHelper.getCurrentCameraPos();
        Vec3 portalOrigin = portal.getOriginPos().subtract(cameraPos);
        Vec3 normal = portal.getNormal();

        // Apply the overlay offset along the normal to push overlay in front of portal
        Vec3 offsetOrigin = portalOrigin.add(normal.scale(offset));

        // Render triangles matching the portal's view area shape using the same
        // pattern as ViewAreaRenderer.
        Tesselator tessellator = Tesselator.getInstance();
        BufferBuilder bufferBuilder = tessellator
            .begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);

        portal.renderViewAreaMesh(
            offsetOrigin,
            (p0x, p0y, p0z, p1x, p1y, p1z, p2x, p2y, p2z) -> {
                bufferBuilder
                    .addVertex((float) p0x, (float) p0y, (float) p0z)
                    .setColor(r, g, b, a);
                bufferBuilder
                    .addVertex((float) p1x, (float) p1y, (float) p1z)
                    .setColor(r, g, b, a);
                bufferBuilder
                    .addVertex((float) p2x, (float) p2y, (float) p2z)
                    .setColor(r, g, b, a);
            }
        );
    }
}
