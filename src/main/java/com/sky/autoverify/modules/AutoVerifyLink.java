package com.sky.autoverify.modules;

import meteordevelopment.meteorclient.events.game.ReceiveMessageEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Util;

import java.net.URI;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Watches chat for a verify link from the server and opens it in the default browser.
 * It only opens links on the allowed domains, so other players can't make it open random sites.
 * It does not fill in or submit anything on the page.
 */
public class AutoVerifyLink extends Module {
    private static final Pattern URL = Pattern.compile("(?i)\\b((?:https?://)?(?:[a-z0-9-]+\\.)+[a-z]{2,}(?:/[^\\s]*)?)");

    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<List<String>> domains = sgGeneral.add(new StringListSetting.Builder()
        .name("domains")
        .description("Only links on these domains (or their subdomains) are opened.")
        .defaultValue("6b6t.org")
        .build()
    );

    private final Setting<List<String>> keywords = sgGeneral.add(new StringListSetting.Builder()
        .name("keywords")
        .description("The message or link must contain one of these words.")
        .defaultValue("verif")
        .build()
    );

    private final Setting<Boolean> requireKeyword = sgGeneral.add(new BoolSetting.Builder()
        .name("require-keyword")
        .description("Only open links when the message or link contains a keyword.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Integer> cooldown = sgGeneral.add(new IntSetting.Builder()
        .name("cooldown")
        .description("Seconds to wait before opening another link.")
        .defaultValue(30)
        .min(0)
        .sliderMax(120)
        .build()
    );

    private final Setting<Boolean> notify = sgGeneral.add(new BoolSetting.Builder()
        .name("notify")
        .description("Says in chat when a link is opened.")
        .defaultValue(true)
        .build()
    );

    private long lastOpen = 0;
    private String lastUrl = null;
    private boolean posting = false;

    public AutoVerifyLink() {
        super(Categories.Misc, "auto-verify-link", "Opens the server's verify link in your browser when it's sent in chat.");
    }

    @EventHandler
    private void onMessage(ReceiveMessageEvent event) {
        if (posting) return;
        Text message = event.getMessage();
        if (message == null) return;

        String plain = message.getString();
        List<String> found = new ArrayList<>();

        // Links attached to clickable text
        message.visit((Style style, String part) -> {
            if (style != null && style.getClickEvent() instanceof ClickEvent.OpenUrl open) {
                found.add(open.uri().toString());
            }
            return Optional.empty();
        }, Style.EMPTY);

        // Links written out in the text
        Matcher m = URL.matcher(plain);
        while (m.find()) found.add(m.group(1));

        String lowerMsg = plain.toLowerCase(Locale.ROOT);

        for (String raw : found) {
            URI uri = toUri(raw);
            if (uri == null || !allowedHost(uri.getHost())) continue;

            if (requireKeyword.get() && !hasKeyword(lowerMsg) && !hasKeyword(uri.toString().toLowerCase(Locale.ROOT))) continue;

            long now = System.currentTimeMillis();
            String url = uri.toString();
            if (url.equals(lastUrl) && now - lastOpen < cooldown.get() * 1000L) return;
            if (now - lastOpen < cooldown.get() * 1000L) return;

            lastOpen = now;
            lastUrl = url;
            mc.execute(() -> {
                Util.getOperatingSystem().open(uri);
                if (notify.get()) {
                    posting = true;
                    try {
                        info("Opened verify page in your browser.");
                    } finally {
                        posting = false;
                    }
                }
            });
            return;
        }
    }

    private boolean hasKeyword(String text) {
        for (String k : keywords.get()) {
            if (!k.isBlank() && text.contains(k.toLowerCase(Locale.ROOT))) return true;
        }
        return false;
    }

    private boolean allowedHost(String host) {
        if (host == null) return false;
        host = host.toLowerCase(Locale.ROOT);
        for (String d : domains.get()) {
            String domain = d.trim().toLowerCase(Locale.ROOT);
            if (domain.isEmpty()) continue;
            if (host.equals(domain) || host.endsWith("." + domain)) return true;
        }
        return false;
    }

    private static URI toUri(String raw) {
        String s = raw.trim();
        // Strip trailing punctuation from chat text
        while (!s.isEmpty() && ".,!?)]}>\"'".indexOf(s.charAt(s.length() - 1)) >= 0) s = s.substring(0, s.length() - 1);
        if (!s.toLowerCase(Locale.ROOT).startsWith("http://") && !s.toLowerCase(Locale.ROOT).startsWith("https://")) s = "https://" + s;
        try {
            URI uri = new URI(s);
            String scheme = uri.getScheme();
            if (scheme == null || !(scheme.equalsIgnoreCase("http") || scheme.equalsIgnoreCase("https"))) return null;
            return uri;
        } catch (Exception e) {
            return null;
        }
    }
}
