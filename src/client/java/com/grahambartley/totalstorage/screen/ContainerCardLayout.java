package com.grahambartley.totalstorage.screen;

import com.grahambartley.totalstorage.storage.ContainerRole;

public final class ContainerCardLayout {
  public static final int SECTION_GAP = 4;
  public static final int BUTTON_HEIGHT = ContainerListView.ROLE_HEIGHT;
  public static final int BUTTON_GAP = 2;
  public static final int ROLE_WIDTH = ContainerListView.ROLE_WIDTH;
  public static final int ACTION_WIDTH =
      (PromptFrame.CONTENT_WIDTH - ROLE_WIDTH - 2 * BUTTON_GAP) / 2;
  public static final PromptFrame FRAME =
      PromptFrame.centred(
          PromptHeader.HEIGHT
              + SECTION_GAP
              + BUTTON_HEIGHT
              + SECTION_GAP
              + TagPromptLayout.VISIBLE_ROWS * TagPromptLayout.ROW_HEIGHT
              + TagPromptLayout.KEYS_GAP
              + KeyCaps.HEIGHT);
  public static final int HEADER_TOP = FRAME.contentTop();
  public static final int BUTTONS_TOP = HEADER_TOP + PromptHeader.HEIGHT + SECTION_GAP;
  public static final int ROLE_X = FRAME.contentLeft();
  public static final int RENAME_X = ROLE_X + ROLE_WIDTH + BUTTON_GAP;
  public static final int OUTLINE_X = RENAME_X + ACTION_WIDTH + BUTTON_GAP;
  public static final PromptListGeometry LIST =
      new PromptListGeometry(
          FRAME.contentLeft(),
          BUTTONS_TOP + BUTTON_HEIGHT + SECTION_GAP,
          TagPromptLayout.ROW_WIDTH,
          TagPromptLayout.ROW_HEIGHT,
          TagPromptLayout.VISIBLE_ROWS,
          FRAME.contentLeft() + TagPromptLayout.ROW_WIDTH + TagPromptLayout.SCROLLBAR_GAP,
          TagPromptLayout.SCROLLBAR_WIDTH);
  public static final int KEYS_TOP = LIST.top() + LIST.trackHeight() + TagPromptLayout.KEYS_GAP;

  private ContainerCardLayout() {}

  public static boolean showsTags(ContainerRole role) {
    return role == ContainerRole.FILTERED;
  }

  public static ContainerCardTarget targetAt(int windowX, int windowY, ContainerRole role) {
    if (!FRAME.isInside(windowX, windowY)) {
      return ContainerCardTarget.OUTSIDE;
    }
    if (windowY >= BUTTONS_TOP && windowY < BUTTONS_TOP + BUTTON_HEIGHT) {
      if (isWithin(windowX, ROLE_X, ROLE_WIDTH)) {
        return ContainerCardTarget.ROLE;
      }
      if (isWithin(windowX, RENAME_X, ACTION_WIDTH)) {
        return ContainerCardTarget.RENAME;
      }
      return isWithin(windowX, OUTLINE_X, ACTION_WIDTH)
          ? ContainerCardTarget.OUTLINE
          : ContainerCardTarget.NONE;
    }
    return showsTags(role) && LIST.rowAt(windowX, windowY) != PromptListGeometry.NO_ROW
        ? ContainerCardTarget.TAGS
        : ContainerCardTarget.NONE;
  }

  private static boolean isWithin(int windowX, int left, int width) {
    return windowX >= left && windowX < left + width;
  }
}
