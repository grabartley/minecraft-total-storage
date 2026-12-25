package com.grahambartley.totalstorage.screen;

import com.grahambartley.totalstorage.network.ModNetworkingClient;
import com.grahambartley.totalstorage.screenhandler.ContainerSettingsScreenHandler;
import com.grahambartley.totalstorage.screenhandler.TerminalScreenLayout;
import com.grahambartley.totalstorage.terminal.NetworkSettingsView;
import com.grahambartley.totalstorage.terminal.NetworkTagView;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;

public class ContainerSettingsScreen extends HandledScreen<ContainerSettingsScreenHandler> {
  private final ContainerCard card;

  public ContainerSettingsScreen(
      ContainerSettingsScreenHandler handler, PlayerInventory inventory, Text title) {
    super(handler, inventory, title);
    this.backgroundWidth = TerminalScreenLayout.WINDOW_WIDTH;
    this.backgroundHeight = TerminalScreenLayout.WINDOW_HEIGHT;
    this.card = new ContainerCard(handler.syncId);
    card.open(handler.container());
  }

  @Override
  protected void init() {
    super.init();
    ScreenMirror.SETTINGS.opened(handler.syncId);
    ScreenMirror.TAGS.opened(handler.syncId);
    ModNetworkingClient.sendSettingsRequest(handler.syncId, 0, 1);
    ModNetworkingClient.sendTagPanelRequest(handler.syncId);
  }

  @Override
  public void removed() {
    super.removed();
    ScreenMirror.SETTINGS.closed();
    ScreenMirror.TAGS.closed();
  }

  @Override
  public void render(DrawContext context, int mouseX, int mouseY, float delta) {
    final NetworkSettingsView settings = ScreenMirror.SETTINGS.value();
    final NetworkTagView tags = ScreenMirror.TAGS.value();
    card.fit(settings, tags);
    if (!card.isOpen()) {
      close();
      return;
    }
    card.draw(context, textRenderer, settings, tags, x, y, mouseX - x, mouseY - y);
    TerminalTooltips.text(
        context, textRenderer, card.tooltipAt(settings, mouseX - x, mouseY - y), mouseX, mouseY);
  }

  @Override
  protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {}

  @Override
  public boolean mouseClicked(double mouseX, double mouseY, int button) {
    final int windowX = (int) mouseX - x;
    final int windowY = (int) mouseY - y;
    return card.mouseClicked(
        ScreenMirror.SETTINGS.value(), ScreenMirror.TAGS.value(), windowX, windowY, button);
  }

  @Override
  public boolean mouseDragged(
      double mouseX, double mouseY, int button, double deltaX, double deltaY) {
    if (card.list().isDraggingScrollbar()) {
      card.list().dragScrollbarTo((int) mouseY - y);
    }
    return true;
  }

  @Override
  public boolean mouseReleased(double mouseX, double mouseY, int button) {
    card.list().releaseScrollbar();
    return true;
  }

  @Override
  public boolean mouseScrolled(
      double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
    card.list().scrolled(verticalAmount);
    return true;
  }

  @Override
  public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
    return card.keyPressed(keyCode, PromptEntryBuffer.isSelectAllHeld(modifiers));
  }

  @Override
  public boolean charTyped(char typed, int modifiers) {
    return card.charTyped(typed);
  }
}
