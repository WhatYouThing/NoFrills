package nofrills.features.general;

import meteordevelopment.orbit.EventHandler;
import meteordevelopment.orbit.EventPriority;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.DyedItemColor;
import nofrills.config.APIFlags;
import nofrills.config.Feature;
import nofrills.config.SettingBool;
import nofrills.events.EventListener;
import nofrills.events.TooltipRenderEvent;
import nofrills.misc.NoFrillsAPI;
import nofrills.misc.Utils;

import java.util.Calendar;
import java.util.Locale;

import static nofrills.misc.NoFrillsAPI.museumData;

@EventListener
public class InfoTooltips {
    public static final Feature instance = new Feature("infoTooltips", APIFlags.UseMuseumAPI);

    public static final SettingBool dungeonQuality = new SettingBool(false, "dungeonQuality", instance);
    public static final SettingBool createdDate = new SettingBool(false, "createdDate", instance);
    public static final SettingBool hexColor = new SettingBool(false, "hexColor", instance);
    public static final SettingBool museum = new SettingBool(false, "museumDonated", instance);
    public static final SettingBool skyblockId = new SettingBool(false, "skyblockId", instance);

    @EventHandler(priority = EventPriority.LOW)
    private static void onTooltip(TooltipRenderEvent event) {
        if (instance.isActive() && event.customData != null) {
            if (dungeonQuality.value()) {
                int boost = event.customData.getIntOr("baseStatBoostPercentage", 0);
                int tier = event.customData.getIntOr("item_tier", 0);
                if (boost != 0) {
                    String color = boost == 50 ? "§c§l" : "§6";
                    event.addLine(Utils.getShortTag().append(Utils.format("§bQuality: {}{}/50, Tier {}", color, boost, tier)));
                }
            }
            if (createdDate.value()) {
                long timestamp = event.customData.getLongOr("timestamp", 0L);
                if (timestamp != 0) {
                    Calendar calendar = Calendar.getInstance();
                    calendar.setTimeInMillis(timestamp);
                    event.addLine(Utils.getShortTag().append(Utils.format("§bCreated: §6{}", Utils.formatDate(calendar))));
                }
            }
            if (hexColor.value()) {
                DyedItemColor color = event.stack.get(DataComponents.DYED_COLOR);
                if (color != null) {
                    String hex = Utils.toLower(String.format(Locale.ROOT, "#%06X", color.rgb()));
                    event.addLine(Utils.getShortTag().append(Utils.format("§bDye Color: §6{}", hex)));
                }
            }
            if (museum.value()) {
                String id = Utils.getSkyblockId(event.customData).replace("STARRED_", "");
                if (museumData.containsKey(id)) {
                    NoFrillsAPI.MuseumData data = museumData.get(id);
                    String category = Utils.uppercaseFirst(Utils.toLower(data.category()), true);
                    byte donated = event.customData.getByteOr("donated_museum", (byte) 0);
                    event.addLine(Utils.getShortTag().append(Utils.format("§bMuseum: §6{}{}",
                            category,
                            donated != 0 ? " §a(Donated)" : ""
                    )));
                }
            }
            if (skyblockId.value()) {
                String id = Utils.getMarketId(event.stack);
                if (!id.isEmpty()) {
                    event.addLine(Utils.getShortTag().append(Utils.format("§bItem ID: §6{}", id)));
                }
            }
        }
    }
}
