package nofrills.config;

import net.minecraft.network.chat.MutableComponent;
import nofrills.misc.Utils;

import java.util.function.Function;

public record SettingTitle(SettingString title, SettingString subtitle, SettingInt fadeIn, SettingInt stay,
                           SettingInt fadeOut,
                           SettingBool vanilla) {

    public SettingTitle(String defaultTitle, String defaultSubtitle, int defaultFadeInTicks, int defaultStayTicks, int defaultFadeOutTicks, boolean defaultVanilla, String key, Feature instance) {
        this(
                new SettingString(defaultTitle, key + "Text", instance),
                new SettingString(defaultSubtitle, key + "SubtitleText", instance),
                new SettingInt(defaultFadeInTicks, key + "FadeInTicks", instance),
                new SettingInt(defaultStayTicks, key + "StayTicks", instance),
                new SettingInt(defaultFadeOutTicks, key + "FadeOutTicks", instance),
                new SettingBool(defaultVanilla, key + "Vanilla", instance)
        );
    }

    public SettingTitle(String defaultTitle, int defaultFadeInTicks, int defaultStayTicks, int defaultFadeOutTicks, boolean defaultVanilla, String key, Feature instance) {
        this(defaultTitle, "", defaultFadeInTicks, defaultStayTicks, defaultFadeOutTicks, defaultVanilla, key, instance);
    }

    public void showRaw(Function<String, MutableComponent> titleSupplier, Function<String, MutableComponent> subtitleSupplier) {
        Utils.showTitle(
                titleSupplier.apply(this.title.value()),
                subtitleSupplier.apply(this.subtitle.value()),
                this.fadeIn.value(),
                this.stay.value(),
                this.fadeOut.value(),
                this.vanilla.value()
        );
    }

    public void showRaw(Function<String, MutableComponent> titleSupplier) {
        this.showRaw(titleSupplier, Utils::ofUserFormatted);
    }

    public void show(Function<String, String> titleSupplier, Function<String, String> subtitleSupplier) {
        this.showRaw(Utils::ofUserFormatted, Utils::ofUserFormatted);
    }

    public void show(Function<String, String> titleSupplier) {
        this.show(titleSupplier, s -> s);
    }

    public void show() {
        this.show(s -> s, s -> s);
    }
}
