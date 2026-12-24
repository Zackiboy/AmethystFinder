package dev.zackiboy.amethystfinder;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Editable list of player names with status from the current server tab list. */
public final class PlayerBoardScreen extends Screen {
    private static final int ROW_HEIGHT = 25;
    private final Screen parent;
    private final int requestedPage;
    private final String notice;
    private EditBox nameInput;
    private int visibleRows;
    private int page;

    public PlayerBoardScreen(Screen parent) {
        this(parent, 0, "");
    }

    private PlayerBoardScreen(Screen parent, int page, String notice) {
        super(Component.literal("Shadow Client Player Board"));
        this.parent = parent;
        this.requestedPage = Math.max(0, page);
        this.notice = notice == null ? "" : notice;
    }

    public static void open(Screen parent) {
        Minecraft.getInstance().setScreen(new PlayerBoardScreen(parent));
    }

    public static boolean isOpen() {
        Minecraft client = Minecraft.getInstance();
        return client != null && client.screen instanceof PlayerBoardScreen;
    }

    @Override
    protected void init() {
        int panelWidth = Math.min(460, Math.max(260, this.width - 24));
        int left = (this.width - panelWidth) / 2;
        int top = 24;

        nameInput = new EditBox(this.font, left + 18, top + 43,
                Math.max(100, panelWidth - 118), 20, Component.literal("Player name"));
        nameInput.setMaxLength(16);
        nameInput.setHint(Component.literal("Minecraft username"));
        addRenderableWidget(nameInput);

        addRenderableWidget(Button.builder(Component.literal("Add"), button -> addPlayer())
                .bounds(left + panelWidth - 90, top + 43, 72, 20).build());

        visibleRows = Math.max(1, Math.min(12, (this.height - 176) / ROW_HEIGHT));
        List<String> names = PlayerBoardConfig.getPlayers();
        int pageCount = Math.max(1, (names.size() + visibleRows - 1) / visibleRows);
        page = Math.min(requestedPage, pageCount - 1);
        int start = page * visibleRows;
        int end = Math.min(names.size(), start + visibleRows);
        int rowY = top + 101;

        for (int i = start; i < end; i++) {
            String name = names.get(i);
            int y = rowY + (i - start) * ROW_HEIGHT;
            addRenderableWidget(Button.builder(Component.literal("Remove"),
                            button -> removePlayer(name))
                    .bounds(left + panelWidth - 82, y - 2, 64, 20).build());
        }

        if (pageCount > 1) {
            addRenderableWidget(Button.builder(Component.literal("Previous"),
                            button -> changePage(page - 1))
                    .bounds(left + 18, this.height - 48, 82, 20).build());
            addRenderableWidget(Button.builder(Component.literal("Next"),
                            button -> changePage(page + 1))
                    .bounds(left + 108, this.height - 48, 82, 20).build());
        }

        addRenderableWidget(Button.builder(Component.literal("Close"),
                        button -> onClose())
                .bounds(this.width - 94, this.height - 48, 76, 20).build());
    }

    private void addPlayer() {
        String name = nameInput.getValue().trim();
        boolean added = PlayerBoardConfig.addPlayer(name);
        String message = added ? "Added " + name : "Invalid, duplicate, or full (max 50) name list.";
        Minecraft.getInstance().setScreen(new PlayerBoardScreen(parent, page, message));
    }

    private void removePlayer(String name) {
        PlayerBoardConfig.removePlayer(name);
        Minecraft.getInstance().setScreen(new PlayerBoardScreen(parent, page, "Removed " + name));
    }

    private void changePage(int nextPage) {
        Minecraft.getInstance().setScreen(new PlayerBoardScreen(parent, nextPage, notice));
    }

    private Set<String> onlineNames(Minecraft client) {
        Set<String> online = new HashSet<>();
        if (client.getConnection() == null) return online;
        for (String name : PlayerBoardConfig.getPlayers()) {
            if (client.getConnection().getPlayerInfoIgnoreCase(name) != null) {
                online.add(name.toLowerCase(Locale.ROOT));
            }
        }
        return online;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        AmethystFinderUiConfig.Theme theme = AmethystFinderUiConfig.theme();
        graphics.fill(0, 0, this.width, this.height, 0xB8000000);

        int panelWidth = Math.min(460, Math.max(260, this.width - 24));
        int left = (this.width - panelWidth) / 2;
        int top = 24;
        graphics.fill(left, top, left + panelWidth, this.height - 20, theme.panel());
        graphics.fill(left, top, left + panelWidth, top + 3, theme.accent());

        graphics.drawCenteredString(this.font, "PLAYER BOARD", this.width / 2, top + 12,
                theme.text());
        Minecraft client = Minecraft.getInstance();
        String server = client.getCurrentServer() == null
                ? (client.level == null ? "Not connected" : "Singleplayer / LAN world")
                : client.getCurrentServer().ip;
        graphics.drawCenteredString(this.font, "Current connection: " + server,
                this.width / 2, top + 29, theme.muted());
        graphics.drawString(this.font, "ADD PLAYER", left + 18, top + 34, theme.accentSecondary());

        graphics.drawString(this.font, "PLAYER", left + 18, top + 83, theme.accentSecondary());
        graphics.drawString(this.font, "CURRENT SERVER STATUS",
                left + Math.max(120, panelWidth / 2), top + 83, theme.accentSecondary());

        List<String> names = PlayerBoardConfig.getPlayers();
        Set<String> online = onlineNames(client);
        boolean connected = client.getConnection() != null;
        int start = page * visibleRows;
        int end = Math.min(names.size(), start + visibleRows);
        int rowY = top + 101;

        for (int i = start; i < end; i++) {
            String name = names.get(i);
            int y = rowY + (i - start) * ROW_HEIGHT;
            graphics.fill(left + 12, y - 4, left + panelWidth - 12, y + 18,
                    (i % 2 == 0) ? 0x252F2F2F : 0x14000000);
            graphics.drawString(this.font, name, left + 20, y + 2, theme.text());
            String state = !connected ? "NOT CONNECTED"
                    : online.contains(name.toLowerCase(Locale.ROOT)) ? "ONLINE" : "OFFLINE";
            int colour = "ONLINE".equals(state) ? 0xFF61E69A : theme.muted();
            graphics.drawString(this.font, state,
                    left + Math.max(120, panelWidth / 2), y + 2, colour);
        }

        if (names.isEmpty()) {
            graphics.drawCenteredString(this.font, "No players saved yet. Add a name above.",
                    this.width / 2, rowY + 8, theme.muted());
        }

        if (!notice.isEmpty()) {
            graphics.drawCenteredString(this.font, notice, this.width / 2,
                    this.height - 72, theme.accentSecondary());
        }
        graphics.drawCenteredString(this.font,
                "Online status is read from this server's player list only.",
                this.width / 2, this.height - 28, theme.muted());

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean keyPressed(net.minecraft.client.input.KeyEvent event) {
        if (event.key() == org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE) {
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
