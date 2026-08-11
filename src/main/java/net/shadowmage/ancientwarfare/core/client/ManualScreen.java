package net.shadowmage.ancientwarfare.core.client;

import java.io.BufferedReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.registries.BuiltInRegistries;
import net.shadowmage.ancientwarfare.core.AncientWarfareCore;
import net.shadowmage.ancientwarfare.core.menu.ManualMenu;

public class ManualScreen extends AbstractContainerScreen<ManualMenu> {
    private static final ResourceLocation MANUAL_TEXTURE = new ResourceLocation(AncientWarfareCore.MOD_ID, "textures/gui/manual.png");
    private static final String INITIAL_CATEGORY = "table_of_contents";
    private static final int BOOK_WIDTH = 412;
    private static final int BOOK_HEIGHT = 254;
    private static final int PAGE_WIDTH = BOOK_WIDTH / 2;
    private static final int PAGE_TEXT_WIDTH = 174;
    private static final int PAGE_TEXT_HEIGHT = 214;
    private static final int LINE_HEIGHT = 10;
    private final List<LinkArea> links = new ArrayList<>();
    private List<PageContent> pages = Collections.emptyList();
    private String currentCategory = INITIAL_CATEGORY;
    private String previousCategory = INITIAL_CATEGORY;
    private int pageIndex;

    public ManualScreen(ManualMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = BOOK_WIDTH;
        this.imageHeight = BOOK_HEIGHT;
        this.titleLabelX = 1000;
        this.inventoryLabelY = 1000;
    }

    @Override
    protected void init() {
        super.init();
        loadCategory(INITIAL_CATEGORY, false);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        graphics.blit(MANUAL_TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight, 512, 512);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        links.clear();
        renderPage(graphics, pageIndex, leftPos + 22, topPos + 18, mouseX, mouseY);
        renderPage(graphics, pageIndex + 1, leftPos + PAGE_WIDTH + 22, topPos + 18, mouseX, mouseY);
        renderFooter(graphics);
        renderTooltip(graphics, mouseX, mouseY);
    }

    private void renderFooter(GuiGraphics graphics) {
        graphics.drawString(font, Integer.toString(pageIndex + 1), leftPos + 103, topPos + 229, 0x777777, false);
        graphics.drawString(font, Integer.toString(pageIndex + 2), leftPos + 302, topPos + 229, 0x777777, false);
        if (!currentCategory.equals(INITIAL_CATEGORY)) {
            graphics.drawString(font, "<", leftPos - 6, topPos + 4, 0x777777, false);
        }
        if (pageIndex > 0) {
            graphics.drawString(font, "<", leftPos + 374, topPos + 231, 0x777777, false);
        }
        if (pageIndex + 2 < pages.size()) {
            graphics.drawString(font, ">", leftPos + 393, topPos + 231, 0x777777, false);
        }
    }

    private void renderPage(GuiGraphics graphics, int index, int x, int y, int mouseX, int mouseY) {
        if (index < 0 || index >= pages.size()) {
            return;
        }
        int cursorY = y;
        for (ManualElement element : pages.get(index).elements()) {
            if (element instanceof TextElement text) {
                int color = text.link() == null ? 0x111111 : 0x333333;
                for (String line : text.lines()) {
                    graphics.drawString(font, line, x, cursorY, color, false);
                    if (text.link() != null) {
                        links.add(new LinkArea(x, cursorY, font.width(line), LINE_HEIGHT, text.link()));
                    }
                    cursorY += LINE_HEIGHT;
                }
                cursorY += text.gap();
            } else if (element instanceof ItemElement item) {
                graphics.renderItem(item.stack(), x, cursorY);
                cursorY += 22;
            }
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            if (!currentCategory.equals(INITIAL_CATEGORY) && mouseX >= leftPos - 8 && mouseX <= leftPos + 8 && mouseY >= topPos && mouseY <= topPos + 20) {
                loadCategory(previousCategory, false);
                return true;
            }
            if (mouseY >= topPos + 226 && mouseY <= topPos + 248) {
                if (mouseX >= leftPos + 368 && mouseX <= leftPos + 386 && pageIndex > 0) {
                    pageIndex = Math.max(0, pageIndex - 2);
                    return true;
                }
                if (mouseX >= leftPos + 388 && mouseX <= leftPos + 408 && pageIndex + 2 < pages.size()) {
                    pageIndex += 2;
                    return true;
                }
            }
            for (LinkArea link : links) {
                if (link.contains(mouseX, mouseY)) {
                    loadCategory(link.category(), true);
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void loadCategory(String category, boolean rememberPrevious) {
        if (rememberPrevious) {
            previousCategory = currentCategory;
        }
        currentCategory = category;
        pageIndex = 0;
        pages = paginate(readElements(category));
    }

    private List<ManualElement> readElements(String category) {
        ResourceLocation location = new ResourceLocation(AncientWarfareCore.MOD_ID, "registry/manual/en_us/" + category + ".json");
        Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(location);
        if (resource.isEmpty()) {
            return List.of(new TextElement(List.of("Missing manual category: " + category), null, 2));
        }
        try (BufferedReader reader = resource.get().openAsReader()) {
            JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
            JsonArray content = GsonHelper.getAsJsonArray(root, "content", new JsonArray());
            List<ManualElement> elements = new ArrayList<>();
            for (JsonElement jsonElement : content) {
                JsonObject object = jsonElement.getAsJsonObject();
                String type = GsonHelper.getAsString(object, "content_type", "text");
                if (type.equals("toc_list")) {
                    JsonArray items = GsonHelper.getAsJsonArray(object, "items", new JsonArray());
                    for (JsonElement itemElement : items) {
                        JsonObject item = itemElement.getAsJsonObject();
                        elements.add(new TextElement(wrap(GsonHelper.getAsString(item, "text", ""), PAGE_TEXT_WIDTH), GsonHelper.getAsString(item, "category_link", ""), 8));
                    }
                } else if (type.equals("heading")) {
                    elements.add(new TextElement(wrap(GsonHelper.getAsString(object, "text", ""), PAGE_TEXT_WIDTH), null, 8));
                } else if (type.equals("text")) {
                    elements.add(new TextElement(wrap(GsonHelper.getAsString(object, "text", ""), PAGE_TEXT_WIDTH), null, 2));
                } else if (type.equals("item")) {
                    ItemStack stack = readItemStack(object);
                    if (!stack.isEmpty()) {
                        elements.add(new ItemElement(stack));
                    }
                }
            }
            return elements;
        } catch (Exception e) {
            AncientWarfareCore.LOG.warn("Failed to read manual category {}", category, e);
            return List.of(new TextElement(List.of("Failed to read manual category: " + category), null, 2));
        }
    }


    private void renderImage(GuiGraphics graphics, ImageElement image, int x, int y) {
        graphics.blit(image.texture(), x, y, 0.0F, 0.0F, image.scaledWidth(), image.scaledHeight(), image.scaledWidth(), image.scaledHeight());
    }

    private ImageElement readImageElement(JsonObject object) {
        String rawPath = GsonHelper.getAsString(object, "path", "");
        int sourceWidth = Math.max(1, GsonHelper.getAsInt(object, "width", PAGE_TEXT_WIDTH));
        int sourceHeight = Math.max(1, GsonHelper.getAsInt(object, "height", PAGE_TEXT_WIDTH));
        float scale = Math.min(1.0F, (float) PAGE_TEXT_WIDTH / sourceWidth);
        int scaledWidth = Math.max(1, (int) (sourceWidth * scale));
        int scaledHeight = Math.max(1, (int) (sourceHeight * scale));
        String normalized = rawPath.replaceFirst("^/", "").replace('\\', '/');
        if (normalized.toLowerCase(java.util.Locale.ROOT).endsWith(".jpg") || normalized.toLowerCase(java.util.Locale.ROOT).endsWith(".jpeg")) {
            normalized = normalized.substring(0, normalized.lastIndexOf('.')) + ".png";
        }
        ResourceLocation texture = new ResourceLocation(AncientWarfareCore.MOD_ID, "registry/manual/" + normalized);
        return new ImageElement(texture, scaledWidth, scaledHeight);
    }
    private ItemStack readItemStack(JsonObject object) {
        if (object.has("name")) {
            return stackFromName(GsonHelper.getAsString(object, "name"));
        }
        if (object.has("items")) {
            JsonArray items = GsonHelper.getAsJsonArray(object, "items");
            if (!items.isEmpty()) {
                return stackFromName(GsonHelper.getAsString(items.get(0).getAsJsonObject(), "name", ""));
            }
        }
        return ItemStack.EMPTY;
    }

    private ItemStack stackFromName(String name) {
        if (name == null || name.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ResourceLocation id = ResourceLocation.tryParse(name);
        if (id == null || !BuiltInRegistries.ITEM.containsKey(id)) {
            return ItemStack.EMPTY;
        }
        return new ItemStack(BuiltInRegistries.ITEM.get(id));
    }

    private List<PageContent> paginate(List<ManualElement> elements) {
        List<PageContent> result = new ArrayList<>();
        List<ManualElement> current = new ArrayList<>();
        int used = 0;
        for (ManualElement element : elements) {
            int height = element.height();
            if (!current.isEmpty() && used + height > PAGE_TEXT_HEIGHT) {
                result.add(new PageContent(List.copyOf(current)));
                current.clear();
                used = 0;
            }
            current.add(element);
            used += height;
        }
        result.add(new PageContent(List.copyOf(current)));
        if (result.size() % 2 != 0) {
            result.add(new PageContent(List.of()));
        }
        return result;
    }

    private List<String> wrap(String text, int width) {
        List<String> lines = new ArrayList<>();
        for (String paragraph : text.replace("\r", "").split("\n")) {
            if (paragraph.isBlank()) {
                lines.add("");
                continue;
            }
            StringBuilder line = new StringBuilder();
            for (String word : paragraph.split(" ")) {
                String candidate = line.isEmpty() ? word : line + " " + word;
                if (!line.isEmpty() && font.width(candidate) > width) {
                    lines.add(line.toString());
                    line = new StringBuilder(word);
                } else {
                    line = new StringBuilder(candidate);
                }
            }
            if (!line.isEmpty()) {
                lines.add(line.toString());
            }
        }
        return lines;
    }
    private sealed interface ManualElement permits TextElement, ItemElement, ImageElement {
        int height();
    }

    private record TextElement(List<String> lines, String link, int gap) implements ManualElement {
        @Override
        public int height() {
            return lines.size() * LINE_HEIGHT + gap;
        }
    }

    private record ItemElement(ItemStack stack) implements ManualElement {
        @Override
        public int height() {
            return 22;
        }
    }


    private record ImageElement(ResourceLocation texture, int scaledWidth, int scaledHeight) implements ManualElement {
        @Override
        public int height() {
            return scaledHeight + 6;
        }
    }
    private record PageContent(List<ManualElement> elements) {}

    private record LinkArea(int x, int y, int width, int height, String category) {
        private boolean contains(double mouseX, double mouseY) {
            return mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + height;
        }
    }
}