package qouteall.imm_ptl.core.ducks;

import org.jetbrains.annotations.Nullable;

/**
 * Duck interface for shader clipping equation uniform access.
 * In MC 26.1, ShaderInstance and Uniform are removed from the core shader system.
 * This interface is retained for Iris/Sodium compatibility where shader instances
 * may still exist in their own shader pipeline.
 */
public interface IEShader {
    /**
     * Gets the clipping equation uniform, if available.
     * Returns null in MC 26.1 vanilla rendering since ShaderInstance is removed.
     * May return a value when Iris/Sodium shaders are active.
     */
    @Nullable
    default Object ip_getClippingEquationUniform() {
        return null;
    }
}
