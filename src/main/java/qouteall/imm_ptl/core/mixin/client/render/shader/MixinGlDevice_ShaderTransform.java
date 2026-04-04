package qouteall.imm_ptl.core.mixin.client.render.shader;

import com.mojang.blaze3d.opengl.GlStateManager;
import com.mojang.blaze3d.shaders.ShaderType;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import qouteall.imm_ptl.core.render.ShaderCodeTransformation;

/**
 * Intercepts shader compilation in GlDevice to inject gl_ClipDistance[0]
 * computation into vertex shaders for portal front clipping.
 */
@Mixin(targets = "com.mojang.blaze3d.opengl.GlDevice")
public class MixinGlDevice_ShaderTransform {

    /**
     * Redirect the glShaderSource() call to transform the GLSL source first.
     * The compileShader method calls:
     *   GlStateManager.glShaderSource(shaderId, sourceWithDefines);
     *
     * We intercept this, apply ShaderCodeTransformation, then call glShaderSource
     * with the transformed source.
     *
     * To get the shader ID and type, we use the shaderId parameter to look up
     * the shader type from GL, and parse the source for hints.
     */
    @Redirect(
        method = "compileShader",
        at = @At(
            value = "INVOKE",
            target = "Lcom/mojang/blaze3d/opengl/GlStateManager;glShaderSource(ILjava/lang/String;)V"
        )
    )
    private void redirectShaderSource(int shaderId, String source) {
        int shaderType = GlStateManager.glGetShaderi(shaderId, org.lwjgl.opengl.GL20.GL_SHADER_TYPE);
        boolean isVertex = (shaderType == org.lwjgl.opengl.GL20.GL_VERTEX_SHADER);

        if (isVertex) {
            // Identify the shader type by its content to apply the correct
            // transformation config. Each shader type uses unique variables.
            String shaderName = identifyShader(source);
            if (shaderName != null) {
                String transformed = ShaderCodeTransformation.transform(
                    ShaderCodeTransformation.ShaderType.vs, shaderName, source
                );
                if (!transformed.equals(source)) {
                    GlStateManager.glShaderSource(shaderId, transformed);
                    return;
                }
            }
        }
        GlStateManager.glShaderSource(shaderId, source);
    }

    /**
     * Identify which shader config to use based on unique content markers.
     * Returns the shader name for the transformation config, or null if unknown.
     * Only matches shaders that have "in vec3 Position" as an input attribute,
     * since the clipping injection uses Position.
     */
    private static String identifyShader(String source) {
        // Only transform shaders that have Position as a vertex input
        if (!source.contains("in vec3 Position")) {
            return null;
        }
        // Terrain shader: uses ChunkPosition (from chunksection.glsl)
        if (source.contains("ChunkPosition")) {
            return "core/terrain";
        }
        // Entity shader: uses Light0_Direction (from light.glsl)
        if (source.contains("Light0_Direction")) {
            return "core/entity";
        }
        // Block shader: uses ModelOffset but NOT for clouds (clouds don't have "in vec3 Position")
        if (source.contains("ModelOffset")) {
            return "core/block";
        }
        // Particle shader: has UV1 attribute (overlay coords)
        if (source.contains("in ivec2 UV1") && !source.contains("Normal")) {
            return "core/particle";
        }
        // position_color: just Position and Color, no UVs or normals
        if (source.contains("in vec4 Color") && !source.contains("UV0") && !source.contains("Normal")) {
            return "core/position_color";
        }
        return null;
    }
}
