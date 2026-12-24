package pl.zyqen;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class MenuScreen extends Screen {
    private static final String[] SOUNDS = {"XP", "Ametyst", "Strzała", "Dzwonek"};
    private final Config c = ZyqenVisuals.config;
    private int row;

    public MenuScreen() { super(Text.literal("Zyqen Visuals")); }

    @Override
    protected void init() {
        row = 45;
        button(() -> "Aura: " + onOff(c.aura), () -> c.aura = !c.aura);
        button(() -> "Tęcza: " + onOff(c.rainbow), () -> c.rainbow = !c.rainbow);
        slider("Kolor", c.hue, v -> c.hue = v.floatValue());
        button(() -> "Dźwięk: " + onOff(c.sound), () -> c.sound = !c.sound);
        button(() -> "Rodzaj: " + SOUNDS[Math.floorMod(c.soundType, 4)], () -> {
            c.soundType = Math.floorMod(c.soundType + 1, 4);
            ZyqenVisuals.playSound();
        });
        slider("Głośność", c.volume, v -> c.volume = v.floatValue());
        slider("Wysokość", c.pitch - 0.5f, v -> c.pitch = 0.5f + v.floatValue());
    }

    private static String onOff(boolean b) { return b ? "WŁ" : "WYŁ"; }

    private void button(Supplier<String> label, Runnable action) {
        addDrawableChild(ButtonWidget.builder(Text.literal(label.get()), b -> {
            action.run();
            b.setMessage(Text.literal(label.get()));
        }).dimensions(width / 2 - 100, row, 200, 20).build());
        row += 23;
    }

    private void slider(String name, double start, Consumer<Double> set) {
        addDrawableChild(new SliderWidget(width / 2 - 100, row, 200, 20, Text.empty(), start) {
            { updateMessage(); }
            @Override protected void updateMessage() {
                setMessage(Text.literal(name + ": " + Math.round(value * 100) + "%"));
            }
            @Override protected void applyValue() { set.accept(value); }
        });
        row += 23;
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        ctx.drawCenteredTextWithShadow(textRenderer, title, width / 2, 20,
                0xFF000000 | ZyqenVisuals.color());
    }

    @Override public void removed() { c.save(); }
    @Override public boolean shouldPause() { return false; }
}
