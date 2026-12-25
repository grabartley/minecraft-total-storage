package com.grahambartley.totalstorage.screen;

import org.lwjgl.glfw.GLFW;

public final class PromptEntryBuffer {
  private String typed;
  private boolean replacing;

  public PromptEntryBuffer(String initial) {
    typed = initial == null ? "" : initial;
  }

  public static boolean isSelectAllHeld(int modifiers) {
    return (modifiers & (GLFW.GLFW_MOD_CONTROL | GLFW.GLFW_MOD_SUPER)) != 0;
  }

  public String text() {
    return typed;
  }

  public boolean isEmpty() {
    return typed.isEmpty();
  }

  public boolean isReplacing() {
    return replacing;
  }

  public boolean selectAll() {
    if (typed.isEmpty()) {
      return false;
    }
    replacing = true;
    return true;
  }

  public String candidate(char character) {
    return (replacing ? "" : typed) + character;
  }

  public void accept(String next) {
    typed = next == null ? "" : next;
    replacing = false;
  }

  public boolean backspace() {
    if (replacing) {
      typed = "";
      replacing = false;
      return true;
    }
    if (typed.isEmpty()) {
      return false;
    }
    typed = typed.substring(0, typed.length() - 1);
    return true;
  }

  public PromptKey keyPressed(int keyCode, boolean selectAllHeld, boolean ready) {
    if (selectAllHeld && keyCode == GLFW.GLFW_KEY_A) {
      return PromptKey.edited(selectAll());
    }
    return switch (keyCode) {
      case GLFW.GLFW_KEY_ESCAPE -> PromptKey.CANCEL;
      case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER ->
          ready ? PromptKey.CONFIRM : PromptKey.REFUSED;
      case GLFW.GLFW_KEY_BACKSPACE -> PromptKey.edited(backspace());
      default -> PromptKey.HANDLED;
    };
  }
}
