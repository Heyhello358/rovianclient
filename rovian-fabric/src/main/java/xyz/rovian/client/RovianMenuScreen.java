package xyz.rovian.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.network.chat.Component;

import java.util.UUID;

public final class RovianMenuScreen extends Screen {
    private enum Page { HOME, PROFILE, SHOP, COSMETICS, SETTINGS }

    private final Screen parent;
    private Page page = Page.HOME;
    private EditBox apiUrl;

    private static final int BACKDROP = 0xB9070B12;
    private static final int PANEL = 0xFF101923;
    private static final int PANEL_ALT = 0xFF151F2B;
    private static final int PANEL_HOVER = 0xFF1B2937;
    private static final int BORDER = 0xFF293B4B;
    private static final int ACCENT = 0xFF59DDB0;
    private static final int ACCENT_SOFT = 0xFF1C4039;
    private static final int TEXT = 0xFFF0F5F8;
    private static final int MUTED = 0xFF91A4B5;
    private static final int WARNING = 0xFFFFC078;

    public RovianMenuScreen(Screen parent) {
        super(Component.literal("Rovian"));
        this.parent = parent;
    }

    private int panelWidth() { return Math.min(900, Math.max(320, width - 28)); }
    private int panelHeight() { return Math.min(560, Math.max(300, height - 28)); }
    private int left() { return (width - panelWidth()) / 2; }
    private int top() { return (height - panelHeight()) / 2; }
    private int innerLeft() { return left() + 22; }
    private int innerTop() { return top() + 112; }
    private int innerWidth() { return panelWidth() - 44; }

    private void navigate(Page next) {
        page = next;
        clearWidgets();
        init();
    }

    public void reloadShop() {
        clearWidgets();
        init();
    }

    @Override
    protected void init() {
        int px = left(), py = top(), pw = panelWidth();
        int navY = py + 66;
        int navX = px + 18;
        int navGap = 7;
        int navW = Math.max(65, (pw - 36 - navGap * 4) / 5);
        addRenderableWidget(tab("HOME", Page.HOME, navX, navY, navW));
        addRenderableWidget(tab("ACCOUNT", Page.PROFILE, navX + navW + navGap, navY, navW));
        addRenderableWidget(tab("JEMS STORE", Page.SHOP, navX + (navW + navGap) * 2, navY, navW));
        addRenderableWidget(tab("COLLECTION", Page.COSMETICS, navX + (navW + navGap) * 3, navY, navW));
        addRenderableWidget(tab("SETTINGS", Page.SETTINGS, navX + (navW + navGap) * 4, navY, navW));

        int x = innerLeft(), y = innerTop(), w = innerWidth();
        if (page == Page.HOME) {
            addRenderableWidget(action("OPEN STORE", b -> navigate(Page.SHOP), x + 2, y + 252, 132));
            addRenderableWidget(action("LINK DISCORD", b -> RovianApi.startLink(), x + 144, y + 252, 142));
            addRenderableWidget(action("REFRESH", b -> RovianApi.refresh(), px + pw - 104, py + 18, 82));
        } else if (page == Page.PROFILE) {
            addRenderableWidget(action("START LINK", b -> RovianApi.startLink(), x + 18, y + 190, 132));
            addRenderableWidget(action("REFRESH", b -> RovianApi.refresh(), x + 160, y + 190, 104));
        } else if (page == Page.SHOP) {
            JsonArray items = RovianApi.items();
            int cols = w >= 570 ? 3 : 2;
            int gap = 12;
            int cardW = (w - gap * (cols - 1)) / cols;
            for (int i = 0; i < Math.min(items.size(), 9); i++) {
                JsonObject item = items.get(i).getAsJsonObject();
                String id = string(item, "id", "");
                int col = i % cols, row = i / cols;
                int bx = x + col * (cardW + gap);
                int by = y + 94 + row * 104;
                addRenderableWidget(action("BUY  ·  " + integer(item, "price", 0), b -> RovianApi.purchase(id),
                        bx + 10, by + 65, Math.min(126, cardW - 20)));
            }
            addRenderableWidget(action("REFRESH", b -> RovianApi.refresh(), px + pw - 104, py + 18, 82));
        } else if (page == Page.COSMETICS) {
            JsonArray owned = RovianApi.cosmetics();
            for (int i = 0; i < Math.min(owned.size(), 8); i++) {
                JsonObject item = owned.get(i).getAsJsonObject();
                String id = string(item, "id", "");
                int col = i % 2, row = i / 2;
                int cardW = (w - 12) / 2;
                addRenderableWidget(action("EQUIP", b -> RovianApi.equip(id),
                        x + col * (cardW + 12) + cardW - 94, y + 20 + row * 76, 80));
            }
            addRenderableWidget(action("OPEN STORE", b -> navigate(Page.SHOP), x + 4, y + 392, 132));
            addRenderableWidget(action("REFRESH", b -> RovianApi.refresh(), px + pw - 104, py + 18, 82));
        } else if (page == Page.SETTINGS) {
            apiUrl = new EditBox(font, x + 18, y + 120, Math.min(470, w - 36), 22,
                    Component.literal("Public API URL"));
            apiUrl.setMaxLength(200);
            apiUrl.setValue(RovianApi.baseUrl());
            addRenderableWidget(apiUrl);
            addRenderableWidget(action("SAVE & CONNECT", b -> {
                RovianApi.setBaseUrl(apiUrl.getValue());
                RovianApi.refresh();
            }, x + 18, y + 158, 142));
            addRenderableWidget(action("MINECRAFT OPTIONS", b ->
                    minecraft.setScreen(new OptionsScreen(this, minecraft.options)),
                    x + 170, y + 158, 166));
        }
        addRenderableWidget(Button.builder(Component.literal("×"), b -> minecraft.setScreen(parent))\n                .bounds(px + pw - 42, py + 15, 24, 24).build());
        if (RovianApi.items().isEmpty()) RovianApi.refresh();
    }

    private Button tab(String label, Page target, int x, int y, int w) {
        String shown = page == target ? "◆  " + label : label;
        return Button.builder(Component.literal(shown), b -> navigate(target))
                .bounds(x, y, w, 27).build();
    }

    private Button action(String label, Button.OnPress press, int x, int y, int w) {
        return Button.builder(Component.literal(label), press)
                .bounds(x, y, Math.max(62, w), 24).build();
    }

    private void panel(GuiGraphics g, int x, int y, int w, int h, int color) {
        if (w <= 0 || h <= 0) return;
        g.fill(x, y, x + w, y + h, color);
        g.fill(x, y, x + w, y + 1, BORDER);
        g.fill(x, y + h - 1, x + w, y + h, BORDER);
        g.fill(x, y, x + 1, y + h, BORDER);
        g.fill(x + w - 1, y, x + w, y + h, BORDER);
    }

    private void label(GuiGraphics g, String value, int x, int y, int color) {
        g.drawString(font, Component.literal(value), x, y, color);
    }

    private void centered(GuiGraphics g, String value, int x, int y, int color) {
        g.drawCenteredString(font, Component.literal(value), x, y, color);
    }

    private String string(JsonObject o, String k, String fallback) {
        return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsString() : fallback;
    }

    private int integer(JsonObject o, String k, int fallback) {
        try { return o.has(k) ? o.get(k).getAsInt() : fallback; }
        catch (Exception ignored) { return fallback; }
    }

    private String shorten(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : s.substring(0, Math.max(0, max - 3)) + "...";
    }

    private void stat(GuiGraphics g, int x, int y, int w, String title, String value, int color) {
        panel(g, x, y, w, 70, PANEL_ALT);
        g.fill(x + 1, y + 1, x + 3, y + 69, ACCENT);
        label(g, title, x + 14, y + 13, MUTED);
        label(g, shorten(value, Math.max(7, w / 8)), x + 14, y + 37, color);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, width, height, BACKDROP);
        int px = left(), py = top(), pw = panelWidth(), ph = panelHeight();
        panel(g, px, py, pw, ph, PANEL);
        g.fill(px + 1, py + 1, px + pw - 1, py + 3, ACCENT);

        // Header
        g.fill(px + 18, py + 17, px + 48, py + 47, ACCENT_SOFT);
        centered(g, "R", px + 33, py + 27, ACCENT);
        label(g, "ROVIAN", px + 59, py + 17, TEXT);
        label(g, "CLIENT  /  1.21.11", px + 59, py + 33, MUTED);
        label(g, pageTitle(), px + 220, py + 21, TEXT);
        label(g, pageSubtitle(), px + 220, py + 38, MUTED);
        g.fill(px + 18, py + 101, px + pw - 18, py + 102, BORDER);
        g.fill(px + 18, py + 101, px + 110, py + 102, ACCENT);

        int x = innerLeft(), y = innerTop(), w = innerWidth();
        if (page == Page.HOME) {
            panel(g, x, y, w, 82, PANEL_ALT);
            label(g, "WELCOME BACK", x + 18, y + 15, ACCENT);
            label(g, minecraft.getUser().getName(), x + 18, y + 37, TEXT);
            label(g, "Your client, your profile, your collection.", x + 18, y + 57, MUTED);
            int gap = 12, cardW = (w - gap * 2) / 3;
            stat(g, x, y + 96, cardW, "JEMS BALANCE", String.valueOf(RovianApi.jems()), ACCENT);
            stat(g, x + cardW + gap, y + 96, cardW, "DISCORD", RovianApi.linked() ? "CONNECTED" : "NOT LINKED",
                    RovianApi.linked() ? ACCENT : WARNING);
            stat(g, x + (cardW + gap) * 2, y + 96, cardW, "STORE ITEMS",
                    String.valueOf(RovianApi.items().size()), TEXT);
            panel(g, x, y + 180, w, 60, PANEL_ALT);
            label(g, "QUICK ACCESS", x + 16, y + 192, MUTED);
            label(g, "Browse cosmetics or connect your Discord account.", x + 16, y + 214, TEXT);
        } else if (page == Page.PROFILE) {
            int half = (w - 12) / 2;
            panel(g, x, y, half, 224, PANEL_ALT);
            label(g, "MINECRAFT PROFILE", x + 17, y + 17, ACCENT);
            label(g, minecraft.getUser().getName(), x + 17, y + 48, TEXT);
            UUID id = minecraft.getUser().getProfileId();
            label(g, "UUID", x + 17, y + 82, MUTED);
            label(g, shorten(id == null ? "Unavailable" : id.toString(), 34), x + 17, y + 99, TEXT);
            label(g, "SESSION PROFILE", x + 17, y + 139, MUTED);
            label(g, "Read from your active Minecraft login.", x + 17, y + 158, TEXT);
            panel(g, x + half + 12, y, half, 224, PANEL_ALT);
            label(g, "DISCORD LINK", x + half + 29, y + 17, ACCENT);
            label(g, RovianApi.linked() ? "Account connected" : "No Discord account linked",
                    x + half + 29, y + 49, RovianApi.linked() ? ACCENT : WARNING);
            label(g, "One Minecraft account per Discord account.", x + half + 29, y + 82, MUTED);
            label(g, "Link codes must be verified by the server.", x + half + 29, y + 101, MUTED);
            label(g, shorten(RovianApi.status(), 42), x + half + 29, y + 151, TEXT);
        } else if (page == Page.SHOP) {
            panel(g, x, y, w, 60, PANEL_ALT);
            label(g, "JEMS STORE", x + 16, y + 12, ACCENT);
            label(g, "BALANCE  " + RovianApi.jems() + " JEMS", x + 16, y + 34, TEXT);
            JsonArray items = RovianApi.items();
            if (items.isEmpty()) {
                panel(g, x, y + 72, w, 110, PANEL_ALT);
                centered(g, "NOTHING IN THE STORE YET", x + w / 2, y + 105, TEXT);
                centered(g, "Check your connection or refresh the shop.", x + w / 2, y + 128, MUTED);
            } else {
                int cols = w >= 570 ? 3 : 2;
                int gap = 12, cardW = (w - gap * (cols - 1)) / cols;
                for (int i = 0; i < Math.min(items.size(), 9); i++) {
                    JsonObject item = items.get(i).getAsJsonObject();
                    int col = i % cols, row = i / cols;
                    int cx = x + col * (cardW + gap), cy = y + 72 + row * 104;
                    panel(g, cx, cy, cardW, 92, PANEL_ALT);
                    g.fill(cx + 1, cy + 1, cx + 3, cy + 91, ACCENT);
                    label(g, shorten(string(item, "name", "Cosmetic"), Math.max(10, cardW / 8)),
                            cx + 13, cy + 14, TEXT);
                    label(g, integer(item, "price", 0) + " JEMS", cx + 13, cy + 39, ACCENT);
                    label(g, string(item, "type", "COSMETIC").toUpperCase(), cx + 13, cy + 61, MUTED);
                }
            }
        } else if (page == Page.COSMETICS) {
            JsonArray owned = RovianApi.cosmetics();
            if (owned.isEmpty()) {
                panel(g, x, y, w, 170, PANEL_ALT);
                centered(g, RovianApi.linked() ? "YOUR COLLECTION IS EMPTY" : "CONNECT DISCORD TO VIEW YOUR COLLECTION",
                        x + w / 2, y + 57, TEXT);
                centered(g, "Cosmetics you own will show up here.", x + w / 2, y + 82, MUTED);
            } else {
                int cols = 2, gap = 12, cardW = (w - gap) / 2;
                for (int i = 0; i < Math.min(owned.size(), 8); i++) {
                    JsonObject item = owned.get(i).getAsJsonObject();
                    int col = i % cols, row = i / cols;
                    int cx = x + col * (cardW + gap), cy = y + row * 76;
                    panel(g, cx, cy, cardW, 64, PANEL_ALT);
                    label(g, shorten(string(item, "name", "Cosmetic"), 24), cx + 14, cy + 15, TEXT);
                    label(g, integer(item, "equipped", 0) == 1 ? "EQUIPPED" : "OWNED",
                            cx + 14, cy + 38, ACCENT);
                }
            }
        } else if (page == Page.SETTINGS) {
            panel(g, x, y, w, 206, PANEL_ALT);
            label(g, "SERVICE CONNECTION", x + 18, y + 18, ACCENT);
            label(g, "Public API URL", x + 18, y + 52, TEXT);
            label(g, "Set the public HTTPS address for your Rovian bot.", x + 18, y + 72, MUTED);
            label(g, "CONNECTION STATUS", x + 18, y + 133, MUTED);
            label(g, shorten(RovianApi.status(), 88), x + 18, y + 155, TEXT);
        }

        label(g, shorten(RovianApi.status(), 88), px + 20, py + ph - 20, MUTED);
        super.render(g, mouseX, mouseY, partialTick);
    }

    private String pageTitle() {
        return switch (page) {
            case HOME -> "Overview";
            case PROFILE -> "My account";
            case SHOP -> "Jems store";
            case COSMETICS -> "Collection";
            case SETTINGS -> "Settings";
        };
    }

    private String pageSubtitle() {
        return switch (page) {
            case HOME -> "Your Rovian dashboard";
            case PROFILE -> "Minecraft identity and Discord connection";
            case SHOP -> "Cosmetics and account upgrades";
            case COSMETICS -> "Everything you've collected";
            case SETTINGS -> "Client preferences and services";
        };
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
