package qouteall.imm_ptl.core.mixin.client.render.shader;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import qouteall.imm_ptl.core.render.FrontClipping;

/**
 * After a shader program is bound via glUseProgram, set the
 * iportal_ClippingEquation uniform if front clipping is active.
 */
@Mixin(targets = "com.mojang.blaze3d.opengl.GlCommandEncoder")
public class MixinGlCommandEncoder_ClipUniform {

    /**
     * Redirect the _glUseProgram call in trySetup() so we can set our
     * custom uniform immediately after the program is bound.
     */
    @Redirect(
        method = "trySetup",
        at = @At(
            value = "INVOKE",
            target = "Lcom/mojang/blaze3d/opengl/GlStateManager;_glUseProgram(I)V"
        )
    )
    private void redirectUseProgram(int programId) {
        com.mojang.blaze3d.opengl.GlStateManager._glUseProgram(programId);

        if (programId == 0) return;

        int loc = GL20.glGetUniformLocation(programId, "iportal_ClippingEquation");
        if (loc == -1) return; // shader doesn't have the uniform

        if (FrontClipping.isClippingEnabled) {
            double[] eq = FrontClipping.getActiveClipPlaneEquationBeforeModelView();
            if (eq != null) {
                GL20.glUniform4f(loc, (float) eq[0], (float) eq[1], (float) eq[2], (float) eq[3]);
                return;
            }
        }

        // When clipping is disabled: (0,0,0,1) → gl_ClipDistance[0] = 1 > 0 → all pass
        GL20.glUniform4f(loc, 0f, 0f, 0f, 1f);
    }
}
