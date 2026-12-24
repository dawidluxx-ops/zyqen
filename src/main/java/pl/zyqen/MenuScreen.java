package pl.zyqen;

import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;

public class MenuScreen extends Screen {
    private static final String[] TABS = {"Dźwięki", "Poświata", "Linie"};
    private static int tab;
    private final Config c = ZyqenVisuals.config;
    private int row;

    public MenuScreen() {
        super(Text.literal("Zyqen Visuals"));
    }

    @Override
    protected void init() {
        for (int i = 0; i < TABS.length; i++) {
            final int index = i;
            ButtonWidget b = ButtonWidget.builder(Text.literal(TABS[i]), x -> {
                tab = index;
                clearAndInit();
            }).dimensions(width / 2 - 100 + i * 68, 32, 64, 20).build();
            b.active = i != tab;
            addDrawableChild(b);
        }
        row = 60;
        if (tab == 0) {
            button(() -> "Dźwięk: " + onOff(c.sound), () -> c.sound = !c.sound);
            button(() -> "Rodzaj: " + ZyqenVisuals.SOUNDS[Math.floorMod(c.soundType, ZyqenVisuals.SOUNDS.length)], () -> {
                c.soundType = Math.floorMod(c.soundType + 1, ZyqenVisuals.SOUNDS.length);
                ZyqenVisuals.playSound();
            });
            button(() -> "Odsłuchaj", ZyqenVisuals::playSound);
            slider("Głośność", c.volume, 0, 1, "%", v -> c.volume = v);
            slider("Wysokość", c.pitch, 0.5f, 1.5f, "%", v -> c.pitch = v);
        } else if (tab == 1) {
            button(() -> "Tęcza: " + onOff(c.rainbow), () -> c.rainbow = !c.rainbow);
            slider("Kolor", c.hue, 0, 1, "%", v -> c.hue = v);
            slider("Nasycenie", c.saturation, 0, 1, "%", v -> c.saturation = v);
            slider("Jasność", c.brightness, 0.2f, 1, "%", v -> c.brightness = v);
        } else {
            button(() -> "Linie: " + onOff(c.aura), () -> c.aura = !c.aura);
            slider("Wielkość", c.size, 0.5f, 5, "x", v -> c.size = v);
            slider("Długość", c.length, 0.5f, 3, "x", v -> c.length = v);
            slider("Czas trwania", c.duration, 1, 30, "s", v -> c.duration = v);
        }
    }

    private static String onOff(boolean b) {
        return b ? "WŁ" : "WYŁ";
    }

    private void button(Supplier<String> label, Runnable action) {
        addDrawableChild(ButtonWidget.builder(Text.literal(label.get()), b -> {
            action.run();
            b.setMessage(Text.literal(label.get()));
        }).dimensions(width / 2 - 100, row, 200, 20).build());
        row += 23;
    }

    private void slider(String name, float start, float min, float max, String unit, Consumer<Float> set) {
        addDrawableChild(new SliderWidget(width / 2 - 100, row, 200, 20, Text.empty(), (start - min) / (max - min)) {
            {
                updateMessage();
            }

            private float current() {
                return (float) (min + value * (max - min));
            }

            @Override
            protected void updateMessage() {
                String shown = switch (unit) {
                    case "%" -> Math.round(current() * 100) + "%";
                    case "s" -> Math.round(current()) + " s";
                    default -> String.format("%.1fx", current());
                };
                setMessage(Text.literal(name + ": " + shown));
            }

            @Override
            protected void applyValue() {
                set.accept(current());
            }
        });
        row += 23;
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        int color = 0xFF000000 | ZyqenVisuals.color();
        ctx.drawCenteredTextWithShadow(textRenderer, title, width / 2, 16, color);
        if (tab == 1) ctx.fill(width / 2 - 100, row + 4, width / 2 + 100, row + 16, color);
    }

    @Override
    public void removed() {
        c.save();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
