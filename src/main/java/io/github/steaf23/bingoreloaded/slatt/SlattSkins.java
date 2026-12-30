package io.github.steaf23.bingoreloaded.slatt;

import com.destroystokyo.paper.profile.PlayerProfile;
import com.destroystokyo.paper.profile.ProfileProperty;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

/** 菜单里玩家头像的皮肤。优先用玩家身上已有的，离线模式没有时按名字在后台查正版皮肤。 */
public final class SlattSkins {
    private static final long RETRY_MILLIS = 600_000L;
    private static final Map<String, ProfileProperty> SKINS = new ConcurrentHashMap<>();
    private static final Map<String, Long> LOOKED_UP = new ConcurrentHashMap<>();
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(6L)).build();

    private SlattSkins() {
    }

    /** 还没查到时返回 null，菜单下一次刷新会再来取。 */
    @Nullable
    public static PlayerProfile profile(@Nullable Player player, UUID id, String name) {
        String key = name.toLowerCase(Locale.ROOT);
        if (player != null) {
            for (ProfileProperty property : player.getPlayerProfile().getProperties()) {
                if (property.getName().equals("textures")) {
                    SKINS.put(key, property);
                }
            }
        }

        ProfileProperty skin = SKINS.get(key);
        if (skin == null) {
            lookUp(key, name);
            return null;
        }

        // 玩家在线时 createProfile 给的是他身上那份资料，换过皮肤后可能是只读的，也不该改它，所以用副本
        PlayerProfile profile = (PlayerProfile)Bukkit.createProfile(id, name).clone();
        profile.setProperty(skin);
        return profile;
    }

    /** 查过的十分钟内不再查，免得被限流。 */
    private static void lookUp(String key, String name) {
        long now = System.currentTimeMillis();
        if (!name.matches("\\w{3,16}") || now - LOOKED_UP.getOrDefault(key, 0L) < RETRY_MILLIS) {
            return;
        }

        LOOKED_UP.put(key, now);
        get("https://api.mojang.com/users/profiles/minecraft/" + name, body -> {
            String id = body.get("id").getAsString();
            get("https://sessionserver.mojang.com/session/minecraft/profile/" + id + "?unsigned=false", profile -> {
                for (JsonElement element : profile.getAsJsonArray("properties")) {
                    JsonObject property = element.getAsJsonObject();
                    if (property.get("name").getAsString().equals("textures")) {
                        String signature = property.has("signature") ? property.get("signature").getAsString() : null;
                        SKINS.putIfAbsent(key, new ProfileProperty("textures", property.get("value").getAsString(), signature));
                    }
                }
            });
        });
    }

    /** 查不到（不是正版名字）或网络不通时什么都不做，头像保持默认。 */
    private static void get(String url, java.util.function.Consumer<JsonObject> then) {
        HTTP.sendAsync(HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(6L)).build(), HttpResponse.BodyHandlers.ofString())
            .thenAccept(response -> {
                if (response.statusCode() == 200) {
                    then.accept(JsonParser.parseString(response.body()).getAsJsonObject());
                }
            });
    }
}
