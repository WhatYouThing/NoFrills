package nofrills.hud;

import io.wispforest.owo.ui.hud.Hud;
import meteordevelopment.orbit.EventHandler;
import meteordevelopment.orbit.EventPriority;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import nofrills.events.*;
import nofrills.hud.elements.*;

import java.util.List;
import java.util.function.Consumer;

import static nofrills.Main.mc;

@EventListener
public class HudManager {
    public static final DungeonMap dungeonMap = new DungeonMap();
    public static final PickaxeAbilityTimer pickAbilityTimer = new PickaxeAbilityTimer();
    public static final CustomTitleContainer customTitleContainer = new CustomTitleContainer();
    public static final CustomSubtitleContainer customSubtitleContainer = new CustomSubtitleContainer();
    public static final List<HudElement> elements = List.of(
            new FPS(),
            new TPS(),
            new Clock(),
            new Ping(),
            new Day(),
            new Armor(),
            new InventoryOverlay(),
            new Quiver(),
            new LagMeter(),
            new QueueCooldownTimer(),
            new SlayerHealth(),
            new SlayerTimer(),
            new BossHealth(),
            new DungeonScore(),
            new SpiritMaskTimer(),
            new PhoenixPetTimer(),
            new BonzoMaskTimer(),
            new SpiritBearTimer(),
            new TerracottaGyroTimer(),
            new PadTimer(),
            new TerminalStartTimer(),
            new GoldorTickTimer(),
            new Power(),
            new FreshToolsTimer(),
            new SeaCreatures(),
            new FishingBobber(),
            new BaitSack(),
            new BeaconPower(),
            new ShardTrackerDisplay(),
            new SkillTrackerDisplay(),
            new KickCooldownTimer(),
            new Legion(),
            new BobbinTime(),
            new SlayerCocoonTimer(),
            new ChestCounter(),
            new ShaftEnterTimer(),
            new PetDisplay(),
            new Equipment(),
            dungeonMap,
            pickAbilityTimer,
            customTitleContainer,
            customSubtitleContainer
    );

    private static CustomTitle currentTitle = new CustomTitle(Component.empty(), 0);

    private static void forEachListening(Consumer<ListeningHudElement> consumer) {
        elements.stream()
                .filter(e -> e instanceof ListeningHudElement && e.isActive())
                .map(e -> (ListeningHudElement) e)
                .forEach(consumer);
    }

    public static boolean isEditingHud() {
        return mc.gui.screen() instanceof HudEditorScreen;
    }

    public static List<HudElement> getElements() {
        return elements;
    }

    public static void registerElements() {
        for (HudElement element : elements) {
            Identifier identifier = element.getIdentifier();
            if (!Hud.hasComponent(identifier)) {
                Hud.add(identifier, () -> element);
            }
        }
    }

    public static void setCustomTitle(MutableComponent title, MutableComponent subtitle, int ticks) {
        currentTitle = new CustomTitle(title, subtitle, ticks);
    }

    public static void setCustomTitle(MutableComponent text, int ticks) {
        setCustomTitle(text, Component.empty(), ticks);
    }

    public static void setCustomTitle(String text, int ticks) {
        setCustomTitle(Component.literal(text), ticks);
    }

    @EventHandler
    private static void onRenderHud(HudRenderEvent event) {
        if (currentTitle.isActive()) {
            currentTitle.draw(event.context);
        }
        if (!isEditingHud()) {
            elements.stream().filter(HudElement::isActive).forEach(HudElement::updatePosition);
        }
    }

    @EventHandler
    private static void onJoinServer(ServerJoinEvent event) {
        for (HudElement element : elements) {
            if (element instanceof ListeningHudElement tickableElement) {
                tickableElement.onServerJoin();
            }
            if (element instanceof TimerElement timer && timer.isAutoPause()) {
                timer.pause();
            }
        }
        currentTitle.reset();
    }

    @EventHandler
    private static void onSendPacket(SendPacketEvent event) {
        forEachListening(element -> element.onSendPacket(event));
    }

    @EventHandler
    private static void onReceivePacket(ReceivePacketEvent event) {
        forEachListening(element -> element.onReceivePacket(event));
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    private static void onWorldTick(WorldTickEvent event) {
        forEachListening(ListeningHudElement::onClientTick);
        if (currentTitle.isActive()) {
            currentTitle.tick();
        }
    }

    @EventHandler
    private static void onServerTick(ServerTickEvent event) {
        forEachListening(ListeningHudElement::onServerTick);
    }

    @EventHandler
    private static void onNamed(EntityNamedEvent event) {
        forEachListening(element -> element.onEntityNamed(event));
    }

    @EventHandler
    private static void onUpdated(EntityUpdatedEvent event) {
        forEachListening(element -> element.onEntityUpdated(event));
    }

    @EventHandler
    private static void onMessage(ChatMsgEvent event) {
        forEachListening(element -> element.onChatMessage(event));
    }

    @EventHandler
    private static void onBlockUpdate(BlockUpdateEvent event) {
        forEachListening(element -> element.onBlockUpdate(event));
    }

    @EventHandler
    private static void onSlotUpdate(SlotUpdateEvent event) {
        forEachListening(element -> element.onSlotUpdate(event));
    }

    @EventHandler
    private static void onInventory(InventoryUpdateEvent event) {
        forEachListening(element -> element.onInventoryUpdate(event));
    }

    @EventHandler
    private static void onTabList(TabListUpdateEvent event) {
        forEachListening(element -> element.onTabListUpdate(event));
    }

    @EventHandler
    private static void onSlotClick(SlotClickEvent event) {
        forEachListening(element -> element.onSlotClick(event));
    }

    @EventHandler
    private static void onSlotClick(SlotBeforeClickEvent event) {
        forEachListening(element -> element.onSlotBeforeClick(event));
    }

    public static class CustomTitle {
        public MutableComponent title;
        public MutableComponent subtitle;
        public int ticks;

        public CustomTitle(MutableComponent title, MutableComponent subtitle, int ticks) {
            this.title = title;
            this.subtitle = subtitle;
            this.ticks = ticks;
            customTitleContainer.setText(title);
            customSubtitleContainer.setText(subtitle);
        }

        public CustomTitle(MutableComponent title, int ticks) {
            this(title, Component.empty(), ticks);
        }

        public boolean isActive() {
            return this.ticks > 0;
        }

        public void tick() {
            if (this.ticks > 0) {
                this.ticks--;
                if (this.ticks == 0) {
                    customTitleContainer.setDefaultText();
                    customSubtitleContainer.setDefaultText();
                }
            }
        }

        public void reset() {
            this.ticks = 0;
            customTitleContainer.setDefaultText();
            customSubtitleContainer.setDefaultText();
        }

        public void draw(GuiGraphicsExtractor context) {
            if (customTitleContainer.isActive() || customSubtitleContainer.isActive()) return;
            context.pose().pushMatrix();
            context.pose().translate(context.guiWidth() / 2.0f, context.guiHeight() / 2.0f);
            context.pose().pushMatrix();
            context.pose().scale(4.0F, 4.0F);
            int titleWidth = mc.font.width(this.title);
            context.textWithBackdrop(mc.font, this.title, -titleWidth / 2, -context.guiHeight() / 20, titleWidth, -1);
            context.pose().popMatrix();
            if (this.subtitle != null) {
                context.pose().pushMatrix();
                context.pose().scale(2.0F, 2.0F);
                int subtitleWidth = mc.font.width(this.subtitle);
                context.textWithBackdrop(mc.font, this.subtitle, -subtitleWidth / 2, context.guiHeight() / 30, subtitleWidth, -1);
                context.pose().popMatrix();
            }
            context.pose().popMatrix();
        }
    }
}
