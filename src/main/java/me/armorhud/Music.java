package me.armorhud;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.ShortBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.BufferUtils;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.AL11;
import org.lwjgl.stb.STBVorbis;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.libc.LibCStdlib;

/** Плеер своих треков (.ogg и .wav) из папки config/lumen/music. */
public class Music {
    public static int volume = 60;
    public static boolean shuffle = false;
    public static final List<Path> TRACKS = new ArrayList<>();
    public static Path current;
    public static String error = "";

    private static int source, buffer;
    private static boolean paused;
    private static float length;
    private static int request; // чтобы старая загрузка не перебила новую

    public static Path folder() {
        return FabricLoader.getInstance().getConfigDir().resolve("lumen").resolve("music");
    }

    public static void scan() {
        TRACKS.clear();
        try {
            Files.createDirectories(folder());
            try (Stream<Path> files = Files.walk(folder(), 3)) {
                files.filter(p -> {
                    String n = p.getFileName().toString().toLowerCase();
                    return Files.isRegularFile(p) && (n.endsWith(".ogg") || n.endsWith(".wav"));
                }).sorted().forEach(TRACKS::add);
            }
        } catch (IOException e) {
            error = "Не открывается папка с музыкой";
        }
    }

    public static String name(Path track) {
        String n = track.getFileName().toString();
        return n.substring(0, n.lastIndexOf('.'));
    }

    private record Sound(ShortBuffer data, int channels, int rate, boolean fromStb) {}

    public static void play(Path track) {
        stop();
        current = track;
        error = "";
        int mine = ++request;
        Thread loader = new Thread(() -> {
            try {
                Sound sound = load(track);
                MinecraftClient.getInstance().execute(() -> start(sound, mine));
            } catch (Exception e) {
                MinecraftClient.getInstance().execute(() -> {
                    if (mine == request) {
                        error = "Не получилось прочитать файл";
                        current = null;
                    }
                });
            }
        }, "lumen-music");
        loader.setDaemon(true);
        loader.start();
    }

    private static Sound load(Path track) throws Exception {
        if (track.toString().toLowerCase().endsWith(".wav")) {
            try (AudioInputStream in = AudioSystem.getAudioInputStream(track.toFile())) {
                AudioFormat f = in.getFormat();
                AudioFormat pcm = new AudioFormat(f.getSampleRate(), 16, Math.min(2, f.getChannels()), true, false);
                byte[] bytes = AudioSystem.getAudioInputStream(pcm, in).readAllBytes();
                ShortBuffer data = BufferUtils.createShortBuffer(bytes.length / 2);
                for (int i = 0; i + 1 < bytes.length; i += 2) {
                    data.put((short) ((bytes[i] & 255) | bytes[i + 1] << 8));
                }
                data.flip();
                return new Sound(data, pcm.getChannels(), (int) f.getSampleRate(), false);
            }
        }
        // Файл читаем через Java: так работают и русские названия.
        byte[] bytes = Files.readAllBytes(track);
        ByteBuffer file = BufferUtils.createByteBuffer(bytes.length);
        file.put(bytes).flip();
        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer channels = stack.mallocInt(1), rate = stack.mallocInt(1);
            ShortBuffer data = STBVorbis.stb_vorbis_decode_memory(file, channels, rate);
            if (data == null) {
                throw new IOException("not vorbis");
            }
            return new Sound(data, channels.get(0), rate.get(0), true);
        }
    }

    private static void start(Sound sound, int mine) {
        if (mine == request) {
            buffer = AL10.alGenBuffers();
            AL10.alBufferData(buffer, sound.channels() == 1 ? AL10.AL_FORMAT_MONO16 : AL10.AL_FORMAT_STEREO16,
                sound.data(), sound.rate());
            length = sound.data().limit() / (float) (sound.channels() * sound.rate());
            source = AL10.alGenSources();
            AL10.alSourcei(source, AL10.AL_BUFFER, buffer);
            AL10.alSourcei(source, AL10.AL_SOURCE_RELATIVE, AL10.AL_TRUE);
            AL10.alSourcef(source, AL10.AL_GAIN, volume / 100f);
            AL10.alSourcePlay(source);
            paused = false;
        }
        if (sound.fromStb()) {
            LibCStdlib.free(sound.data());
        }
    }

    private static boolean alive() {
        return source != 0 && AL10.alIsSource(source);
    }

    public static void stop() {
        request++;
        if (alive()) {
            AL10.alSourceStop(source);
            AL10.alDeleteSources(source);
            AL10.alDeleteBuffers(buffer);
        }
        source = 0;
        current = null;
    }

    public static void toggle() {
        if (!alive()) {
            return;
        }
        paused = !paused;
        if (paused) {
            AL10.alSourcePause(source);
        } else {
            AL10.alSourcePlay(source);
        }
    }

    public static boolean paused() {
        return paused;
    }

    public static void skip(int direction) {
        if (TRACKS.isEmpty()) {
            return;
        }
        int at = TRACKS.indexOf(current);
        int next = shuffle ? (int) (Math.random() * TRACKS.size())
            : Math.floorMod(at + direction, TRACKS.size());
        play(TRACKS.get(next));
    }

    /** Доля проигранного, 0..1. */
    public static float progress() {
        return alive() && length > 0 ? AL10.alGetSourcef(source, AL11.AL_SEC_OFFSET) / length : 0f;
    }

    public static void tick() {
        if (source == 0) {
            return;
        }
        if (!alive()) { // игра перезапустила звуковую систему
            source = 0;
            current = null;
            return;
        }
        AL10.alSourcef(source, AL10.AL_GAIN, volume / 100f);
        if (!paused && AL10.alGetSourcei(source, AL10.AL_SOURCE_STATE) == AL10.AL_STOPPED) {
            skip(1);
        }
    }

    /** Маленькая стеклянная карточка «сейчас играет» внизу слева. */
    public static void drawHud(net.minecraft.client.gui.DrawContext c) {
        if (current == null) {
            return;
        }
        var text = MinecraftClient.getInstance().textRenderer;
        int y = c.getScaledWindowHeight() - 62;
        Ui.panel(c, 4, y, 130, 26, 8, Theme.rgb(), 0.1f);
        c.drawTextWithShadow(text, text.trimToWidth(name(current), 118), 10, y + 6, 0xFFFFFFFF);
        Ui.round(c, 10, y + 19, 118, 3, 1, 0x60FFFFFF);
        Ui.round(c, 10, y + 19, Math.max(3, (int) (118 * progress())), 3, 1, 0xFFFFFFFF);
    }
}
