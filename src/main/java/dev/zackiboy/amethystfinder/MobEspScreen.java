package dev.zackiboy.amethystfinder;

import java.util.List;
import java.util.Locale;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Searchable, paginated list for choosing which mob types Mob ESP highlights. */
public final class MobEspScreen extends Screen {
    private static final int PAGE_SIZE = 9;
    private final int page;
    private final String filter;
    private List<MobEspConfig.MobEntry> visibleEntries = List.of();
    private EditBox searchInput;

    public MobEspScreen() {
        this(0, "");
    }

    private MobEspScreen(int page, String filter) {
        super(Component.literal("Shadow Client - Mob ESP"));
        this.page = Math.max(0, page);
        this.filter = filter;
    }

    private List<MobEspConfig.MobEntry> filteredMobs() {
        if (filter.isBlank()) return MobEspConfig.entries();
        String query = filter.toLowerCase(Locale.ROOT);
        return MobEspConfig.entries().stream()
                .filter(entry -> entry.id().toLowerCase(Locale.ROOT).contains(query))
                .toList();
    }

    @Override
    protected void init() {
        int left = this.width / 2 - 190;
        List<MobEspConfig.MobEntry> filtered = filteredMobs();
        int pageCount = Math.max(1, (filtered.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        int safePage = Math.min(page, pageCount - 1);
        int start = safePage * PAGE_SIZE;
        int end = Math.min(start + PAGE_SIZE, filtered.size());
        visibleEntries = filtered.subList(start, end);

        searchInput = new EditBox(this.font, left, 42, 215, 20,
                Component.literal("Search mobs"));
        searchInput.setMaxLength(64);
        searchInput.setValue(filter);
        searchInput.setHint(Component.literal("Search mob ID"));
        addRenderableWidget(searchInput);

        addRenderableWidget(Button.builder(Component.literal("Search"), button ->
                        Minecraft.getInstance().setScreen(
                                new MobEspScreen(0, searchInput.getValue().trim())))
                .bounds(left + 220, 42, 94, 20).build());

        for (int i = 0; i < visibleEntries.size(); i++) {
            MobEspConfig.MobEntry entry = visibleEntries.get(i);
            int y = 78 + i * 22;
            boolean enabled = MobEspConfig.isEnabled(entry.id());
            addRenderableWidget(Button.builder(
                    Component.literal(enabled ? "ON" : "OFF"),
                    button -> {
                        MobEspConfig.toggle(entry.id());
                        Minecraft.getInstance().setScreen(new MobEspScreen(safePage, filter));
                    }).bounds(left, y, 48, 20).build());
        }

        addRenderableWidget(Button.builder(Component.literal("Previous"), button ->
                        Minecraft.getInstance().setScreen(
                                new MobEspScreen(Math.max(0, safePage - 1), filter)))
                .bounds(left, this.height - 38, 85, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Next"), button ->
                        Minecraft.getInstance().setScreen(
                                new MobEspScreen(Math.min(pageCount - 1, safePage + 1), filter)))
                .bounds(left + 90, this.height - 38, 70, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Done"),
                        button -> Minecraft.getInstance().setScreen(new AmethystFinderHudLayoutScreen()))
                .bounds(left + 239, this.height - 38, 75, 20).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        try {
            super.render(graphics, mouseX, mouseY, partialTick);
            int left = this.width / 2 - 190;
            graphics.drawCenteredString(this.font, this.title, this.width / 2, 18, 0xFFFFFF);
            graphics.drawString(this.font, "Choose which loaded mobs receive ESP highlighting.",
                    left, 30, 0xB8B8B8);

            for (int i = 0; i < visibleEntries.size(); i++) {
                MobEspConfig.MobEntry entry = visibleEntries.get(i);
                int y = 84 + i * 22;
                String id = entry.id();
                if (id.length() > 34) id = id.substring(0, 31) + "...";
                int colour = MobEspConfig.isEnabled(entry.id()) ? 0xFFFFFF : 0x888888;
                graphics.drawString(this.font, id, left + 58, y + 5, colour);
            }

            int count = filteredMobs().size();
            int pageCount = Math.max(1, (count + PAGE_SIZE - 1) / PAGE_SIZE);
            graphics.drawString(this.font,
                    "Page " + (Math.min(page, pageCount - 1) + 1) + " / " + pageCount
                            + "   Mobs: " + count,
                    left + 170, this.height - 32, 0xB8B8B8);
        } catch (Throwable error) {
            AmethystFinderNavigator.showError(error);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
