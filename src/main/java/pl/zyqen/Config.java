package pl.zyqen;

import com.google.gson.Gson;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

public class Config {
    public boolean aura = true, rainbow = false, sound = true;
    public float hue = 0.75f, saturation = 0.8f, brightness = 1.0f;
    public float volume = 0.6f, pitch = 1.0f;
    public int soundType = 0;
    public float size = 2.0f, length = 1.5f, duration = 8.0f;

    public boolean trail = true, sky = false;
    public float trailHue = 0.78f, trailSat = 0.9f, trailVal = 1.0f, trailTime = 1.2f, trailHeight = 1.0f;
    public float skyHue = 0.76f, skySat = 0.7f, skyVal = 0.6f;

    public boolean self = false;
    public int trailStyle = 0, auraStyle = 0;

    public boolean lyrics = false, lyricsNext = true;
    public float textHue = 0.0f, textSat = 0.0f, textVal = 1.0f, lyricsSize = 1.5f, lyricsOffset = 0.0f;
    public int lyricsWeight = 1, lyricsPlace = 4;

    public boolean lyricsWorld = true, neon = true;
    public float accentHue = 0.47f, accentSat = 0.7f, accentVal = 1.0f;

    public int skyStyle = 1, lyricsFont = 1;
    public float skyPower = 1.0f, lyricsDistance = 5.0f;

    public boolean shadow = true;
    public float lyricsHeight = 0.6f;

    public boolean bar = true, scatter = true;
    public float barSize = 1.0f, lyricsAngle = 10.0f;

    public boolean knife = true;
    public int knifeType = 0, knifeSkin = 0;
    public float knifeX = 0.5f, knifeY = -0.35f, knifeSize = 1.0f;

    public boolean barLyrics = true;

    public boolean knifeBlack = true, knifeGlow = true;

    public int barText = 0, layout = 0;

    public boolean knifeMist = true;
    public float handX = 0.4f, handY = -0.1f;

    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("zyqen-visuals.json");

    public static Config load() {
        try {
            Config c = new Gson().fromJson(Files.readString(FILE), Config.class);
            return c != null ? c : new Config();
        } catch (Exception e) {
            return new Config();
        }
    }

    public void save() {
        try {
            Files.writeString(FILE, new Gson().toJson(this));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
