package com.grahambartley.totalstorage.screen;

import com.grahambartley.totalstorage.network.ModNetworkingClient;
import com.grahambartley.totalstorage.terminal.ContainerRoleEntry;
import com.grahambartley.totalstorage.terminal.NetworkSettingsView;
import com.grahambartley.totalstorage.terminal.NetworkTagEntry;
import com.grahambartley.totalstorage.terminal.NetworkTagView;
import java.util.List;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import org.lwjgl.glfw.GLFW;

public final class ContainerCard {
  private final int syncId;
  private final TagPromptList list = new TagPromptList(ContainerCardLayout.LIST);
  private final ContainerNamePrompt naming = new ContainerNamePrompt();
  private BlockPos container;

  public ContainerCard(int syncId) {
    this.syncId = syncId;
  }

  public void open(BlockPos edited) {
    container = edited == null ? null : edited.toImmutable();
    naming.close();
    list.reset();
  }

  public void close() {
    container = null;
    naming.close();
    list.releaseScrollbar();
  }

  public boolean isOpen() {
    return container != null;
  }

  public boolean isRenaming() {
    return naming.isOpen();
  }

  public TagPromptList list() {
    return list;
  }

  public ContainerRoleEntry entryIn(NetworkSettingsView settings) {
    if (!isOpen()) {
      return null;
    }
    for (final ContainerRoleEntry entry : settings.containers()) {
      if (entry.container().equals(container)) {
        return entry;
      }
    }
    return null;
  }

  public void fit(NetworkSettingsView settings, NetworkTagView tags) {
    final ContainerRoleEntry entry = entryIn(settings);
    if (isOpen() && settings.answered() && (entry == null || !settings.mayAdminister())) {
      close();
      return;
    }
    list.fit(entry != null && ContainerCardLayout.showsTags(entry.role()) ? tags.tags().size() : 0);
  }

  public Text tooltipAt(NetworkSettingsView settings, int windowX, int windowY) {
    final ContainerRoleEntry entry = entryIn(settings);
    return entry != null
            && !isRenaming()
            && targetAt(entry, windowX, windowY) == ContainerCardTarget.ROLE
        ? ContainerRowText.roleMeaning(entry.role())
        : null;
  }

  public boolean mouseClicked(
      NetworkSettingsView settings, NetworkTagView tags, int windowX, int windowY, int button) {
    if (isRenaming()) {
      if (!TextPromptPanel.FRAME.isInside(windowX, windowY)) {
        naming.close();
      }
      return true;
    }
    final ContainerRoleEntry entry = entryIn(settings);
    if (entry == null) {
      return true;
    }
    final boolean left = button == GridClick.LEFT_BUTTON;
    if (left && list.grabScrollbar(windowX, windowY)) {
      return true;
    }
    switch (targetAt(entry, windowX, windowY)) {
      case OUTSIDE -> close();
      case ROLE -> {
        if (left || button == GridClick.RIGHT_BUTTON) {
          ModNetworkingClient.sendRoleEdit(
              syncId,
              container,
              left
                  ? ContainerRoleCycle.next(entry.role())
                  : ContainerRoleCycle.previous(entry.role()));
        }
      }
      case RENAME -> {
        if (left) {
          naming.open(container, entry.name());
        }
      }
      case OUTLINE -> {
        if (left) {
          ModNetworkingClient.sendContainerLocate(syncId, container);
        }
      }
      case TAGS -> {
        final NetworkTagEntry tag = tagAt(tags, windowX, windowY);
        if (left && tag != null) {
          ModNetworkingClient.sendContainerFilterTag(
              syncId, container, tag.id(), !entry.accepts(tag.id()));
        }
      }
      case NONE -> {}
    }
    return true;
  }

  public boolean keyPressed(int keyCode, boolean selectAllHeld) {
    if (isRenaming()) {
      return handleNameKey(naming.keyPressed(keyCode, selectAllHeld));
    }
    if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
      close();
    }
    return true;
  }

  public boolean charTyped(char typed) {
    return !isRenaming() || handleNameKey(naming.charTyped(typed));
  }

  private boolean handleNameKey(PromptKey outcome) {
    if (outcome == PromptKey.REFUSED) {
      PromptRefusal.sound();
    }
    if (outcome == PromptKey.CONFIRM) {
      ModNetworkingClient.sendContainerName(syncId, container, naming.name());
    }
    if (outcome == PromptKey.CONFIRM || outcome == PromptKey.CANCEL) {
      naming.close();
    }
    return true;
  }

  private static ContainerCardTarget targetAt(ContainerRoleEntry entry, int windowX, int windowY) {
    return ContainerCardLayout.targetAt(windowX, windowY, entry.role());
  }

  private NetworkTagEntry tagAt(NetworkTagView tags, int windowX, int windowY) {
    final int index = list.indexAt(windowX, windowY);
    final List<NetworkTagEntry> all = tags.tags();
    return index < 0 || index >= all.size() ? null : all.get(index);
  }

  public void draw(
      DrawContext context,
      TextRenderer textRenderer,
      NetworkSettingsView settings,
      NetworkTagView tags,
      int originX,
      int originY,
      int mouseX,
      int mouseY) {
    final ContainerRoleEntry entry = entryIn(settings);
    if (entry == null) {
      return;
    }
    if (isRenaming()) {
      naming.draw(context, textRenderer, originX, originY);
      return;
    }
    final ContainerCardTarget hovered = targetAt(entry, mouseX, mouseY);
    final ItemStack block = ContainerBlocks.at(entry.container());
    final int left = originX + ContainerCardLayout.FRAME.contentLeft();
    PromptFrame.begin(context);
    ContainerCardLayout.FRAME.drawPanel(context, originX, originY);
    PromptHeader.draw(
        context,
        textRenderer,
        block.isEmpty() ? entry.icon().map(icon -> icon.toStack()).orElse(ItemStack.EMPTY) : block,
        ContainerRowText.title(entry, block),
        ContainerRowText.detail(entry),
        left,
        originY + ContainerCardLayout.HEADER_TOP,
        PromptFrame.CONTENT_WIDTH);
    drawButtons(context, textRenderer, entry, hovered, originX, originY);
    final boolean showsTags = ContainerCardLayout.showsTags(entry.role());
    if (showsTags && !tags.tags().isEmpty()) {
      drawTags(context, textRenderer, entry, tags, originX, originY, mouseX, mouseY);
      list.drawScrollbar(context, originX, originY);
    } else {
      TagPromptFrame.drawEmpty(
          context,
          textRenderer,
          showsTags
              ? TerminalScreenText.of("settings.container.filter.notags")
              : ContainerRowText.roleMeaning(entry.role()),
          ContainerCardLayout.LIST,
          originX,
          originY);
    }
    TagPromptFrame.drawKeys(
        context,
        textRenderer,
        HintLine.of(HintLine.key("esc"), HintLine.words("hint.done")),
        showsTags && !tags.tags().isEmpty() ? acceptedCount(entry, tags) : null,
        left,
        originY + ContainerCardLayout.KEYS_TOP);
    PromptFrame.end(context);
  }

  private static void drawButtons(
      DrawContext context,
      TextRenderer textRenderer,
      ContainerRoleEntry entry,
      ContainerCardTarget hovered,
      int originX,
      int originY) {
    final int top = originY + ContainerCardLayout.BUTTONS_TOP;
    ButtonFace.draw(
        context,
        textRenderer,
        ContainerRowText.roleChip(entry),
        originX + ContainerCardLayout.ROLE_X,
        top,
        ContainerCardLayout.ROLE_WIDTH,
        ContainerCardLayout.BUTTON_HEIGHT,
        true,
        hovered == ContainerCardTarget.ROLE,
        false,
        ContainerListView.roleTextColour(entry, true));
    ButtonFace.draw(
        context,
        textRenderer,
        TerminalScreenText.of("settings.container.card.rename"),
        originX + ContainerCardLayout.RENAME_X,
        top,
        ContainerCardLayout.ACTION_WIDTH,
        ContainerCardLayout.BUTTON_HEIGHT,
        true,
        hovered == ContainerCardTarget.RENAME,
        false);
    ButtonFace.draw(
        context,
        textRenderer,
        TerminalScreenText.of("settings.container.card.outline"),
        originX + ContainerCardLayout.OUTLINE_X,
        top,
        ContainerCardLayout.ACTION_WIDTH,
        ContainerCardLayout.BUTTON_HEIGHT,
        true,
        hovered == ContainerCardTarget.OUTLINE,
        false);
  }

  private void drawTags(
      DrawContext context,
      TextRenderer textRenderer,
      ContainerRoleEntry entry,
      NetworkTagView tags,
      int originX,
      int originY,
      int mouseX,
      int mouseY) {
    final List<NetworkTagEntry> all = tags.tags();
    final NetworkTagEntry hovered = tagAt(tags, mouseX, mouseY);
    for (int visible = 0; visible < ContainerCardLayout.LIST.visibleRows(); visible++) {
      final int index = list.indexOfRow(visible);
      if (index >= all.size()) {
        return;
      }
      final NetworkTagEntry tag = all.get(index);
      TagCheckRow.draw(
          context,
          textRenderer,
          FilterColumnText.nameOf(tag),
          entry.accepts(tag.id()),
          tag.equals(hovered),
          originX + ContainerCardLayout.LIST.left(),
          originY + ContainerCardLayout.LIST.rowY(visible));
    }
  }

  private static Text acceptedCount(ContainerRoleEntry entry, NetworkTagView tags) {
    return entry.acceptsNothing()
        ? TerminalScreenText.of("settings.container.filter.empty.short")
        : TerminalScreenText.of(
            "settings.container.filter.count", entry.acceptedTags().size(), tags.tags().size());
  }
}
