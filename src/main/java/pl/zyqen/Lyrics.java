package pl.zyqen;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.loader.api.FabricLoader;

/** Czyta utwor ze Spotify przez Windows i pobiera tekst z lrclib.net. */
public class Lyrics {
    private static final Pattern LINE = Pattern.compile("\\[(\\d+):(\\d+(?:\\.\\d+)?)\\](.*)");
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();

    private static Process process;
    private static volatile String song = "";
    private static volatile String status = "Wyłączone";
    private static volatile TreeMap<Long, String> lines = new TreeMap<>();
    private static volatile long position, received, duration;
    private static volatile boolean playing;

    public static synchronized void start() {
        if (process != null && process.isAlive()) return;
        if (!System.getProperty("os.name").toLowerCase().contains("windows")) {
            status = "Działa tylko na Windowsie";
            return;
        }
        try {
            Path script = FabricLoader.getInstance().getConfigDir().resolve("zyqen-spotify.ps1");
            try (InputStream in = Lyrics.class.getResourceAsStream("/zyqen-spotify.ps1")) {
                Files.copy(in, script, StandardCopyOption.REPLACE_EXISTING);
            }
            process = new ProcessBuilder("powershell.exe", "-NoProfile", "-NonInteractive",
                    "-ExecutionPolicy", "Bypass", "-File", script.toString(),
                    String.valueOf(ProcessHandle.current().pid()))
                    .redirectError(ProcessBuilder.Redirect.DISCARD).start();
            status = "Czekam na Spotify...";
            Process current = process;
            Thread reader = new Thread(() -> read(current), "zyqen-spotify");
            reader.setDaemon(true);
            reader.start();
        } catch (Exception e) {
            status = "Nie udało się uruchomić odczytu";
            e.printStackTrace();
        }
    }

    public static synchronized void stop() {
        if (process != null) process.destroy();
        process = null;
        song = "";
        lines = new TreeMap<>();
        status = "Wyłączone";
    }

    private static void read(Process p) {
        try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = r.readLine()) != null && p == process) {
                String[] parts = line.split("\t", -1);
                if (parts.length < 5) {
                    song = "";
                    lines = new TreeMap<>();
                    status = "Włącz piosenkę w aplikacji Spotify";
                    continue;
                }
                String key = parts[0] + " - " + parts[1];
                position = Long.parseLong(parts[2]);
                duration = Long.parseLong(parts[3]);
                received = System.currentTimeMillis();
                playing = parts[4].equals("1");
                if (!key.equals(song)) {
                    song = key;
                    lines = new TreeMap<>();
                    status = "Szukam tekstu...";
                    fetch(key, parts[0], parts[1], Long.parseLong(parts[3]) / 1000);
                }
            }
        } catch (Exception e) {
            if (p == process) status = "Błąd odczytu Spotify";
            e.printStackTrace();
        }
    }

    private static void fetch(String key, String title, String artist, long seconds) {
        String url = "https://lrclib.net/api/search?track_name=" + encode(title) + "&artist_name=" + encode(artist);
        HttpRequest request = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(15))
                .header("User-Agent", "ZyqenVisuals/6.0 (https://github.com/dawidluxx-ops/zyqen)").build();
        HTTP.sendAsync(request, HttpResponse.BodyHandlers.ofString()).thenAccept(response -> {
            if (!key.equals(song)) return;
            String best = null;
            long bestDiff = Long.MAX_VALUE;
            for (JsonElement element : JsonParser.parseString(response.body()).getAsJsonArray()) {
                JsonObject o = element.getAsJsonObject();
                if (!o.has("syncedLyrics") || o.get("syncedLyrics").isJsonNull()) continue;
                long diff = Math.abs(o.get("duration").getAsLong() - seconds);
                if (diff < bestDiff) {
                    bestDiff = diff;
                    best = o.get("syncedLyrics").getAsString();
                }
            }
            if (best == null) {
                status = "Brak tekstu do tej piosenki";
                return;
            }
            TreeMap<Long, String> parsed = new TreeMap<>();
            for (String row : best.split("\n")) {
                Matcher m = LINE.matcher(row.trim());
                if (m.matches()) {
                    long time = Long.parseLong(m.group(1)) * 60000 + (long) (Double.parseDouble(m.group(2)) * 1000);
                    parsed.put(time, m.group(3).trim());
                }
            }
            lines = parsed;
            status = "Tekst znaleziony";
        }).exceptionally(e -> {
            if (key.equals(song)) status = "Brak połączenia z bazą tekstów";
            return null;
        });
    }

    private static String encode(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8);
    }

    public static String status() {
        return status;
    }

    public static boolean playing() {
        return playing && !song.isEmpty();
    }

    public static String song() {
        return song;
    }

    public static float progress() {
        if (duration <= 0 || song.isEmpty()) return 0;
        long now = position + (playing ? System.currentTimeMillis() - received : 0);
        return Math.max(0f, Math.min(1f, (float) now / duration));
    }

    /** Tytul widac od poczatku piosenki do pierwszej linijki (min. 3 s). */
    private static boolean isTitleTime(TreeMap<Long, String> map, long now) {
        return now < (map.isEmpty() ? 3000 : Math.max(3000, map.firstKey()));
    }

    public record Frame(String key, String text, long length) {}

    /** Aktualna linijka z jej dlugoscia; null, gdy nic nie leci. */
    public static Frame frame(float offsetSeconds) {
        TreeMap<Long, String> map = lines;
        if (song.isEmpty() || !playing) return null;
        long now = position + System.currentTimeMillis() - received + (long) (offsetSeconds * 1000);
        if (isTitleTime(map, now)) return new Frame(song + "@tytul", "♪ " + song, 3000);
        Map.Entry<Long, String> line = map.floorEntry(now);
        if (line == null) return null;
        Long next = map.higherKey(line.getKey());
        return new Frame(song + "@" + line.getKey(), line.getValue(), next == null ? 4000 : next - line.getKey());
    }

    /** {aktualna linijka, nastepna} albo null, gdy nie ma czego pokazac. */
    public static String[] current(float offsetSeconds) {
        TreeMap<Long, String> map = lines;
        if (song.isEmpty()) return null;
        long now = position + (playing ? System.currentTimeMillis() - received : 0) + (long) (offsetSeconds * 1000);
        if (isTitleTime(map, now)) return new String[]{"♪ " + song, ""};
        Map.Entry<Long, String> line = map.floorEntry(now);
        Map.Entry<Long, String> next = map.higherEntry(now);
        return new String[]{line == null ? "" : line.getValue(), next == null ? "" : next.getValue()};
    }
}
