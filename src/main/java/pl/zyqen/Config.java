package pl.zyqen;

import com.google.gson.Gson;
import net.fabricmc.loader.api.FabricLoader;
import java.nio.file.Files;
import java.nio.file.Path;

public class Config {
    public boolean aura = true, rainbow = false, sound = true;
    public float hue = 0.75f, volume = 0.6f, pitch = 1.0f;
    public int soundType = 0;

    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("zyqen-visuals.json");

    public static Config load() {
        try {
            Config c = new Gson().fromJson(Files.readString(FILE), Config.class);
            return c != null ? c : new Config();
        } catch (Exception e) { return new Config(); }
    }

    public void save() {
        try { Files.writeString(FILE, new Gson().toJson(this)); }
        catch (Exception e) { e.printStackTrace(); }
    }
}
