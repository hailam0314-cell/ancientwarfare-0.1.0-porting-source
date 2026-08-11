package net.shadowmage.ancientwarfare.core.client;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.shadowmage.ancientwarfare.core.common.npc.FactionNpcDefaultsRegistry;
import net.shadowmage.ancientwarfare.core.common.npc.FactionNpcRole;
import net.shadowmage.ancientwarfare.core.forge.AWCoreNetwork;
import net.shadowmage.ancientwarfare.core.menu.AdvancedSpawnerMenu;
import net.shadowmage.ancientwarfare.core.tile.AdvancedSpawnerBlockEntity;

public class AdvancedSpawnerScreen extends AbstractContainerScreen<AdvancedSpawnerMenu> {
    private static final int TEXT_COLOR = 0xFF202020;
    private static final int MUTED_COLOR = 0xFF4B4B4B;
    private static final int INPUT_TEXT_COLOR = 0xFFFFFFFF;
    private static final int PANEL = 0xFFE8E0D2;
    private static final int PANEL_DARK = 0xFFC7BCA9;
    private static final int ROW_HOVER = 0xFFEFE8DC;
    private static final int ROW_SELECTED = 0xFFD5E8C7;
    private static final int DROPDOWN_ROWS = 8;

    private final List<ResourceLocation> entityOptions = new ArrayList<>();
    private final List<String> factionOptions = new ArrayList<>();
    private EditBox entitySearch;
    private EditBox entityNbt;
    private EditBox minToSpawn;
    private EditBox maxToSpawn;
    private EditBox spawnDelay;
    private EditBox playerRange;
    private EditBox mobRange;
    private EditBox spawnRange;
    private EditBox maxNearby;
    private EditBox spawnYOffset;
    private ResourceLocation selectedEntity;
    private String selectedFaction;
    private boolean entityDropdownOpen;
    private boolean factionDropdownOpen;
    private int entityScroll;
    private int factionScroll;
    private boolean lightSensitive;
    private boolean redstoneSensitive;
    private boolean redstoneMode;
    private boolean transparent;
    private boolean debugMode;
    private Button entityButton;
    private Button factionButton;
    private Button lightButton;
    private Button redstoneButton;
    private Button redstoneModeButton;
    private Button transparentButton;
    private Button debugButton;

    public AdvancedSpawnerScreen(AdvancedSpawnerMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        imageWidth = 348;
        imageHeight = 236;
        inventoryLabelY = 10000;
        buildEntityOptions();
        buildFactionOptions();
    }

    @Override
    protected void init() {
        super.init();
        AdvancedSpawnerBlockEntity.AdvancedSpawnerConfig config = menu.getConfig();
        selectedEntity = ResourceLocation.tryParse(config.entityId());
        selectedFaction = config.factionName().isBlank() ? FactionNpcRole.DEFAULT_FACTION : config.factionName();
        lightSensitive = config.lightSensitive();
        redstoneSensitive = config.redstoneSensitive();
        redstoneMode = config.redstoneMode();
        transparent = config.transparent();
        debugMode = config.debugMode();

        entitySearch = addTextBox(leftPos + 12, topPos + 28, 154, selectedEntity == null ? "" : selectedEntity.toString(), 128);
        entityButton = addRenderableWidget(Button.builder(Component.literal("Select Entity"), button -> {
                    entityDropdownOpen = !entityDropdownOpen;
                    factionDropdownOpen = false;
                })
                .bounds(leftPos + 172, topPos + 27, 92, 18)
                .build());
        factionButton = addRenderableWidget(Button.builder(Component.empty(), button -> {
                    factionDropdownOpen = !factionDropdownOpen;
                    entityDropdownOpen = false;
                })
                .bounds(leftPos + 12, topPos + 55, 154, 18)
                .build());
        entityNbt = addTextBox(leftPos + 12, topPos + 202, 322, config.entityNbt(), 2048);

        minToSpawn = addNumberBox(leftPos + 214, topPos + 58, 34, config.minToSpawn(), 3);
        maxToSpawn = addNumberBox(leftPos + 278, topPos + 58, 34, config.maxToSpawn(), 3);
        spawnDelay = addNumberBox(leftPos + 214, topPos + 82, 34, config.spawnDelay(), 5);
        playerRange = addNumberBox(leftPos + 214, topPos + 106, 34, config.playerRange(), 3);
        mobRange = addNumberBox(leftPos + 278, topPos + 106, 34, config.mobRange(), 3);
        spawnRange = addNumberBox(leftPos + 214, topPos + 130, 34, config.spawnRange(), 3);
        maxNearby = addNumberBox(leftPos + 278, topPos + 130, 34, config.maxNearby(), 3);
        spawnYOffset = addSignedNumberBox(leftPos + 214, topPos + 154, 34, config.spawnYOffset(), 4);

        lightButton = addToggle(leftPos + 12, topPos + 82, 80, "Light", lightSensitive, button -> {
            lightSensitive = !lightSensitive;
            refreshToggleLabels();
        });
        redstoneButton = addToggle(leftPos + 98, topPos + 82, 96, "Redstone", redstoneSensitive, button -> {
            redstoneSensitive = !redstoneSensitive;
            refreshToggleLabels();
        });
        redstoneModeButton = addToggle(leftPos + 12, topPos + 106, 122, "Mode", redstoneMode, button -> {
            redstoneMode = !redstoneMode;
            refreshToggleLabels();
        });
        transparentButton = addToggle(leftPos + 12, topPos + 130, 80, "Trans", transparent, button -> {
            transparent = !transparent;
            refreshToggleLabels();
        });
        debugButton = addToggle(leftPos + 98, topPos + 130, 96, "Debug", debugMode, button -> {
            debugMode = !debugMode;
            refreshToggleLabels();
        });

        addRenderableWidget(Button.builder(Component.literal("Save"), button -> save())
                .bounds(leftPos + 214, topPos + 176, 58, 18)
                .build());
        addRenderableWidget(Button.builder(Component.literal("Close"), button -> onClose())
                .bounds(leftPos + 278, topPos + 176, 58, 18)
                .build());
        refreshToggleLabels();
    }

    private void buildEntityOptions() {
        entityOptions.clear();
        BuiltInRegistries.ENTITY_TYPE.entrySet().stream()
                .filter(entry -> entry.getValue().canSerialize())
                .map(entry -> entry.getKey().location())
                .sorted(Comparator.comparing(ResourceLocation::toString))
                .forEach(entityOptions::add);
    }

    private void buildFactionOptions() {
        factionOptions.clear();
        factionOptions.addAll(FactionNpcDefaultsRegistry.factionNames());
        if (!factionOptions.contains(FactionNpcRole.DEFAULT_FACTION)) {
            factionOptions.add(FactionNpcRole.DEFAULT_FACTION);
        }
        factionOptions.sort(Comparator.naturalOrder());
    }

    private EditBox addTextBox(int x, int y, int width, String value, int maxLength) {
        EditBox box = new EditBox(font, x, y, width, 16, Component.empty());
        box.setMaxLength(maxLength);
        box.setTextColor(INPUT_TEXT_COLOR);
        box.setTextColorUneditable(0xFFBFBFBF);
        box.setValue(value);
        return addRenderableWidget(box);
    }

    private EditBox addNumberBox(int x, int y, int width, int value, int maxLength) {
        EditBox box = addTextBox(x, y, width, Integer.toString(value), maxLength);
        box.setFilter(text -> text.isEmpty() || text.matches("[0-9]+"));
        return box;
    }

    private EditBox addSignedNumberBox(int x, int y, int width, int value, int maxLength) {
        EditBox box = addTextBox(x, y, width, Integer.toString(value), maxLength);
        box.setFilter(text -> text.isEmpty() || text.matches("-?[0-9]+"));
        return box;
    }

    private Button addToggle(int x, int y, int width, String label, boolean value, Button.OnPress onPress) {
        return addRenderableWidget(Button.builder(toggleLabel(label, value), onPress)
                .bounds(x, y, width, 18)
                .build());
    }

    private Component toggleLabel(String label, boolean value) {
        return Component.literal(label + ": " + (value ? "On" : "Off"));
    }

    private void refreshToggleLabels() {
        factionButton.setMessage(Component.literal("Faction: " + selectedFaction));
        lightButton.setMessage(toggleLabel("Light", lightSensitive));
        redstoneButton.setMessage(toggleLabel("Redstone", redstoneSensitive));
        redstoneModeButton.setMessage(Component.literal("Mode: " + (redstoneMode ? "Powered" : "Unpowered")));
        transparentButton.setMessage(toggleLabel("Trans", transparent));
        debugButton.setMessage(toggleLabel("Debug", debugMode));
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, PANEL);
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + 20, PANEL_DARK);
        graphics.drawString(font, title, leftPos + 10, topPos + 7, TEXT_COLOR, false);
        drawLabel(graphics, "Entity search", 12, 18);
        drawLabel(graphics, "Faction", 12, 47);
        drawLabel(graphics, "Extra entity NBT", 12, 193);
        drawLabel(graphics, "Count", 214, 49);
        drawLabel(graphics, "to", 254, 62);
        drawLabel(graphics, "Delay", 214, 73);
        drawLabel(graphics, "Player", 214, 97);
        drawLabel(graphics, "Mob", 254, 97);
        drawLabel(graphics, "Spawn", 214, 121);
        drawLabel(graphics, "Nearby", 254, 121);
        drawLabel(graphics, "Y", 214, 145);
    }

    private void renderDropdowns(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.pose().pushPose();
        graphics.pose().translate(0.0F, 0.0F, 400.0F);
        renderEntityDropdown(graphics, mouseX, mouseY);
        renderFactionDropdown(graphics, mouseX, mouseY);
        graphics.pose().popPose();
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
    }

    private void drawLabel(GuiGraphics graphics, String label, int x, int y) {
        graphics.drawString(font, Component.literal(label), leftPos + x, topPos + y, TEXT_COLOR, false);
    }

    private void renderEntityDropdown(GuiGraphics graphics, int mouseX, int mouseY) {
        if (!entityDropdownOpen) {
            return;
        }
        List<ResourceLocation> filtered = filteredEntities();
        int x = leftPos + 12;
        int y = topPos + 48;
        int width = 252;
        renderDropdown(graphics, x, y, width, filtered.size());
        for (int row = 0; row < DROPDOWN_ROWS; row++) {
            int index = entityScroll + row;
            if (index >= filtered.size()) {
                break;
            }
            ResourceLocation id = filtered.get(index);
            renderDropdownRow(graphics, x, y, width, row, id.toString(), id.equals(selectedEntity), mouseX, mouseY);
        }
    }

    private void renderFactionDropdown(GuiGraphics graphics, int mouseX, int mouseY) {
        if (!factionDropdownOpen) {
            return;
        }
        int x = leftPos + 12;
        int y = topPos + 75;
        int width = 154;
        renderDropdown(graphics, x, y, width, factionOptions.size());
        for (int row = 0; row < DROPDOWN_ROWS; row++) {
            int index = factionScroll + row;
            if (index >= factionOptions.size()) {
                break;
            }
            String faction = factionOptions.get(index);
            renderDropdownRow(graphics, x, y, width, row, faction, faction.equals(selectedFaction), mouseX, mouseY);
        }
    }

    private void renderDropdown(GuiGraphics graphics, int x, int y, int width, int size) {
        int rows = Math.min(DROPDOWN_ROWS, size);
        graphics.fill(x - 1, y - 1, x + width + 1, y + rows * 14 + 1, 0xFF3A332B);
        graphics.fill(x, y, x + width, y + rows * 14, 0xFFF8F2E8);
    }

    private void renderDropdownRow(GuiGraphics graphics, int x, int y, int width, int row, String text, boolean selected, int mouseX, int mouseY) {
        int rowY = y + row * 14;
        boolean hovered = mouseX >= x && mouseX < x + width && mouseY >= rowY && mouseY < rowY + 14;
        if (selected || hovered) {
            graphics.fill(x, rowY, x + width, rowY + 14, selected ? ROW_SELECTED : ROW_HOVER);
        }
        graphics.drawString(font, Component.literal(font.plainSubstrByWidth(text, width - 8)), x + 4, rowY + 3, TEXT_COLOR, false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (entityDropdownOpen && selectEntity(mouseX, mouseY)) {
            return true;
        }
        if (factionDropdownOpen && selectFaction(mouseX, mouseY)) {
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private boolean selectEntity(double mouseX, double mouseY) {
        List<ResourceLocation> filtered = filteredEntities();
        int x = leftPos + 12;
        int y = topPos + 48;
        int width = 252;
        int row = dropdownRow(mouseX, mouseY, x, y, width, filtered.size());
        if (row < 0) {
            return false;
        }
        selectedEntity = filtered.get(entityScroll + row);
        entitySearch.setValue(selectedEntity.toString());
        entityDropdownOpen = false;
        return true;
    }

    private boolean selectFaction(double mouseX, double mouseY) {
        int x = leftPos + 12;
        int y = topPos + 75;
        int width = 154;
        int row = dropdownRow(mouseX, mouseY, x, y, width, factionOptions.size());
        if (row < 0) {
            return false;
        }
        selectedFaction = factionOptions.get(factionScroll + row);
        factionDropdownOpen = false;
        refreshToggleLabels();
        return true;
    }

    private int dropdownRow(double mouseX, double mouseY, int x, int y, int width, int size) {
        int rows = Math.min(DROPDOWN_ROWS, size);
        if (mouseX < x || mouseX >= x + width || mouseY < y || mouseY >= y + rows * 14) {
            return -1;
        }
        return Math.min(rows - 1, (int) ((mouseY - y) / 14));
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (entityDropdownOpen) {
            entityScroll = scroll(entityScroll, filteredEntities().size(), delta);
            return true;
        }
        if (factionDropdownOpen) {
            factionScroll = scroll(factionScroll, factionOptions.size(), delta);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    private int scroll(int value, int size, double delta) {
        int max = Math.max(0, size - DROPDOWN_ROWS);
        return Math.max(0, Math.min(max, value - (int) Math.signum(delta)));
    }

    private List<ResourceLocation> filteredEntities() {
        String filter = entitySearch == null ? "" : entitySearch.getValue().toLowerCase(Locale.ROOT);
        return entityOptions.stream()
                .filter(id -> filter.isBlank() || id.toString().toLowerCase(Locale.ROOT).contains(filter))
                .toList();
    }

    private void save() {
        ResourceLocation entity = selectedEntity;
        ResourceLocation typed = ResourceLocation.tryParse(entitySearch.getValue());
        if (typed != null && entityOptions.contains(typed)) {
            entity = typed;
        }
        AdvancedSpawnerBlockEntity.AdvancedSpawnerConfig config = new AdvancedSpawnerBlockEntity.AdvancedSpawnerConfig(
                entity == null ? "" : entity.toString(),
                selectedFaction,
                entityNbt.getValue(),
                number(minToSpawn, 1),
                number(maxToSpawn, 1),
                number(spawnDelay, 0),
                number(playerRange, 0),
                number(mobRange, 0),
                number(spawnRange, 0),
                number(maxNearby, 0),
                signedNumber(spawnYOffset, 0),
                lightSensitive,
                redstoneSensitive,
                redstoneMode,
                transparent,
                debugMode);
        AWCoreNetwork.sendSetAdvancedSpawnerConfig(menu.getPos(), config);
        onClose();
    }

    private int number(EditBox box, int fallback) {
        try {
            return Math.max(0, Integer.parseInt(box.getValue()));
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private int signedNumber(EditBox box, int fallback) {
        try {
            return Integer.parseInt(box.getValue());
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderDropdowns(graphics, mouseX, mouseY);
        renderTooltip(graphics, mouseX, mouseY);
    }
}
