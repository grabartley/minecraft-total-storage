package com.grahambartley.totalstorage.screen;

import com.grahambartley.totalstorage.storage.ContainerNameRule;

public final class ContainerNameEntry {
  private final PromptEntryBuffer buffer;

  public ContainerNameEntry(String initial) {
    buffer = new PromptEntryBuffer(ContainerNameRule.sanitise(initial));
  }

  public String text() {
    return buffer.text();
  }

  public String name() {
    return ContainerNameRule.sanitise(buffer.text());
  }

  public PromptKey keyPressed(int keyCode, boolean selectAllHeld) {
    return buffer.keyPressed(keyCode, selectAllHeld, true);
  }

  public PromptKey charTyped(char typedCharacter) {
    return PromptKey.edited(append(typedCharacter));
  }

  public boolean append(char typedCharacter) {
    if (Character.isISOControl(typedCharacter)) {
      return false;
    }
    final boolean space = Character.isWhitespace(typedCharacter);
    final String candidate = buffer.candidate(space ? ' ' : typedCharacter);
    if (candidate.length() > ContainerNameRule.MAX_LENGTH) {
      return false;
    }
    if (space && (candidate.length() == 1 || candidate.endsWith("  "))) {
      return false;
    }
    buffer.accept(candidate);
    return true;
  }

  public boolean backspace() {
    return buffer.backspace();
  }

  public boolean selectAll() {
    return buffer.selectAll();
  }
}
