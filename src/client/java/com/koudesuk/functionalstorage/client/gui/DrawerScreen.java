package com.koudesuk.functionalstorage.client.gui;

import com.koudesuk.functionalstorage.FunctionalStorage;
import com.koudesuk.functionalstorage.block.tile.CompactingDrawerTile;
import com.koudesuk.functionalstorage.block.tile.DrawerTile;
import com.koudesuk.functionalstorage.block.tile.EnderDrawerTile;
import com.koudesuk.functionalstorage.block.tile.FluidDrawerTile;
import com.koudesuk.functionalstorage.block.tile.SimpleCompactingDrawerTile;
import com.koudesuk.functionalstorage.block.tile.StorageControllerTile;
import com.koudesuk.functionalstorage.inventory.BigInventoryHandler;
import com.koudesuk.functionalstorage.inventory.CompactingInventoryHandler;
import com.koudesuk.functionalstorage.inventory.DrawerMenu;
import com.koudesuk.functionalstorage.inventory.FluidInventoryHandler;
import com.koudesuk.functionalstorage.util.CompactingUtil;
import com.koudesuk.functionalstorage.util.DrawerType;
import com.koudesuk.functionalstorage.util.NumberUtils;
import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.transfer.v1.client.fluid.FluidVariantRendering;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import com.koudesuk.functionalstorage.network.DrawerPriorityPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.apache.commons.lang3.tuple.Pair;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class DrawerScreen extends AbstractContainerScreen<DrawerMenu> {

    // The original draws Titanium's GUI sheet (titanium:textures/gui/background.png), which Fabric does not have.
    // This is the mod's own sheet in the same layout, so a resource pack retextures the whole screen by replacing it
    private static final ResourceLocation BACKGROUND = ResourceLocation.fromNamespaceAndPath(FunctionalStorage.MOD_ID,
            "textures/gui/background.png");
    private static final int SHEET_SIZE = 256;
    // Titanium's DefaultAssetProvider SLOT area
    private static final int SLOT_U = 1;
    private static final int SLOT_V = 185;
    private static final int SLOT_SIZE = 18;

    // Priority of the drawer, sent to the server as it is typed (DrawerPriorityPayload)
    private EditBox priorityBox;

    public DrawerScreen(DrawerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 184;
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);

        int i = (this.width - this.imageWidth) / 2;
        int j = (this.height - this.imageHeight) / 2;

        // The whole panel, player inventory slots included, like Titanium's BasicContainerScreen
        guiGraphics.blit(BACKGROUND, i, j, 0, 0, this.imageWidth, this.imageHeight, SHEET_SIZE, SHEET_SIZE);

        // Render title at top of GUI (centered) - matching Titanium library's approach
        int titleX = i + (this.imageWidth - this.font.width(this.title)) / 2;
        int titleY = j + 6;
        guiGraphics.drawString(this.font, this.title, titleX, titleY, 0x404040, false);

        // Draw Drawer Face Background
        if (this.menu.getTile() instanceof DrawerTile tile) {
            ResourceLocation drawerFace = ResourceLocation.fromNamespaceAndPath(FunctionalStorage.MOD_ID,
                    "textures/block/"
                            + tile.getWoodType().getName() + "_front_" + tile.getDrawerType().getSlots() + ".png");
            guiGraphics.blit(drawerFace, i + 64, j + 16, 0, 0, 48, 48, 48, 48);
        } else if (this.menu.getTile() instanceof FluidDrawerTile fluidTile) {
            // Draw Fluid Drawer Face Background
            String slotSuffix = fluidTile.getDrawerType().getSlots() == 1 ? ""
                    : "_" + fluidTile.getDrawerType().getSlots();
            ResourceLocation drawerFace = ResourceLocation.fromNamespaceAndPath(FunctionalStorage.MOD_ID,
                    "textures/block/fluid_front" + slotSuffix + ".png");
            guiGraphics.blit(drawerFace, i + 64, j + 16, 0, 0, 48, 48, 48, 48);
        } else if (this.menu.getTile() instanceof CompactingDrawerTile) {
            // Draw Compacting Drawer Face Background (3-slot)
            boolean isFramed = this.menu
                    .getTile() instanceof com.koudesuk.functionalstorage.block.tile.FramedCompactingDrawerTile;
            ResourceLocation drawerFace = ResourceLocation.fromNamespaceAndPath(FunctionalStorage.MOD_ID,
                    isFramed ? "textures/block/framed_front_compacting.png"
                            : "textures/block/compacting_drawer_front.png");
            guiGraphics.blit(drawerFace, i + 64, j + 16, 0, 0, 48, 48, 48, 48);
        } else if (this.menu.getTile() instanceof SimpleCompactingDrawerTile) {
            // Draw Simple Compacting Drawer Face Background (2-slot)
            boolean isFramed = this.menu
                    .getTile() instanceof com.koudesuk.functionalstorage.block.tile.FramedSimpleCompactingDrawerTile;
            ResourceLocation drawerFace = ResourceLocation.fromNamespaceAndPath(FunctionalStorage.MOD_ID,
                    isFramed ? "textures/block/framed_front_compacting.png"
                            : "textures/block/simple_compacting_drawer_front.png");
            guiGraphics.blit(drawerFace, i + 64, j + 16, 0, 0, 48, 48, 48, 48);
        } else if (this.menu.getTile() instanceof EnderDrawerTile) {
            // Draw Ender Drawer Face Background
            ResourceLocation drawerFace = ResourceLocation.fromNamespaceAndPath(FunctionalStorage.MOD_ID,
                    "textures/block/ender_front.png");
            guiGraphics.blit(drawerFace, i + 64, j + 16, 0, 0, 48, 48, 48, 48);
        }

        // Draw Slot Backgrounds for Upgrades
        int storageSlotCount = this.menu.getStorageSlotCount();
        for (int k = 0; k < storageSlotCount; k++) {
            drawSlotBackground(guiGraphics, i + 10 + k * 18, j + 70);
        }

        // Utility slots (only for regular drawers, not Storage Controller)
        if (!(this.menu.getTile() instanceof StorageControllerTile)) {
            int utilitySlotCount = this.menu.getUtilitySlotCount();
            for (int k = 0; k < utilitySlotCount; k++) {
                drawSlotBackground(guiGraphics, i + 114 + k * 18, j + 70);
            }
        }
    }

    // The slot frame sits one pixel up and left of the slot, as Titanium's SlotsScreenAddon draws it
    private void drawSlotBackground(GuiGraphics guiGraphics, int x, int y) {
        guiGraphics.blit(BACKGROUND, x - 1, y - 1, SLOT_U, SLOT_V, SLOT_SIZE, SLOT_SIZE, SHEET_SIZE, SHEET_SIZE);
    }

    @Override
    protected void init() {
        super.init();
        // The original's DrawerPriorityGuiAddon; controllers are never sorted, so they get none
        if (this.menu.getTile() instanceof StorageControllerTile)
            return;
        priorityBox = new EditBox(this.font, leftPos + 115, topPos + 30, 50, 16,
                Component.translatable("gui.functionalstorage.priority"));
        priorityBox.setBordered(true);
        priorityBox.setMaxLength(9);
        priorityBox.setFilter(value -> value.chars().allMatch(Character::isDigit));
        priorityBox.setValue(String.valueOf(this.menu.getTile().getPriority()));
        priorityBox.setResponder(this::onPriorityChanged);
        addRenderableWidget(priorityBox);
    }

    private void onPriorityChanged(String value) {
        if (ClientPlayNetworking.canSend(DrawerPriorityPayload.TYPE))
            ClientPlayNetworking.send(new DrawerPriorityPayload(this.menu.getTile().getBlockPos(),
                    value.isEmpty() ? 0 : Integer.parseInt(value)));
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        // Typing in the priority box must not close the screen with the inventory key, like the anvil
        if (priorityBox != null && keyCode != org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE
                && (priorityBox.keyPressed(keyCode, scanCode, modifiers) || priorityBox.canConsumeInput()))
            return true;
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        if (priorityBox != null)
            guiGraphics.drawString(this.font, Component.translatable("gui.functionalstorage.priority"), 114, 20,
                    ChatFormatting.DARK_GRAY.getColor(), false);
        if (this.menu.getTile() instanceof StorageControllerTile) {
            guiGraphics.drawString(this.font, Component.translatable("gui.functionalstorage.storage_range"), 10, 59,
                    ChatFormatting.DARK_GRAY.getColor(), false);
        } else if (this.menu.getTile() instanceof EnderDrawerTile) {
            // Ender Drawer has no storage upgrade slots, only utility
            guiGraphics.drawString(this.font, Component.translatable("gui.functionalstorage.utility"), 114, 59,
                    ChatFormatting.DARK_GRAY.getColor(), false);
        } else {
            guiGraphics.drawString(this.font, Component.translatable("gui.functionalstorage.storage"), 10, 59,
                    ChatFormatting.DARK_GRAY.getColor(), false);

            guiGraphics.drawString(this.font, Component.translatable("gui.functionalstorage.utility"), 114, 59,
                    ChatFormatting.DARK_GRAY.getColor(), false);
        }

        guiGraphics.drawString(this.font, Component.translatable("key.categories.inventory"), 8, 92,
                ChatFormatting.DARK_GRAY.getColor(), false);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);

        // Render Item Drawer Contents
        if (this.menu.getTile() instanceof DrawerTile tile) {
            renderItemDrawerContents(guiGraphics, tile);
            renderItemDrawerTooltip(guiGraphics, tile, mouseX, mouseY);
        }
        // Render Fluid Drawer Contents
        else if (this.menu.getTile() instanceof FluidDrawerTile fluidTile) {
            renderFluidDrawerContents(guiGraphics, fluidTile);
            renderFluidDrawerTooltip(guiGraphics, fluidTile, mouseX, mouseY);
        }
        // Render Compacting Drawer Contents (3-slot)
        else if (this.menu.getTile() instanceof CompactingDrawerTile compactingTile) {
            renderCompactingDrawerContents(guiGraphics, compactingTile);
            renderCompactingDrawerTooltip(guiGraphics, compactingTile, mouseX, mouseY);
        }
        // Render Simple Compacting Drawer Contents (2-slot)
        else if (this.menu.getTile() instanceof SimpleCompactingDrawerTile simpleCompactingTile) {
            renderSimpleCompactingDrawerContents(guiGraphics, simpleCompactingTile);
            renderSimpleCompactingDrawerTooltip(guiGraphics, simpleCompactingTile, mouseX, mouseY);
        }
        // Render Ender Drawer Contents (1-slot, uses EnderInventoryHandler)
        else if (this.menu.getTile() instanceof EnderDrawerTile enderTile) {
            renderEnderDrawerContents(guiGraphics, enderTile);
            renderEnderDrawerTooltip(guiGraphics, enderTile, mouseX, mouseY);
        }

        this.renderTooltip(guiGraphics, mouseX, mouseY);
    }

    private void renderItemDrawerContents(GuiGraphics guiGraphics, DrawerTile tile) {
        int i = (this.width - this.imageWidth) / 2;
        int j = (this.height - this.imageHeight) / 2;
        int x = i + 64;
        int y = j + 16;

        DrawerType type = tile.getDrawerType();
        BigInventoryHandler handler = tile.getHandler();

        for (int k = 0; k < type.getSlots(); k++) {
            BigInventoryHandler.BigStack stack = handler.getStoredStacks().get(k);
            if (!stack.getStack().isEmpty()) {
                Pair<Integer, Integer> pos = type.getSlotPosition().apply(k);
                int itemX = x + pos.getLeft();
                int itemY = y + pos.getRight();

                guiGraphics.renderItem(stack.getStack(), itemX, itemY);
                guiGraphics.renderItemDecorations(this.font, stack.getStack(), itemX, itemY, null);

                // Render Amount
                String amount = NumberUtils.getFormatedBigNumber(stack.getAmount()) + "/"
                        + NumberUtils.getFormatedBigNumber(handler.getSlotLimit(k));
                renderAmountText(guiGraphics, itemX + 8, itemY + 12, amount);
            }
        }
    }

    private void renderFluidDrawerContents(GuiGraphics guiGraphics, FluidDrawerTile tile) {
        int i = (this.width - this.imageWidth) / 2;
        int j = (this.height - this.imageHeight) / 2;
        int x = i + 64;
        int y = j + 16;

        DrawerType type = tile.getDrawerType();
        FluidInventoryHandler handler = tile.getHandler();

        for (int k = 0; k < type.getSlots(); k++) {
            FluidVariant resource = handler.getResource(k);
            long amount = handler.getAmount(k);
            long capacity = handler.getSlotLimit(k);

            // Use filterStack when locked and resource is blank
            FluidVariant displayResource = resource;
            if (resource.isBlank() && tile.isLocked()) {
                displayResource = handler.getFilterStack(k);
            }

            if (!displayResource.isBlank()) {
                Pair<Integer, Integer> pos = type.getSlotPosition().apply(k);
                int itemX = x + pos.getLeft();
                int itemY = y + pos.getRight();

                // Render fluid sprite
                TextureAtlasSprite sprite = FluidVariantRendering.getSprite(displayResource);
                if (sprite != null) {
                    int color = FluidVariantRendering.getColor(displayResource);
                    float red = ((color >> 16) & 0xFF) / 255f;
                    float green = ((color >> 8) & 0xFF) / 255f;
                    float blue = (color & 0xFF) / 255f;
                    float alpha = resource.isBlank() ? 0.4f : 1.0f; // Dimmed when locked but empty

                    RenderSystem.setShaderColor(red, green, blue, alpha);
                    RenderSystem.enableBlend();
                    guiGraphics.blit(itemX, itemY, 0, 16, 16, sprite);
                    RenderSystem.disableBlend();
                    RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
                } else if (!displayResource.isBlank()) {
                    // Fallback for fluids without textures (like Milk)
                    // Access raw water_still texture directly from block atlas
                    // to bypass Fabric's biome-dependent coloring
                    TextureAtlasSprite waterSprite = net.minecraft.client.Minecraft.getInstance()
                            .getTextureAtlas(net.minecraft.world.inventory.InventoryMenu.BLOCK_ATLAS)
                            .apply(ResourceLocation.parse("minecraft:block/water_still"));
                    if (waterSprite != null) {
                        float alpha = resource.isBlank() ? 0.4f : 1.0f;
                        // Water texture is grayscale - with white tint = white result
                        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, alpha);
                        RenderSystem.enableBlend();
                        guiGraphics.blit(itemX, itemY, 0, 16, 16, waterSprite);
                        RenderSystem.disableBlend();
                        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
                    }
                }

                // Render Amount
                String amountStr = NumberUtils.getFormatedFluidBigNumber(amount) + "/"
                        + NumberUtils.getFormatedFluidBigNumber(capacity);
                renderAmountText(guiGraphics, itemX + 8, itemY + 12, amountStr);
            }
        }
    }

    private void renderAmountText(GuiGraphics guiGraphics, int x, int y, String amount) {
        float scale = 0.5f;
        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate(x, y, 200);
        guiGraphics.pose().scale(scale, scale, scale);

        int textWidth = this.font.width(amount);
        guiGraphics.drawString(this.font, amount, -textWidth / 2, 0, 0xFFFFFF, true);

        guiGraphics.pose().popPose();
    }

    /**
     * Render Compacting Drawer contents (3-slot layout).
     * Slot positions follow Forge's DrawerInfoGuiAddon:
     * - Slot 0 (lowest tier, e.g., nuggets): (28, 28) - bottom-right
     * - Slot 1 (middle tier, e.g., ingots): (4, 28) - bottom-left
     * - Slot 2 (highest tier, e.g., blocks): (16, 4) - top-center
     */
    private void renderCompactingDrawerContents(GuiGraphics guiGraphics, CompactingDrawerTile tile) {
        int i = (this.width - this.imageWidth) / 2;
        int j = (this.height - this.imageHeight) / 2;
        int x = i + 64;
        int y = j + 16;

        CompactingInventoryHandler handler = tile.handler;

        // Slot position mapping from Forge (based on 48x48 texture at 3x scale = 16x16
        // item icons)
        Pair<Integer, Integer>[] slotPositions = new Pair[] {
                Pair.of(28, 28), // Slot 0: bottom-right (nuggets)
                Pair.of(4, 28), // Slot 1: bottom-left (ingots)
                Pair.of(16, 4) // Slot 2: top-center (blocks)
        };

        for (int slot = 0; slot < 3; slot++) {
            ItemStack stack = handler.getStackInSlot(slot);
            // Check if item type exists using resultList, not just stack count
            java.util.List<CompactingUtil.Result> resultList = handler.getResultList();
            if (slot < resultList.size() && !resultList.get(slot).getResult().isEmpty()) {
                Pair<Integer, Integer> pos = slotPositions[slot];
                int itemX = x + pos.getLeft();
                int itemY = y + pos.getRight();

                // Render item (use result item type, actual count from stack)
                ItemStack displayStack = resultList.get(slot).getResult().copy();
                displayStack.setCount(1); // Always show icon with count 1
                guiGraphics.renderItem(displayStack, itemX, itemY);

                // Render Amount text
                int amount = stack.getCount();
                int maxAmount = handler.getSlotLimit(slot);
                String amountStr = NumberUtils.getFormatedBigNumber(amount) + "/"
                        + NumberUtils.getFormatedBigNumber(maxAmount);
                renderAmountText(guiGraphics, itemX + 8, itemY + 12, amountStr);
            }
        }
    }

    /**
     * Render Simple Compacting Drawer contents (2-slot layout).
     * Slot positions follow X_2 pattern:
     * - Slot 0 (lower tier): (16, 28) - bottom
     * - Slot 1 (higher tier): (16, 4) - top
     */
    private void renderSimpleCompactingDrawerContents(GuiGraphics guiGraphics, SimpleCompactingDrawerTile tile) {
        int i = (this.width - this.imageWidth) / 2;
        int j = (this.height - this.imageHeight) / 2;
        int x = i + 64;
        int y = j + 16;

        CompactingInventoryHandler handler = tile.handler;

        // Slot position mapping (similar to X_2 drawer layout)
        Pair<Integer, Integer>[] slotPositions = new Pair[] {
                Pair.of(16, 28), // Slot 0: bottom (lower tier)
                Pair.of(16, 4) // Slot 1: top (higher tier)
        };

        for (int slot = 0; slot < 2; slot++) {
            ItemStack stack = handler.getStackInSlot(slot);
            // Check if item type exists using resultList, not just stack count
            java.util.List<CompactingUtil.Result> resultList = handler.getResultList();
            if (slot < resultList.size() && !resultList.get(slot).getResult().isEmpty()) {
                Pair<Integer, Integer> pos = slotPositions[slot];
                int itemX = x + pos.getLeft();
                int itemY = y + pos.getRight();

                // Render item (use result item type, actual count from stack)
                ItemStack displayStack = resultList.get(slot).getResult().copy();
                displayStack.setCount(1); // Always show icon with count 1
                guiGraphics.renderItem(displayStack, itemX, itemY);

                // Render Amount text
                int amount = stack.getCount();
                int maxAmount = handler.getSlotLimit(slot);
                String amountStr = NumberUtils.getFormatedBigNumber(amount) + "/"
                        + NumberUtils.getFormatedBigNumber(maxAmount);
                renderAmountText(guiGraphics, itemX + 8, itemY + 12, amountStr);
            }
        }
    }

    /**
     * Render tooltip when hovering over item drawer slots.
     */
    private void renderItemDrawerTooltip(GuiGraphics guiGraphics, DrawerTile tile, int mouseX, int mouseY) {
        int i = (this.width - this.imageWidth) / 2;
        int j = (this.height - this.imageHeight) / 2;
        int baseX = i + 64;
        int baseY = j + 16;

        DrawerType type = tile.getDrawerType();
        BigInventoryHandler handler = tile.getHandler();

        for (int slot = 0; slot < type.getSlots(); slot++) {
            Pair<Integer, Integer> pos = type.getSlotPosition().apply(slot);
            int slotX = baseX + pos.getLeft();
            int slotY = baseY + pos.getRight();

            // Check if mouse is hovering over this slot (18x18 area)
            if (mouseX >= slotX && mouseX < slotX + 18 && mouseY >= slotY && mouseY < slotY + 18) {
                // Render highlight
                guiGraphics.fill(slotX, slotY, slotX + 16, slotY + 16, 0x80FFFFFF);

                // Build tooltip
                List<Component> componentList = new ArrayList<>();
                BigInventoryHandler.BigStack bigStack = handler.getStoredStacks().get(slot);

                if (bigStack.getStack().isEmpty()) {
                    componentList
                            .add(Component.translatable("gui.functionalstorage.item").withStyle(ChatFormatting.GOLD)
                                    .append(Component.translatable("gui.functionalstorage.empty")
                                            .withStyle(ChatFormatting.WHITE)));
                } else {
                    componentList
                            .add(Component.translatable("gui.functionalstorage.item").withStyle(ChatFormatting.GOLD)
                                    .append(bigStack.getStack().getHoverName().copy().withStyle(ChatFormatting.WHITE)));
                    String amount = NumberUtils.getFormatedBigNumber(bigStack.getAmount()) + "/"
                            + NumberUtils.getFormatedBigNumber(handler.getSlotLimit(slot));
                    componentList
                            .add(Component.translatable("gui.functionalstorage.amount").withStyle(ChatFormatting.GOLD)
                                    .append(Component.literal(amount).withStyle(ChatFormatting.WHITE)));
                }
                componentList.add(Component.translatable("gui.functionalstorage.slot").withStyle(ChatFormatting.GOLD)
                        .append(Component.literal(String.valueOf(slot)).withStyle(ChatFormatting.WHITE)));

                guiGraphics.renderTooltip(this.font, componentList, Optional.empty(), mouseX, mouseY);
                return; // Only show one tooltip
            }
        }
    }

    /**
     * Render tooltip when hovering over fluid drawer slots.
     */
    private void renderFluidDrawerTooltip(GuiGraphics guiGraphics, FluidDrawerTile tile, int mouseX, int mouseY) {
        int i = (this.width - this.imageWidth) / 2;
        int j = (this.height - this.imageHeight) / 2;
        int baseX = i + 64;
        int baseY = j + 16;

        DrawerType type = tile.getDrawerType();
        FluidInventoryHandler handler = tile.getHandler();

        for (int slot = 0; slot < type.getSlots(); slot++) {
            Pair<Integer, Integer> pos = type.getSlotPosition().apply(slot);
            int slotX = baseX + pos.getLeft();
            int slotY = baseY + pos.getRight();

            // Check if mouse is hovering over this slot (18x18 area)
            if (mouseX >= slotX && mouseX < slotX + 18 && mouseY >= slotY && mouseY < slotY + 18) {
                // Render highlight
                guiGraphics.fill(slotX, slotY, slotX + 16, slotY + 16, 0x80FFFFFF);

                // Build tooltip
                List<Component> componentList = new ArrayList<>();
                FluidVariant resource = handler.getResource(slot);
                long amount = handler.getAmount(slot);
                long capacity = handler.getSlotLimit(slot);

                // Use filterStack if locked and resource is blank
                FluidVariant displayResource = resource;
                if (resource.isBlank() && tile.isLocked()) {
                    displayResource = handler.getFilterStack(slot);
                }

                if (displayResource.isBlank()) {
                    componentList
                            .add(Component.translatable("gui.functionalstorage.fluid").withStyle(ChatFormatting.GOLD)
                                    .append(Component.translatable("gui.functionalstorage.empty")
                                            .withStyle(ChatFormatting.WHITE)));
                } else {
                    componentList.add(Component.translatable("gui.functionalstorage.fluid")
                            .withStyle(ChatFormatting.GOLD)
                            .append(FluidVariantAttributes.getName(displayResource).copy()
                                    .withStyle(ChatFormatting.WHITE)));
                    String amountStr = NumberUtils.getFormatedFluidBigNumber(amount) + "/"
                            + NumberUtils.getFormatedFluidBigNumber(capacity);
                    componentList
                            .add(Component.translatable("gui.functionalstorage.amount").withStyle(ChatFormatting.GOLD)
                                    .append(Component.literal(amountStr).withStyle(ChatFormatting.WHITE)));
                }
                componentList.add(Component.translatable("gui.functionalstorage.slot").withStyle(ChatFormatting.GOLD)
                        .append(Component.literal(String.valueOf(slot)).withStyle(ChatFormatting.WHITE)));

                guiGraphics.renderTooltip(this.font, componentList, Optional.empty(), mouseX, mouseY);
                return; // Only show one tooltip
            }
        }
    }

    /**
     * Render tooltip when hovering over compacting drawer slots (3-slot layout).
     */
    private void renderCompactingDrawerTooltip(GuiGraphics guiGraphics, CompactingDrawerTile tile, int mouseX,
            int mouseY) {
        int i = (this.width - this.imageWidth) / 2;
        int j = (this.height - this.imageHeight) / 2;
        int baseX = i + 64;
        int baseY = j + 16;

        CompactingInventoryHandler handler = tile.handler;

        // Same slot positions as renderCompactingDrawerContents
        Pair<Integer, Integer>[] slotPositions = new Pair[] {
                Pair.of(28, 28), // Slot 0: bottom-right (nuggets)
                Pair.of(4, 28), // Slot 1: bottom-left (ingots)
                Pair.of(16, 4) // Slot 2: top-center (blocks)
        };

        List<CompactingUtil.Result> resultList = handler.getResultList();

        for (int slot = 0; slot < 3; slot++) {
            if (slot >= resultList.size() || resultList.get(slot).getResult().isEmpty()) {
                continue;
            }

            Pair<Integer, Integer> pos = slotPositions[slot];
            int slotX = baseX + pos.getLeft();
            int slotY = baseY + pos.getRight();

            // Check if mouse is hovering over this slot (18x18 area)
            if (mouseX >= slotX && mouseX < slotX + 18 && mouseY >= slotY && mouseY < slotY + 18) {
                // Render highlight
                guiGraphics.fill(slotX, slotY, slotX + 16, slotY + 16, 0x80FFFFFF);

                // Build tooltip
                List<Component> componentList = new ArrayList<>();
                ItemStack displayStack = resultList.get(slot).getResult();
                int amount = handler.getStackInSlot(slot).getCount();
                int maxAmount = handler.getSlotLimit(slot);

                componentList.add(Component.translatable("gui.functionalstorage.item").withStyle(ChatFormatting.GOLD)
                        .append(displayStack.getHoverName().copy().withStyle(ChatFormatting.WHITE)));
                String amountStr = NumberUtils.getFormatedBigNumber(amount) + "/"
                        + NumberUtils.getFormatedBigNumber(maxAmount);
                componentList.add(Component.translatable("gui.functionalstorage.amount").withStyle(ChatFormatting.GOLD)
                        .append(Component.literal(amountStr).withStyle(ChatFormatting.WHITE)));
                componentList.add(Component.translatable("gui.functionalstorage.slot").withStyle(ChatFormatting.GOLD)
                        .append(Component.literal(String.valueOf(slot)).withStyle(ChatFormatting.WHITE)));

                guiGraphics.renderTooltip(this.font, componentList, Optional.empty(), mouseX, mouseY);
                return; // Only show one tooltip
            }
        }
    }

    /**
     * Render tooltip when hovering over simple compacting drawer slots (2-slot
     * layout).
     */
    private void renderSimpleCompactingDrawerTooltip(GuiGraphics guiGraphics, SimpleCompactingDrawerTile tile,
            int mouseX, int mouseY) {
        int i = (this.width - this.imageWidth) / 2;
        int j = (this.height - this.imageHeight) / 2;
        int baseX = i + 64;
        int baseY = j + 16;

        CompactingInventoryHandler handler = tile.handler;

        // Same slot positions as renderSimpleCompactingDrawerContents
        Pair<Integer, Integer>[] slotPositions = new Pair[] {
                Pair.of(16, 28), // Slot 0: bottom (lower tier)
                Pair.of(16, 4) // Slot 1: top (higher tier)
        };

        List<CompactingUtil.Result> resultList = handler.getResultList();

        for (int slot = 0; slot < 2; slot++) {
            if (slot >= resultList.size() || resultList.get(slot).getResult().isEmpty()) {
                continue;
            }

            Pair<Integer, Integer> pos = slotPositions[slot];
            int slotX = baseX + pos.getLeft();
            int slotY = baseY + pos.getRight();

            // Check if mouse is hovering over this slot (18x18 area)
            if (mouseX >= slotX && mouseX < slotX + 18 && mouseY >= slotY && mouseY < slotY + 18) {
                // Render highlight
                guiGraphics.fill(slotX, slotY, slotX + 16, slotY + 16, 0x80FFFFFF);

                // Build tooltip
                List<Component> componentList = new ArrayList<>();
                ItemStack displayStack = resultList.get(slot).getResult();
                int amount = handler.getStackInSlot(slot).getCount();
                int maxAmount = handler.getSlotLimit(slot);

                componentList.add(Component.translatable("gui.functionalstorage.item").withStyle(ChatFormatting.GOLD)
                        .append(displayStack.getHoverName().copy().withStyle(ChatFormatting.WHITE)));
                String amountStr = NumberUtils.getFormatedBigNumber(amount) + "/"
                        + NumberUtils.getFormatedBigNumber(maxAmount);
                componentList.add(Component.translatable("gui.functionalstorage.amount").withStyle(ChatFormatting.GOLD)
                        .append(Component.literal(amountStr).withStyle(ChatFormatting.WHITE)));
                componentList.add(Component.translatable("gui.functionalstorage.slot").withStyle(ChatFormatting.GOLD)
                        .append(Component.literal(String.valueOf(slot)).withStyle(ChatFormatting.WHITE)));

                guiGraphics.renderTooltip(this.font, componentList, Optional.empty(), mouseX, mouseY);
                return; // Only show one tooltip
            }
        }
    }

    /**
     * Render Ender Drawer contents (1-slot layout, uses EnderInventoryHandler).
     */
    private void renderEnderDrawerContents(GuiGraphics guiGraphics, EnderDrawerTile tile) {
        int i = (this.width - this.imageWidth) / 2;
        int j = (this.height - this.imageHeight) / 2;
        int x = i + 64;
        int y = j + 16;

        com.koudesuk.functionalstorage.inventory.EnderInventoryHandler handler = tile.getHandler();
        if (handler == null) {
            return;
        }

        // Single slot at center (similar to X_1 drawer)
        BigInventoryHandler.BigStack stack = handler.getStoredStacks().get(0);
        if (!stack.getStack().isEmpty()) {
            int itemX = x + 16; // Centered in 48x48 area
            int itemY = y + 16;

            guiGraphics.renderItem(stack.getStack(), itemX, itemY);
            guiGraphics.renderItemDecorations(this.font, stack.getStack(), itemX, itemY, null);

            // Render Amount
            String amount = NumberUtils.getFormatedBigNumber(stack.getAmount()) + "/"
                    + NumberUtils.getFormatedBigNumber(handler.getSlotLimit(0));
            renderAmountText(guiGraphics, itemX + 8, itemY + 12, amount);
        }
    }

    /**
     * Render tooltip when hovering over ender drawer slot.
     */
    private void renderEnderDrawerTooltip(GuiGraphics guiGraphics, EnderDrawerTile tile, int mouseX, int mouseY) {
        int i = (this.width - this.imageWidth) / 2;
        int j = (this.height - this.imageHeight) / 2;
        int baseX = i + 64;
        int baseY = j + 16;

        com.koudesuk.functionalstorage.inventory.EnderInventoryHandler handler = tile.getHandler();
        if (handler == null) {
            return;
        }

        // Single slot centered
        int slotX = baseX + 16;
        int slotY = baseY + 16;

        // Check if mouse is hovering over this slot (18x18 area)
        if (mouseX >= slotX && mouseX < slotX + 18 && mouseY >= slotY && mouseY < slotY + 18) {
            // Render highlight
            guiGraphics.fill(slotX, slotY, slotX + 16, slotY + 16, 0x80FFFFFF);

            // Build tooltip
            List<Component> componentList = new ArrayList<>();
            BigInventoryHandler.BigStack bigStack = handler.getStoredStacks().get(0);

            if (bigStack.getStack().isEmpty()) {
                componentList
                        .add(Component.translatable("gui.functionalstorage.item").withStyle(ChatFormatting.GOLD)
                                .append(Component.translatable("gui.functionalstorage.empty")
                                        .withStyle(ChatFormatting.WHITE)));
            } else {
                componentList
                        .add(Component.translatable("gui.functionalstorage.item").withStyle(ChatFormatting.GOLD)
                                .append(bigStack.getStack().getHoverName().copy().withStyle(ChatFormatting.WHITE)));
                String amount = NumberUtils.getFormatedBigNumber(bigStack.getAmount()) + "/"
                        + NumberUtils.getFormatedBigNumber(handler.getSlotLimit(0));
                componentList
                        .add(Component.translatable("gui.functionalstorage.amount").withStyle(ChatFormatting.GOLD)
                                .append(Component.literal(amount).withStyle(ChatFormatting.WHITE)));
            }
            componentList.add(Component.translatable("gui.functionalstorage.slot").withStyle(ChatFormatting.GOLD)
                    .append(Component.literal("0").withStyle(ChatFormatting.WHITE)));

            guiGraphics.renderTooltip(this.font, componentList, Optional.empty(), mouseX, mouseY);
        }
    }
}
