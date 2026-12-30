package nofrills.events;

import net.minecraft.client.gui.screens.Screen;
import nofrills.misc.Utils;

public class ScreenOpenEvent {
    public Screen screen;
    public String title;

    public ScreenOpenEvent(Screen screen) {
        this.screen = screen;
        this.title = Utils.toPlain(screen.getTitle());
    }

    public boolean isPaginatedMenu(String match) {
        return Utils.getPaginationPattern(this.title).matcher(match).matches();
    }
}
