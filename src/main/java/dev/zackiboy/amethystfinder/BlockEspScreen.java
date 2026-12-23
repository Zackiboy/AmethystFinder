package dev.zackiboy.amethystfinder;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Block;

/** Searchable, paginated controls for all registered blocks and their outline colours. */
public final class BlockEspScreen extends Screen {
    private static final int PAGE_SIZE = 9;
    private static final List<BlockEntry> BLOCKS = loadBlocks();

    private final int page;
    private final String selectedId;
    private final String filter;
    private final List<BlockEntry> visibleEntries = new ArrayList<>();
    private EditBox colorInput;
    private EditBox searchInput;
    private String errorMessage = "";

    public BlockEspScreen() {
        this(0, "", "");
    }

    private BlockEspScreen(int page, String selectedId, String filter) {
        super(Component.literal("AmethystFinder - Block ESP"));
        this.page = Math.max(0, page);
        this.selectedId = selectedId;
        this.filter = filter;
    }

    private static List<BlockEntry> loadBlocks() {
        List<BlockEntry> entries = new ArrayList<>();
        for (Block block : BuiltInRegistries.BLOCK) {
            entries.add(new BlockEntry(block, BuiltInRegistries.BLOCK.getKey(block).toString()));
        }
        entries.sort(Comparator.comparing(BlockEntry::id));
        return List.copyOf(entries);
    }

    private List<BlockEntry> filteredBlocks() {
        if (filter.isBlank()) {
            return BLOCKS;
        }
        String query = filter.toLowerCase(Locale.ROOT);
        return BLOCKS.stream()
                .filter(entry -> entry.id().toLowerCase(Locale.ROOT).contains(query))
                .toList();
    }

    @Override
    protected void init() {
        int left = this.width / 2 - 190;
        List<BlockEntry> filtered = filteredBlocks();
        int pageCount = Math.max(1, (filtered.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        int safePage = Math.min(page, pageCount - 1);
        int start = safePage * PAGE_SIZE;
        int end = Math.min(start + PAGE_SIZE, filtered.size());

        visibleEntries.clear();
        visibleEntries.addAll(filtered.subList(start, end));

        searchInput = new EditBox(this.font, left, 42, 215, 20,
                Component.literal("Search blocks"));
        searchInput.setMaxLength(64);
        searchInput.setValue(filter);
        searchInput.setHint(Component.literal("Search block ID"));
        addRenderableWidget(searchInput);

        addRenderableWidget(Button.builder(Component.literal("Search"), button ->
                        Minecraft.getInstance().setScreen(
                                new BlockEspScreen(0, selectedId, searchInput.getValue().trim())))
                .bounds(left + 220, 42, 94, 20).build());

        for (int i = 0; i < visibleEntries.size(); i++) {
            BlockEntry entry = visibleEntries.get(i);
            int y = 78 + i * 22;
            boolean enabled = BlockEspConfig.isEnabled(entry.id());
            boolean selected = entry.id().equals(selectedId);

            addRenderableWidget(Button.builder(
                    Component.literal(enabled ? "ON" : "OFF"),
                    button -> {
                        BlockEspConfig.setEnabled(entry.id(), !BlockEspConfig.isEnabled(entry.id()));
                        BlockEspScanner.rescanLoadedChunks();
                        Minecraft.getInstance().setScreen(
                                new BlockEspScreen(safePage, selectedId, filter));
                    }).bounds(left, y, 48, 20).build());

            addRenderableWidget(Button.builder(
                    Component.literal(selected ? "Selected" : "Select"),
                    button -> Minecraft.getInstance().setScreen(
                            new BlockEspScreen(safePage, entry.id(), filter)))
                    .bounds(left + 52, y, 66, 20).build());
        }

        colorInput = new EditBox(this.font, left + 105, this.height - 70, 105, 20,
                Component.literal("ARGB hex colour"));
        colorInput.setMaxLength(8);
        if (!selectedId.isBlank()) {
            colorInput.setValue(String.format("%08X", BlockEspConfig.getColor(selectedId)));
        } else {
            colorInput.setValue("FFFF55CC");
        }
        colorInput.setHint(Component.literal("AARRGGBB"));
        addRenderableWidget(colorInput);

        addRenderableWidget(Button.builder(Component.literal("Apply colour"), button -> applyColor())
                .bounds(left + 214, this.height - 70, 100, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Previous"), button ->
                        Minecraft.getInstance().setScreen(
                                new BlockEspScreen(Math.max(0, safePage - 1), selectedId, filter)))
                .bounds(left, this.height - 38, 85, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Next"), button ->
                        Minecraft.getInstance().setScreen(
                                new BlockEspScreen(Math.min(pageCount - 1, safePage + 1),
                                        selectedId, filter)))
                .bounds(left + 90, this.height - 38, 70, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Done"),
                        button -> Minecraft.getInstance().setScreen(new AmethystFinderHudLayoutScreen()))
                .bounds(left + 239, this.height - 38, 75, 20).build());
    }

    private void applyColor() {
        if (selectedId.isBlank()) {
            errorMessage = "Select a block first.";
            return;
        }

        String hex = colorInput.getValue().trim().replace("#", "");
        try {
            if (hex.length() != 6 && hex.length() != 8) {
                throw new NumberFormatException("Use RRGGBB or AARRGGBB.");
            }

            long parsed = Long.parseLong(hex, 16);
            int argb = hex.length() == 6 ? (int) (0xFF000000L | parsed) : (int) parsed;
            BlockEspConfig.setColor(selectedId, argb);
            BlockEspConfig.setEnabled(selectedId, true);
            BlockEspScanner.rescanLoadedChunks();
            errorMessage = "Colour saved.";
        } catch (NumberFormatException exception) {
            errorMessage = "Invalid hex. Enter RRGGBB or AARRGGBB.";
        }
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
        int left = this.width / 2 - 190;
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 18, 0xFFFFFF);
        graphics.drawString(this.font,
                "Loaded chunks only. Use only where highlighting is permitted.",
                left, 30, 0xB8B8B8);

        for (int i = 0; i < visibleEntries.size(); i++) {
            BlockEntry entry = visibleEntries.get(i);
            int y = 84 + i * 22;
            String id = entry.id();
            if (id.length() > 34) {
                id = id.substring(0, 31) + "...";
            }
            int color = BlockEspConfig.isEnabled(entry.id()) ? 0xFFFFFF : 0x888888;
            graphics.drawString(this.font, id, left + 124, y + 5, color);
        }

        String selectedText = selectedId.isBlank() ? "Selected block: none"
                : "Selected: " + selectedId + "  (RRGGBB or AARRGGBB)";
        graphics.drawString(this.font, selectedText, left, this.height - 88, 0xFFFFFF);
        if (!errorMessage.isEmpty()) {
            graphics.drawString(this.font, errorMessage, left, this.height - 52, 0xFFFF55CC);
        }

        List<BlockEntry> filtered = filteredBlocks();
        int pageCount = Math.max(1, (filtered.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        graphics.drawString(this.font, "Page " + (Math.min(page, pageCount - 1) + 1)
                + " / " + pageCount + "   Matches: " + filtered.size()
                + " / " + BLOCKS.size(),
                left + 170, this.height - 32, 0xB8B8B8);
    }

    private record BlockEntry(Block block, String id) {
    }
}
