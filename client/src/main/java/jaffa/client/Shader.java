package jaffa.client;

import static org.lwjgl.opengl.GL33C.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.joml.Matrix4f;

final class Shader {
    /** What the sky and the land have in common, so that far land fades into the very colour behind it. */
    private static final String SHARED = read("sky.glsl");
    private static String read(String name) {
        try (InputStream in = Shader.class.getResourceAsStream("/shaders/" + name)) { return new String(in.readAllBytes(), StandardCharsets.UTF_8); } catch (IOException e) { throw new UncheckedIOException(e); }
    }
    private final int program = glCreateProgram();
    private final Map<String, Integer> places = new HashMap<>();
    private final float[] m = new float[16];

    Shader(String vert, String frag) {
        int v = compile(GL_VERTEX_SHADER, vert), f = compile(GL_FRAGMENT_SHADER, frag);
        glAttachShader(program, v); glAttachShader(program, f); glLinkProgram(program);
        if (glGetProgrami(program, GL_LINK_STATUS) == 0) throw new IllegalStateException(vert + "+" + frag + ": " + glGetProgramInfoLog(program));
        glDeleteShader(v); glDeleteShader(f);
    }
    private static int compile(int type, String name) {
        int s = glCreateShader(type);
        glShaderSource(s, read(name).replace("#include sky.glsl", SHARED));
        glCompileShader(s);
        if (glGetShaderi(s, GL_COMPILE_STATUS) == 0) throw new IllegalStateException(name + ": " + glGetShaderInfoLog(s));
        return s;
    }
    private int at(String n) { return places.computeIfAbsent(n, k -> glGetUniformLocation(program, k)); }
    Shader use() { glUseProgram(program); return this; }
    Shader set(String n, float a) { glUniform1f(at(n), a); return this; }
    Shader set(String n, boolean a) { glUniform1i(at(n), a ? 1 : 0); return this; }
    Shader set(String n, float a, float b) { glUniform2f(at(n), a, b); return this; }
    Shader set(String n, float a, float b, float c) { glUniform3f(at(n), a, b, c); return this; }
    Shader set(String n, float a, float b, float c, float d) { glUniform4f(at(n), a, b, c, d); return this; }
    Shader set(String n, float[] rgb) { return set(n, rgb[0], rgb[1], rgb[2]); }
    Shader set(String n, Matrix4f v) { glUniformMatrix4fv(at(n), false, v.get(m)); return this; }
    Shader set(String n, org.joml.Matrix3f v) { glUniformMatrix3fv(at(n), false, v.get(new float[9])); return this; }
}
