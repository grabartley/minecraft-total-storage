package com.grahambartley.totalstorage.screen;

public enum PromptKey {
  CONFIRM,

  CANCEL,

  HANDLED,

  REFUSED;

  public static PromptKey edited(boolean changed) {
    return changed ? HANDLED : REFUSED;
  }
}
