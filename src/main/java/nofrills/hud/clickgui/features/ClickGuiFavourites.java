package nofrills.hud.clickgui.features;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import nofrills.config.Feature;
import nofrills.config.SettingJson;

public class ClickGuiFavourites {
    public static final Feature instance = new Feature("clickGuiFavourites");

    public static final SettingJson data = new SettingJson(new JsonObject(), "data", instance);

    public static void addFavourite(String key) {
        if (!data.value().has("keys")) {
            data.value().add("keys", new JsonArray());
        }
        data.edit(o -> o.get("keys").getAsJsonArray().add(key));
    }

    public static boolean isFavourite(String key) {
        return data.value().has("keys") && data.value().get("keys").getAsJsonArray().contains(new JsonPrimitive(key));
    }

    public static void removeFavourite(String key) {
        if (data.value().has("keys")) {
            data.edit(o -> o.get("keys").getAsJsonArray().remove(new JsonPrimitive(key)));
        }
    }

    public static void toggleFavourite(String key) {
        if (isFavourite(key)) {
            removeFavourite(key);
        } else {
            addFavourite(key);
        }
    }
}