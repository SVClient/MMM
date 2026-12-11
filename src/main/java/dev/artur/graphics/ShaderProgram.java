package dev.artur.graphics;

import org.joml.Matrix4f;
import org.joml.Vector2f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryStack;

import java.io.IOException;
import java.io.InputStream;
import java.nio.FloatBuffer;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import static org.lwjgl.opengl.GL20.GL_COMPILE_STATUS;
import static org.lwjgl.opengl.GL20.GL_FRAGMENT_SHADER;
import static org.lwjgl.opengl.GL20.GL_LINK_STATUS;
import static org.lwjgl.opengl.GL20.GL_VALIDATE_STATUS;
import static org.lwjgl.opengl.GL20.GL_VERTEX_SHADER;
import static org.lwjgl.opengl.GL20.glAttachShader;
import static org.lwjgl.opengl.GL20.glCompileShader;
import static org.lwjgl.opengl.GL20.glCreateProgram;
import static org.lwjgl.opengl.GL20.glCreateShader;
import static org.lwjgl.opengl.GL20.glDeleteProgram;
import static org.lwjgl.opengl.GL20.glDeleteShader;
import static org.lwjgl.opengl.GL20.glDetachShader;
import static org.lwjgl.opengl.GL20.glGetProgramInfoLog;
import static org.lwjgl.opengl.GL20.glGetProgrami;
import static org.lwjgl.opengl.GL20.glGetShaderInfoLog;
import static org.lwjgl.opengl.GL20.glGetShaderi;
import static org.lwjgl.opengl.GL20.glGetUniformLocation;
import static org.lwjgl.opengl.GL20.glLinkProgram;
import static org.lwjgl.opengl.GL20.glShaderSource;
import static org.lwjgl.opengl.GL20.glUniform1f;
import static org.lwjgl.opengl.GL20.glUniform1i;
import static org.lwjgl.opengl.GL20.glUniform2f;
import static org.lwjgl.opengl.GL20.glUniform3f;
import static org.lwjgl.opengl.GL20.glUniform4f;
import static org.lwjgl.opengl.GL20.glUniformMatrix4fv;
import static org.lwjgl.opengl.GL20.glUseProgram;
import static org.lwjgl.opengl.GL20.glValidateProgram;

/**
 * Encapsulates an OpenGL shader program with GLSL compilation/linking diagnostics
 * and a uniform location cache.
 */
public class ShaderProgram {

    private final int programId;
    private final Map<String, Integer> uniformCache = new HashMap<>();

    public static ShaderProgram fromResources(String vertexPath, String fragmentPath) {
        return new ShaderProgram(readResource(vertexPath), readResource(fragmentPath));
    }

    private static String readResource(String path) {
        ClassLoader loader = ShaderProgram.class.getClassLoader();
        try (InputStream stream = loader.getResourceAsStream(path)) {
            if (stream == null) {
                throw new RuntimeException("Shader resource not found: " + path);
            }
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new RuntimeException("Failed to read shader resource: " + path, e);
        }
    }

    public ShaderProgram(String vertexSource, String fragmentSource) {
        int vertexId = compileShader(GL_VERTEX_SHADER, vertexSource, "VERTEX");
        int fragmentId = compileShader(GL_FRAGMENT_SHADER, fragmentSource, "FRAGMENT");

        programId = glCreateProgram();
        if (programId == 0) {
            glDeleteShader(vertexId);
            glDeleteShader(fragmentId);
            throw new RuntimeException("Could not create OpenGL shader program");
        }

        glAttachShader(programId, vertexId);
        glAttachShader(programId, fragmentId);
        glLinkProgram(programId);

        if (glGetProgrami(programId, GL_LINK_STATUS) == 0) {
            String log = glGetProgramInfoLog(programId);
            glDeleteShader(vertexId);
            glDeleteShader(fragmentId);
            glDeleteProgram(programId);
            throw new RuntimeException("Error linking shader program:\n" + log);
        }

        glDetachShader(programId, vertexId);
        glDetachShader(programId, fragmentId);
        glDeleteShader(vertexId);
        glDeleteShader(fragmentId);

        glValidateProgram(programId);
        if (glGetProgrami(programId, GL_VALIDATE_STATUS) == 0) {
            System.err.println("Shader validation warning: " + glGetProgramInfoLog(programId));
        }
    }

    private static int compileShader(int type, String source, String label) {
        int shaderId = glCreateShader(type);
        if (shaderId == 0) {
            throw new RuntimeException("Failed to create shader of type " + label);
        }
        glShaderSource(shaderId, source);
        glCompileShader(shaderId);
        if (glGetShaderi(shaderId, GL_COMPILE_STATUS) == 0) {
            String log = glGetShaderInfoLog(shaderId);
            glDeleteShader(shaderId);
            throw new RuntimeException("Error compiling " + label + " shader:\n" + log);
        }
        return shaderId;
    }

    public void bind() {
        glUseProgram(programId);
    }

    public void unbind() {
        glUseProgram(0);
    }

    private int getUniformLocation(String name) {
        Integer cached = uniformCache.get(name);
        if (cached != null) {
            return cached;
        }
        int location = glGetUniformLocation(programId, name);
        uniformCache.put(name, location);
        return location;
    }

    public void setUniform(String name, int value) {
        int loc = getUniformLocation(name);
        if (loc >= 0) {
            glUniform1i(loc, value);
        }
    }

    public void setUniform(String name, float value) {
        int loc = getUniformLocation(name);
        if (loc >= 0) {
            glUniform1f(loc, value);
        }
    }

    public void setUniform(String name, boolean value) {
        setUniform(name, value ? 1 : 0);
    }

    public void setUniform(String name, Vector2f value) {
        int loc = getUniformLocation(name);
        if (loc >= 0) {
            glUniform2f(loc, value.x, value.y);
        }
    }

    public void setUniform(String name, Vector3f value) {
        int loc = getUniformLocation(name);
        if (loc >= 0) {
            glUniform3f(loc, value.x, value.y, value.z);
        }
    }

    public void setUniform(String name, Vector4f value) {
        int loc = getUniformLocation(name);
        if (loc >= 0) {
            glUniform4f(loc, value.x, value.y, value.z, value.w);
        }
    }

    public void setUniform(String name, Matrix4f value) {
        int loc = getUniformLocation(name);
        if (loc >= 0) {
            try (MemoryStack stack = MemoryStack.stackPush()) {
                FloatBuffer fb = stack.mallocFloat(16);
                value.get(fb);
                glUniformMatrix4fv(loc, false, fb);
            }
        }
    }

    public int getProgramId() {
        return programId;
    }

    public void destroy() {
        unbind();
        if (programId != 0) {
            glDeleteProgram(programId);
        }
        uniformCache.clear();
    }
}
