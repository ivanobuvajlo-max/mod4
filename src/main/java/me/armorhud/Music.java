package me.armorhud;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.ShortBuffer;
import java.nio.file.FileVisitOption;
import java.nio.file.FileVisitResult;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import org.lwjgl.BufferUtils;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.AL11;
import org.lwjgl.stb.STBVorbis;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.libc.LibCStdlib;

/** Плеер своих треков (.ogg и .wav) из папки .minecraft/lumen_music. */
public class Music {
    public static int volume = 60;
    public static boolean shuffle = false;
    public static boolean repeat = false;
    public static boolean hudEnabled = true;
    public static int hudScale = 100; // %
    public static final List<Path> TRACKS = new ArrayList<>();
    public static Path current;
    public static String error = "";
    /** Список, по которому идут Prev/Next: раздел или плейлист. */
    public static final List<Path> QUEUE = new ArrayList<>();

    private static int source, buffer;
    private static boolean paused;
    private static float length;
    private static int request; // чтобы старая загрузка не перебила новую

    public static Path folder() {
        return FabricLoader.getInstance().getGameDir().resolve("lumen_music");
    }

    /** Создаёт папку при запуске игры и сканирует треки. */
    public static void init() {
        try {
            Files.createDirectories(folder());
        } catch (IOException e) {
            error = "Cannot create the music folder";
        }
        unpack();
        scan();
    }

    /** Треки из мода копируются один раз: удалённые игроком не возвращаются. */
    private static void unpack() {
        Path marker = folder().resolve(".bundled");
        if (Files.exists(marker)) {
            return;
        }
        try {
            for (String title : new String[] {"Lumen - Sunset", "Lumen - Night Drive", "Lumen - Snowfall", "Lumen - Neon"}) {
                try (var in = Music.class.getResourceAsStream("/assets/armorhud/music/" + title + ".ogg")) {
                    Path out = folder().resolve(title + ".ogg");
                    if (in != null && !Files.exists(out)) {
                        Files.copy(in, out);
                    }
                }
            }
            Files.createFile(marker);
        } catch (IOException e) {
            error = "Cannot copy the built-in tracks";
        }
    }

    private static final String[] PLAYABLE = {".mp3", ".ogg", ".wav"};
    private static final String[] FOREIGN = {".m4a", ".aac", ".flac", ".opus", ".wma", ".mp4", ".m4b", ".webm", ".aiff"};
    private static String lastSkipped = "";

    private static boolean ends(String name, String[] list) {
        for (String end : list) {
            if (name.endsWith(end)) {
                return true;
            }
        }
        return false;
    }

    private static boolean playable(Path file) {
        return ends(file.getFileName().toString().toLowerCase(java.util.Locale.ROOT), PLAYABLE);
    }

    /** Перечитывает все файлы без ограничения по количеству; один недоступный файл не обрывает обход. */
    public static void scan() {
        TRACKS.clear();
        List<String> skipped = new ArrayList<>();
        try {
            Files.createDirectories(folder());
            Files.walkFileTree(folder(), java.util.EnumSet.of(FileVisitOption.FOLLOW_LINKS), 16,
                new SimpleFileVisitor<Path>() {
                    @Override
                    public FileVisitResult visitFile(Path file, BasicFileAttributes attributes) {
                        String n = file.getFileName().toString().toLowerCase(java.util.Locale.ROOT);
                        if (ends(n, PLAYABLE)) {
                            TRACKS.add(file);
                        } else if (ends(n, FOREIGN)) {
                            skipped.add(file.getFileName().toString());
                        }
                        return FileVisitResult.CONTINUE;
                    }

                    @Override
                    public FileVisitResult visitFileFailed(Path file, IOException e) {
                        return FileVisitResult.CONTINUE;
                    }

                    @Override
                    public FileVisitResult postVisitDirectory(Path directory, IOException e) {
                        return FileVisitResult.CONTINUE;
                    }
                });
        } catch (IOException e) {
            error = "Cannot open the music folder";
        }
        TRACKS.sort(null);
        String now = String.join(", ", skipped);
        if (!now.equals(lastSkipped)) {
            if (MinecraftClient.getInstance().player != null) {
                lastSkipped = now;
            }
            if (!skipped.isEmpty()) {
                report("Не поддерживается (" + skipped.size() + "): " + now + ". Нужны mp3, ogg или wav.");
            }
        }
    }

    /** Сообщение в окне плеера и в чат. */
    private static void report(String message) {
        error = message;
        var player = MinecraftClient.getInstance().player;
        if (player != null) {
            player.sendMessage(Text.literal("[Lumen] " + message), false);
        }
    }

    public static String name(Path track) {
        if (track != namedTrack) {
            String n = track.getFileName().toString();
            trackName = n.substring(0, n.lastIndexOf('.'));
            namedTrack = track;
        }
        return trackName;
    }

    private static Path namedTrack;
    private static String trackName;

    private record Sound(ShortBuffer data, int channels, int rate, boolean fromStb) {}

    public static void play(Path track) {
        stop();
        current = track;
        error = "";
        int mine = ++request;
        Thread loader = new Thread(() -> {
            try {
                Sound sound = resample(load(track), 44100);
                MinecraftClient.getInstance().execute(() -> start(sound, mine));
            } catch (Exception e) {
                MinecraftClient.getInstance().execute(() -> {
                    if (mine == request) {
                        current = null;
                        report("Не удалось прочитать «" + track.getFileName() + "»: кодек не поддерживается или файл повреждён.");
                    }
                });
            }
        }, "lumen-music");
        loader.setDaemon(true);
        loader.start();
    }

    /** Копирует перетащенные в окно игры песни в папку плеера. */
    static void add(List<Path> files) {
        error = "";
        int added = 0;
        for (Path file : files) {
            if (!playable(file)) {
                report("Не поддерживается: " + file.getFileName() + ". Нужны mp3, ogg или wav.");
                continue;
            }
            try {
                Files.copy(file, folder().resolve(file.getFileName().toString()),
                    java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                added++;
            } catch (IOException e) {
                error = "Cannot copy the file";
            }
        }
        if (added == 0 && error.isEmpty()) {
            error = "Only mp3, ogg and wav";
        }
        scan();
    }

    private static Sound mp3(Path track) throws Exception {
        var pcm = new java.io.ByteArrayOutputStream();
        int channels = 2, rate = 44100;
        try (var in = new java.io.BufferedInputStream(Files.newInputStream(track))) {
            var stream = new javazoom.jl.decoder.Bitstream(in);
            var decoder = new javazoom.jl.decoder.Decoder();
            javazoom.jl.decoder.Header header;
            while ((header = stream.readFrame()) != null) {
                try {
                    var out = (javazoom.jl.decoder.SampleBuffer) decoder.decodeFrame(header, stream);
                    channels = out.getChannelCount();
                    rate = out.getSampleFrequency();
                    short[] data = out.getBuffer();
                    for (int i = 0; i < out.getBufferLength(); i++) {
                        pcm.write(data[i] & 255);
                        pcm.write(data[i] >> 8 & 255);
                    }
                } catch (javazoom.jl.decoder.DecoderException | RuntimeException e) {
                    // битый кадр пропускаем
                }
                stream.closeFrame();
                if (pcm.size() > 150_000_000) {
                    break; // около 14 минут стерео: дальше не грузим
                }
            }
        }
        byte[] bytes = pcm.toByteArray();
        if (bytes.length == 0) {
            throw new IOException("not mp3");
        }
        ShortBuffer data = BufferUtils.createShortBuffer(bytes.length / 2);
        data.put(java.nio.ByteBuffer.wrap(bytes).order(java.nio.ByteOrder.LITTLE_ENDIAN).asShortBuffer());
        data.flip();
        return new Sound(data, channels, rate, false);
    }

    private static Sound load(Path track) throws Exception {
        if (track.toString().toLowerCase().endsWith(".mp3")) {
            return mp3(track);
        }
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


    /** Convert decoded audio to the stable OpenAL format (signed PCM16, 44.1 kHz). */
    private static Sound resample(Sound input, int targetRate) throws IOException {
        int channels = Math.max(1, Math.min(2, input.channels()));
        int sourceRate = Math.max(1, input.rate());
        ShortBuffer src = input.data();
        int sourceFrames = src.limit() / channels;
        if (sourceFrames <= 0) throw new IOException("empty audio stream");
        int targetFrames = Math.max(1, (int) Math.round(sourceFrames * (targetRate / (double) sourceRate)));
        ShortBuffer out = BufferUtils.createShortBuffer(targetFrames * channels);
        for (int frame = 0; frame < targetFrames; frame++) {
            double position = frame * (sourceRate / (double) targetRate);
            int a = Math.min(sourceFrames - 1, (int) position);
            int b = Math.min(sourceFrames - 1, a + 1);
            float fraction = (float) (position - a);
            for (int channel = 0; channel < channels; channel++) {
                int va = src.get(a * input.channels() + Math.min(channel, input.channels() - 1));
                int vb = src.get(b * input.channels() + Math.min(channel, input.channels() - 1));
                out.put((short) Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, Math.round(va + (vb - va) * fraction))));
            }
        }
        out.flip();
        if (input.fromStb()) LibCStdlib.free(input.data());
        return new Sound(out, channels, targetRate, false);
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
        List<Path> list = QUEUE.isEmpty() ? TRACKS : QUEUE;
        if (list.isEmpty()) {
            return;
        }
        int at = list.indexOf(current);
        int next = shuffle ? (int) (Math.random() * list.size())
            : Math.floorMod(at + direction, list.size());
        play(list.get(next));
    }

    public static void seek(float part) {
        if (alive() && length > 0) {
            AL10.alSourcef(source, AL11.AL_SEC_OFFSET, Math.max(0f, Math.min(0.995f, part)) * length);
        }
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
            if (repeat && current != null) {
                play(current);
            } else {
                skip(1);
            }
        }
    }

    public static void drawHud(net.minecraft.client.gui.DrawContext c) {
        MiniPlayer.hud(c);
    }
}
