package nofrills.config;

import nofrills.misc.Utils;

import java.util.function.Function;

public record SettingTitle(SettingString title, SettingInt fadeIn, SettingInt stay, SettingInt fadeOut,
                           SettingBool vanilla) {

    public SettingTitle(String defaultTitle, int defaultFadeInTicks, int defaultStayTicks, int defaultFadeOutTicks, boolean defaultVanilla, String key, Feature instance) {
        this(
                new SettingString(defaultTitle, key + "Text", instance),
                new SettingInt(defaultFadeInTicks, key + "FadeInTicks", instance),
                new SettingInt(defaultStayTicks, key + "StayTicks", instance),
                new SettingInt(defaultFadeOutTicks, key + "FadeOutTicks", instance),
                new SettingBool(defaultVanilla, key + "Vanilla", instance)
        );
    }

    public void show(Function<String, String> titleSupplier, Function<String, String> subtitleSupplier) {
        Utils.showTitle(titleSupplier.apply(this.title.value()), subtitleSupplier.apply(""), this.fadeIn.value(), this.stay.value(), this.fadeOut.value(), this.vanilla.value());
    }

    public void show(Function<String, String> titleSupplier) {
        this.show(titleSupplier, _ -> "");
    }

    public void show() {
        this.show(_ -> this.title.value(), s -> "");
    }
}
