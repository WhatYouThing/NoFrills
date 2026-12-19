package nofrills.features.mining;

import meteordevelopment.orbit.EventHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.world.entity.Entity;
import nofrills.config.Feature;
import nofrills.config.SettingColor;
import nofrills.events.EntityNamedEvent;
import nofrills.events.EventListener;
import nofrills.events.WorldRenderEvent;
import nofrills.misc.EntityCache;
import nofrills.misc.RenderColor;
import nofrills.misc.Utils;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

@EventListener
public class ShaftTracer {
    public static final Feature instance = new Feature("shaftTracer");

    public static final SettingColor color = new SettingColor(RenderColor.fromFormat(ChatFormatting.GREEN), "color", instance);

    private static final Pattern pattern = Pattern.compile("(?:\\[.*] |)(?<name>.*)'(?:s | )Mineshaft Portal");
    private static final EntityCache cache = new EntityCache();

    @EventHandler
    private static void onNamed(EntityNamedEvent event) {
        if (instance.isActive()) {
            Matcher matcher = pattern.matcher(event.namePlain);
            if (matcher.matches() && Utils.isPlayerName(matcher.group("name"))) {
                cache.add(event.entity);
            }
        }
    }

    @EventHandler
    private static void onRender(WorldRenderEvent event) {
        if (instance.isActive() && !cache.empty()) {
            for (Entity entity : cache.get()) {
                event.drawTracer(entity.position(), color.value());
            }
        }
    }
}
