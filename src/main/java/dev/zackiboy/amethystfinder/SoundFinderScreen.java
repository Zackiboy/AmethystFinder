package dev.zackiboy.amethystfinder;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Searchable catalogue of sound events that the client can listen for. */
public final class SoundFinderScreen extends Screen {
    private static final int PAGE_SIZE = 8;

    private final int page;
    private final String filter;
    private final List<String> visibleIds = new ArrayList<>();
    private EditBox searchInput;

    public SoundFinderScreen() {
        this(0, "");
    }

    private SoundFinderScreen(int page, String filter) {
        super(Component.literal("Sound Finder"));
        this.page = Math.max(0, page);
        this.filter = filter;
    }

    private List<String> filteredIds() {
        List<String> ids = SoundFinderConfig.getSoundIds();
        if (filter.isBlank()) {
            return ids;
        }
        String query = filter.toLowerCase(Locale.ROOT);
        return ids.stream().filter(id -> id.toLowerCase(Locale.ROOT).contains(query)).toList();
    }

    @Override
    protected void init() {
        int left = this.width / 2 - 205;
        List<String> filtered = filteredIds();
        int pageCount = Math.max(1, (filtered.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        int safePage = Math.min(page, pageCount - 1);
        int start = safePage * PAGE_SIZE;
        int end = Math.min(start + PAGE_SIZE, filtered.size());

        visibleIds.clear();
        visibleIds.addAll(filtered.subList(start, end));

        searchInput = new EditBox(this.font, left, 44, 250, 20,
                Component.literal("Search sound IDs"));
        searchInput.setMaxLength(80);
        searchInput.setValue(filter);
        searchInput.setHint(Component.literal("Search sound IDs"));
        addRenderableWidget(searchInput);

        addRenderableWidget(Button.builder(Component.literal("Search"), button ->
                        Minecraft.getInstance().setScreen(
                                new SoundFinderScreen(0, searchInput.getValue().trim())))
                .bounds(left + 255, 44, 90, 20).build());

        int presetY = 70;
        addRenderableWidget(Button.builder(Component.literal("Notes"), button -> applyPreset(
                        SoundFinderConfig.Preset.NOTE_BLOCKS))
                .bounds(left, presetY, 62, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Containers"), button -> applyPreset(
                        SoundFinderConfig.Preset.CONTAINERS))
                .bounds(left + 66, presetY, 88, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Interactables"), button -> applyPreset(
                        SoundFinderConfig.Preset.INTERACTABLES))
                .bounds(left + 158, presetY, 96, 20).build());
        addRenderableWidget(Button.builder(Component.literal("All"), button -> {
                    SoundFinderConfig.setAll(true);
                    Minecraft.getInstance().setScreen(new SoundFinderScreen(safePage, filter));
                }).bounds(left + 258, presetY, 42, 20).build());
        addRenderableWidget(Button.builder(Component.literal("None"), button -> {
                    SoundFinderConfig.setAll(false);
                    Minecraft.getInstance().setScreen(new SoundFinderScreen(safePage, filter));
                }).bounds(left + 304, presetY, 48, 20).build());

        for (int i = 0; i < visibleIds.size(); i++) {
            String id = visibleIds.get(i);
            int y = 100 + i * 22;
            boolean enabled = SoundFinderConfig.isEnabled(id);

            addRenderableWidget(Button.builder(Component.literal(enabled ? "ON" : "OFF"), button -> {
                        SoundFinderConfig.setEnabled(id, !SoundFinderConfig.isEnabled(id));
                        Minecraft.getInstance().setScreen(
                                new SoundFinderScreen(safePage, filter));
                    }).bounds(left, y, 48, 20).build());
        }

        addRenderableWidget(Button.builder(Component.literal("Previous"), button ->
                        Minecraft.getInstance().setScreen(
                                new SoundFinderScreen(Math.max(0, safePage - 1), filter)))
                .bounds(left, this.height - 34, 85, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Next"), button ->
                        Minecraft.getInstance().setScreen(
                                new SoundFinderScreen(Math.min(pageCount - 1, safePage + 1), filter)))
                .bounds(left + 90, this.height - 34, 70, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Back to menu"),
                        button -> Minecraft.getInstance().setScreen(new AmethystFinderMenuScreen()))
                .bounds(left + 258, this.height - 34, 94, 20).build());
    }

    private void applyPreset(SoundFinderConfig.Preset preset) {
        SoundFinderConfig.applyPreset(preset);
        Minecraft.getInstance().setScreen(new SoundFinderScreen(0, filter));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        try {
            renderContent(graphics, mouseX, mouseY, partialTick);
        } catch (Throwable error) {
            AmethystFinderNavigator.showError(error);
        }
    }

    private void renderContent(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        int left = this.width / 2 - 205;
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 20, 0xFF55DDFF);
        graphics.drawString(this.font,
                "Choose individual sounds. Markers appear only for spatial sounds your client plays.",
                left, 32, 0xB8B8B8);

        for (int i = 0; i < visibleIds.size(); i++) {
            String id = visibleIds.get(i);
            int y = 104 + i * 22;
            int color = SoundFinderConfig.isEnabled(id) ? 0xFFFFFF : 0x888888;
            String display = id.length() > 55 ? id.substring(0, 52) + "..." : id;
            graphics.drawString(this.font, display, left + 56, y + 5, color);
        }

        List<SoundFinderTracker.SoundMarker> recent = SoundFinderTracker.getRecentMarkers();
        graphics.drawString(this.font, "Recent audible events:", left, this.height - 94, 0xFF55DDFF);
        for (int i = 0; i < Math.min(2, recent.size()); i++) {
            SoundFinderTracker.SoundMarker marker = recent.get(i);
            String line = marker.soundId() + "  |  chunk "
                    + marker.chunkX() + ", " + marker.chunkZ()
                    + "  |  block " + marker.position().getX()
                    + ", " + marker.position().getY()
                    + ", " + marker.position().getZ();
            if (line.length() > 100) {
                line = line.substring(0, 97) + "...";
            }
            graphics.drawString(this.font, line, left, this.height - 78 + i * 14, 0xD0D0D0);
        }
        if (recent.isEmpty()) {
            graphics.drawString(this.font, "No selected sound events heard recently.",
                    left, this.height - 76, 0x888888);
        }

        List<String> filtered = filteredIds();
        int pageCount = Math.max(1, (filtered.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        int enabledCount = SoundFinderConfig.getEnabledCount();
        graphics.drawString(this.font, "Page " + (Math.min(page, pageCount - 1) + 1)
                + "/" + pageCount + "  Matches: " + filtered.size()
                + "  Enabled: " + enabledCount,
                left + 170, this.height - 48, 0xB8B8B8);
    }
}
