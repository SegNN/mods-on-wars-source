package dev.fieldlens.weapon;

import org.lwjgl.opengl.GL33C;

public final class ShaderProgram {
    private ShaderProgram() {
    }

    public static int link(String vertex, String fragment) {
        int v = 0;
        int f = 0;
        int p = 0;
        boolean linked = false;

        int var6;
        try {
            v = compile(35633, vertex);
            f = compile(35632, fragment);
            p = GL33C.glCreateProgram();
            GL33C.glAttachShader(p, v);
            GL33C.glAttachShader(p, f);
            GL33C.glLinkProgram(p);
            if (GL33C.glGetProgrami(p, 35714) == 0) {
                throw new IllegalStateException(GL33C.glGetProgramInfoLog(p));
            }

            GL33C.glDetachShader(p, v);
            GL33C.glDetachShader(p, f);
            linked = true;
            var6 = p;
        } finally {
            if (v != 0) {
                GL33C.glDeleteShader(v);
            }

            if (f != 0) {
                GL33C.glDeleteShader(f);
            }

            if (!linked && p != 0) {
                GL33C.glDeleteProgram(p);
            }
        }

        return var6;
    }

    private static int compile(int type, String source) {
        int shader = GL33C.glCreateShader(type);
        boolean compiled = false;

        int var4;
        try {
            GL33C.glShaderSource(shader, source);
            GL33C.glCompileShader(shader);
            if (GL33C.glGetShaderi(shader, 35713) == 0) {
                throw new IllegalStateException(GL33C.glGetShaderInfoLog(shader));
            }

            compiled = true;
            var4 = shader;
        } finally {
            if (!compiled) {
                GL33C.glDeleteShader(shader);
            }
        }

        return var4;
    }
}
