package com.grahambartley.totalstorage.screen;

import com.grahambartley.totalstorage.access.PlayerNameRule;

public final class PlayerNameEntry {
  private final PromptEntryBuffer buffer = new PromptEntryBuffer("");

  public String text() {
    return buffer.text();
  }

  public boolean isReady() {
    return !buffer.text().isEmpty();
  }

  public void clear() {
    buffer.accept("");
  }

  public PromptKey keyPressed(int keyCode, boolean selectAllHeld) {
    return buffer.keyPressed(keyCode, selectAllHeld, isReady());
  }

  public PromptKey charTyped(char typedCharacter) {
    if (!PlayerNameRule.isNameCharacter(typedCharacter)) {
      return PromptKey.REFUSED;
    }
    final String candidate = buffer.candidate(typedCharacter);
    if (candidate.length() > PlayerNameRule.MAX_TYPED_LENGTH) {
      return PromptKey.REFUSED;
    }
    buffer.accept(candidate);
    return PromptKey.HANDLED;
  }
}
