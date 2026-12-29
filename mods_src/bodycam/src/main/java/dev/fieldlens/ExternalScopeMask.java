package dev.fieldlens;

import org.lwjgl.opengl.GL33C;

public final class ExternalScopeMask implements AutoCloseable {
    private final boolean enabled = GL33C.glIsEnabled(2960);
    private final int frontFunc = GL33C.glGetInteger(2962);
    private final int frontRef = GL33C.glGetInteger(2967);
    private final int frontValue = GL33C.glGetInteger(2963);
    private final int frontWrite = GL33C.glGetInteger(2968);
    private final int backFunc = GL33C.glGetInteger(34816);
    private final int backRef = GL33C.glGetInteger(36003);
    private final int backValue = GL33C.glGetInteger(36004);
    private final int backWrite = GL33C.glGetInteger(36005);

    public static boolean valid(int reference) {
        return reference > 0 && reference < 255;
    }

    public static int currentReference() {
        if (GL33C.glIsEnabled(2960) && GL33C.glGetInteger(2962) == 514 && GL33C.glGetInteger(34816) == 514) {
            int front = GL33C.glGetInteger(2967) & GL33C.glGetInteger(2963);
            int back = GL33C.glGetInteger(36003) & GL33C.glGetInteger(36004);
            return front == back && valid(front) ? front : 0;
        } else {
            return 0;
        }
    }

    public ExternalScopeMask(int reference) {
        if (!valid(reference)) {
            throw new IllegalArgumentException("Invalid scope stencil");
        } else {
            GL33C.glEnable(2960);
            GL33C.glStencilFunc(514, reference, 255);
            GL33C.glStencilMask(0);
        }
    }

    @Override
    public void close() {
        GL33C.glStencilFuncSeparate(1028, this.frontFunc, this.frontRef, this.frontValue);
        GL33C.glStencilMaskSeparate(1028, this.frontWrite);
        GL33C.glStencilFuncSeparate(1029, this.backFunc, this.backRef, this.backValue);
        GL33C.glStencilMaskSeparate(1029, this.backWrite);
        if (!this.enabled) {
            GL33C.glDisable(2960);
        }
    }
}
