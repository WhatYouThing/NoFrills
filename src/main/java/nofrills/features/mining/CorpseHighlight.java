package nofrills.features.mining;

import meteordevelopment.orbit.EventHandler;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import nofrills.config.Feature;
import nofrills.config.SettingBool;
import nofrills.config.SettingColor;
import nofrills.events.EventListener;
import nofrills.events.InteractEntityEvent;
import nofrills.events.ServerJoinEvent;
import nofrills.events.WorldTickEvent;
import nofrills.misc.ConcurrentHashSet;
import nofrills.misc.RenderColor;
import nofrills.misc.Utils;
import org.apache.commons.lang3.tuple.Pair;

import java.util.List;

import static nofrills.Main.mc;

@EventListener
public class CorpseHighlight {
    public static final Feature instance = new Feature("corpseHighlight");

    public static final SettingBool hideOpened = new SettingBool(true, "hideOpened", instance);
    public static final SettingColor lapisOutline = new SettingColor(new RenderColor(85, 85, 255, 255), "lapisOutline", instance);
    public static final SettingColor mineralOutline = new SettingColor(new RenderColor(170, 170, 170, 255), "mineralOutline", instance);
    public static final SettingColor yogOutline = new SettingColor(new RenderColor(255, 170, 0, 255), "yogOutline", instance);
    public static final SettingColor vanguardOutline = new SettingColor(new RenderColor(255, 85, 255, 255), "vanguardOutline", instance);

    private static final ConcurrentHashSet<Integer> openedCorpses = new ConcurrentHashSet<>();

    public static List<Pair<ArmorStand, CorpseType>> getCorpses() {
        return Utils.getEntities().stream()
                .filter(e -> e instanceof ArmorStand)
                .map(e -> Pair.of((ArmorStand) e, getCorpseType((ArmorStand) e)))
                .filter(p -> !p.getValue().equals(CorpseType.None))
                .toList();
    }

    private static CorpseType getCorpseType(ArmorStand ent) {
        ItemStack helmet = Utils.getEntityHelmet(ent);
        if (!helmet.isEmpty()) {
            return switch (Utils.getSkyblockId(helmet)) {
                case "LAPIS_ARMOR_HELMET" -> CorpseType.Lapis;
                case "MINERAL_HELMET" -> CorpseType.Tungsten;
                case "ARMOR_OF_YOG_HELMET" -> CorpseType.Umber;
                case "VANGUARD_HELMET" -> CorpseType.Vanguard;
                default -> CorpseType.None;
            };
        }
        return CorpseType.None;
    }

    private static boolean hasKeyForCorpse(CorpseType type) {
        String id = switch (type) {
            case Tungsten -> "TUNGSTEN_KEY";
            case Umber -> "UMBER_KEY";
            case Vanguard -> "SKELETON_KEY";
            default -> "";
        };
        if (!id.isEmpty()) {
            Inventory inv = mc.player.getInventory();
            for (int i = 0; i <= 35; i++) {
                ItemStack stack = inv.getItem(i);
                if (!stack.isEmpty() && Utils.getSkyblockId(stack).equals(id)) {
                    return true;
                }
            }
            return false;
        }
        return true;
    }

    @EventHandler
    private static void onTick(WorldTickEvent event) {
        if (instance.isActive() && Utils.isInArea("Mineshaft")) {
            for (Pair<ArmorStand, CorpseType> corpse : getCorpses()) {
                if (!openedCorpses.contains(corpse.getKey().getId())) {
                    Utils.setGlowing(corpse.getKey(), switch (corpse.getValue()) {
                        case Lapis -> lapisOutline.value();
                        case Tungsten -> mineralOutline.value();
                        case Umber -> yogOutline.value();
                        case Vanguard -> vanguardOutline.value();
                        default -> RenderColor.WHITE;
                    });
                }
            }
        }
    }

    @EventHandler
    private static void onInteractEntity(InteractEntityEvent event) {
        if (instance.isActive() && hideOpened.value() && event.entity instanceof ArmorStand stand && Utils.isInArea("Mineshaft")) {
            CorpseType type = getCorpseType(stand);
            if (!type.equals(CorpseType.None) && hasKeyForCorpse(type)) {
                openedCorpses.add(stand.getId());
                Utils.resetGlowing(stand);
            }
        }
    }

    @EventHandler
    private static void onJoin(ServerJoinEvent event) {
        openedCorpses.clear();
    }

    public enum CorpseType {
        Lapis,
        Tungsten,
        Umber,
        Vanguard,
        None
    }
}
