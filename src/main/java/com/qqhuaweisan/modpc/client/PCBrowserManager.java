package com.qqhuaweisan.modpc.client;

import com.cinemamod.mcef.MCEF;
import com.cinemamod.mcef.MCEFBrowser;
import net.minecraft.core.BlockPos;

/**
 * Owns the local Chromium instance used by the Odyssey monitor.
 * Browser data stays in MCEF's own profile; no Chrome/Yandex credentials are read.
 */
public final class PCBrowserManager {
    private static MCEFBrowser browser;
    private static BlockPos owner;

    private PCBrowserManager() {}

    public static boolean isAvailable() {
        return MCEF.isInitialized();
    }

    public static MCEFBrowser open(BlockPos pos, String startUrl) {
        if (!MCEF.isInitialized()) {
            return null;
        }
        if (browser == null) {
            browser = MCEF.createBrowser(normalizeUrl(startUrl), false, 1280, 720);
            browser.useBrowserControls(true);
            owner = pos.immutable();
        } else if (owner == null || !owner.equals(pos)) {
            owner = pos.immutable();
            browser.loadURL(normalizeUrl(startUrl));
        }
        return browser;
    }

    public static MCEFBrowser current() {
        return browser;
    }

    public static boolean belongsTo(BlockPos pos) {
        return browser != null && owner != null && owner.equals(pos);
    }

    public static void navigate(String url) {
        if (browser != null) browser.loadURL(normalizeUrl(url));
    }

    public static void close() {
        if (browser != null) {
            browser.close();
            browser = null;
            owner = null;
        }
    }

    public static String normalizeUrl(String raw) {
        String value = raw == null ? "" : raw.trim();
        if (value.isEmpty()) return "https://www.google.com";
        if (!value.contains("://")) {
            if (value.contains(" ") || (!value.contains(".") && !value.equalsIgnoreCase("localhost"))) {
                return "https://www.google.com/search?q=" + encode(value);
            }
            value = "https://" + value;
        }
        if (!(value.startsWith("https://") || value.startsWith("http://"))) {
            return "https://www.google.com";
        }
        return value;
    }

    private static String encode(String value) {
        return java.net.URLEncoder.encode(value, java.nio.charset.StandardCharsets.UTF_8);
    }
}
