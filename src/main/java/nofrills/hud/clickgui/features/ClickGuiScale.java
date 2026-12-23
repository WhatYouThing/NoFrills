package nofrills.hud.clickgui.features;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import nofrills.config.Feature;
import nofrills.config.SettingBool;
import nofrills.config.SettingDouble;

import static nofrills.Main.mc;

public class ClickGuiScale {
    public static final Feature instance = new Feature("clickGuiScale");

    public static final SettingDouble scale = new SettingDouble(1.0, "scale", instance);
    public static final SettingBool dynamic = new SettingBool(false, "dynamic", instance);

    private static double getScale() {
        if (dynamic.value()) {
            return (double) mc.getWindow().calculateScale(0, mc.isEnforceUnicode()) / mc.options.guiScale().get();
        }
        return scale.value();
    }

    public static void applyScaling(GuiGraphicsExtractor context, int width, int height) {
        if (instance.isActive()) {
            float scale = (float) getScale();
            context.pose().translate(width * 0.5f, height * 0.5f);
            context.pose().scale(scale, scale);
            context.pose().translate(-width * 0.5f, -height * 0.5f);
        }
    }

    public static Scaled scale(double x, double y, int width, int height) {
        if (instance.isActive()) {
            double scale = getScale();
            if (scale != 1.0) {
                double scaledX = (x - width * 0.5) / scale + width * 0.5;
                double scaledY = (y - height * 0.5) / scale + height * 0.5;
                return new Scaled(scaledX, scaledY, scale, null);
            }
        }
        return new Scaled(x, y, 1.0, null);
    }

    public static Scaled scale(MouseButtonEvent event, int width, int height) {
        if (event == null) return new Scaled(0.0, 0.0, 1.0, null);
        Scaled scaled = scale(event.x(), event.y(), width, height);
        return new Scaled(scaled.scale(), new MouseButtonEvent(scaled.x(), scaled.y(), event.buttonInfo()));
    }

    public record Scaled(double x, double y, double scale, MouseButtonEvent event) {

        public Scaled(double scale, MouseButtonEvent event) {
            this(event.x(), event.y(), scale, event);
        }
    }
}