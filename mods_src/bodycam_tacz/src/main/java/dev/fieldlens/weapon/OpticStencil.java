package dev.fieldlens.weapon;

import org.lwjgl.opengl.GL33C;

public final class OpticStencil implements AutoCloseable {
    private final int frontMask = GL33C.glGetInteger(2968);
    private final int backMask = GL33C.glGetInteger(36005);

    public static boolean apertureActive() {
        if (GL33C.glIsEnabled(2960) && GL33C.glGetInteger(2962) == 514 && GL33C.glGetInteger(34816) == 514) {
            int front = GL33C.glGetInteger(2967) & GL33C.glGetInteger(2963);
            int back = GL33C.glGetInteger(36003) & GL33C.glGetInteger(36004);
            return front != 0 && front == back;
        } else {
            return false;
        }
    }

    public OpticStencil() {
        GL33C.glStencilMaskSeparate(1028, 0);
        GL33C.glStencilMaskSeparate(1029, 0);
    }

    @Override
    public void close() {
        GL33C.glStencilMaskSeparate(1028, this.frontMask);
        GL33C.glStencilMaskSeparate(1029, this.backMask);
    }
}
