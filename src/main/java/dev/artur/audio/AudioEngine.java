package dev.artur.audio;

import org.joml.Vector3f;
import org.lwjgl.openal.AL;
import org.lwjgl.openal.ALC;
import org.lwjgl.openal.ALCCapabilities;

import java.nio.IntBuffer;
import java.nio.ShortBuffer;
import java.util.ArrayList;
import java.util.List;

import static org.lwjgl.openal.AL10.AL_BUFFER;
import static org.lwjgl.openal.AL10.AL_FORMAT_MONO16;
import static org.lwjgl.openal.AL10.AL_GAIN;
import static org.lwjgl.openal.AL10.AL_ORIENTATION;
import static org.lwjgl.openal.AL10.AL_POSITION;
import static org.lwjgl.openal.AL10.AL_VELOCITY;
import static org.lwjgl.openal.AL10.alBufferData;
import static org.lwjgl.openal.AL10.alDeleteBuffers;
import static org.lwjgl.openal.AL10.alDeleteSources;
import static org.lwjgl.openal.AL10.alGenBuffers;
import static org.lwjgl.openal.AL10.alGenSources;
import static org.lwjgl.openal.AL10.alListener3f;
import static org.lwjgl.openal.AL10.alListenerfv;
import static org.lwjgl.openal.AL10.alSourcePlay;
import static org.lwjgl.openal.AL10.alSource3f;
import static org.lwjgl.openal.AL10.alSourcef;
import static org.lwjgl.openal.AL10.alSourcei;
import static org.lwjgl.openal.ALC10.ALC_DEFAULT_DEVICE_SPECIFIER;
import static org.lwjgl.openal.ALC10.alcCloseDevice;
import static org.lwjgl.openal.ALC10.alcCreateContext;
import static org.lwjgl.openal.ALC10.alcDestroyContext;
import static org.lwjgl.openal.ALC10.alcGetString;
import static org.lwjgl.openal.ALC10.alcMakeContextCurrent;
import static org.lwjgl.openal.ALC10.alcOpenDevice;
import static org.lwjgl.system.MemoryUtil.memAllocShort;
import static org.lwjgl.system.MemoryUtil.memFree;

/**
 * Spatial 3D OpenAL audio engine with procedural sound synthesis and graceful headless fallback.
 */
public final class AudioEngine {

    private long device;
    private long alContext;
    private boolean available;
    private final List<Integer> buffers = new ArrayList<>();
    private final List<Integer> sources = new ArrayList<>();

    public void init() {
        try {
            String defaultDevice = alcGetString(0, ALC_DEFAULT_DEVICE_SPECIFIER);
            device = alcOpenDevice(defaultDevice);
            if (device == 0L) {
                available = false;
                return;
            }
            alContext = alcCreateContext(device, (IntBuffer) null);
            if (alContext == 0L) {
                alcCloseDevice(device);
                available = false;
                return;
            }
            alcMakeContextCurrent(alContext);
            ALCCapabilities alcCaps = ALC.createCapabilities(device);
            AL.createCapabilities(alcCaps);
            available = true;
        } catch (Throwable ignored) {
            available = false;
        }
    }

    public boolean isAvailable() {
        return available;
    }

    public void setListener(Vector3f position, Vector3f forward, Vector3f up) {
        if (!available) {
            return;
        }
        alListener3f(AL_POSITION, position.x, position.y, position.z);
        alListener3f(AL_VELOCITY, 0.0f, 0.0f, 0.0f);
        float[] orientation = {
            forward.x, forward.y, forward.z,
            up.x, up.y, up.z
        };
        alListenerfv(AL_ORIENTATION, orientation);
    }

    public int createToneBuffer(float frequencyHz, float durationSec, float decayRate) {
        if (!available) {
            return 0;
        }
        int sampleRate = 44100;
        int sampleCount = Math.max(1, (int) (sampleRate * durationSec));
        ShortBuffer pcm = memAllocShort(sampleCount);
        try {
            for (int i = 0; i < sampleCount; i++) {
                float t = (float) i / sampleRate;
                float envelope = (float) Math.exp(-decayRate * t);
                float sample = (float) Math.sin(2.0 * Math.PI * frequencyHz * t) * envelope;
                pcm.put((short) (sample * Short.MAX_VALUE * 0.5f));
            }
            pcm.flip();
            int buffer = alGenBuffers();
            alBufferData(buffer, AL_FORMAT_MONO16, pcm, sampleRate);
            buffers.add(buffer);
            return buffer;
        } finally {
            memFree(pcm);
        }
    }

    public void playAt(int bufferId, Vector3f position, float gain) {
        if (!available || bufferId == 0) {
            return;
        }
        int source = alGenSources();
        sources.add(source);
        alSourcei(source, AL_BUFFER, bufferId);
        alSource3f(source, AL_POSITION, position.x, position.y, position.z);
        alSourcef(source, AL_GAIN, gain);
        alSourcePlay(source);
    }

    public void destroy() {
        if (!available) {
            return;
        }
        for (int source : sources) {
            alDeleteSources(source);
        }
        for (int buffer : buffers) {
            alDeleteBuffers(buffer);
        }
        sources.clear();
        buffers.clear();
        alcDestroyContext(alContext);
        alcCloseDevice(device);
        available = false;
    }
}
