package com.grahambartley.totalstorage.screen;

public enum SettingsAction {
  CYCLE_FORWARD,
  CYCLE_BACK,
  LOCATE,
  EDIT,
  REFUSED,
  NONE;

  public static SettingsAction of(
      int button, ContainerRowTarget target, boolean shiftDown, boolean mayAdminister) {
    if (target == ContainerRowTarget.NONE
        || (button != GridClick.LEFT_BUTTON && button != GridClick.RIGHT_BUTTON)) {
      return NONE;
    }
    if (shiftDown) {
      return mayAdminister ? EDIT : REFUSED;
    }
    if (target == ContainerRowTarget.BODY) {
      return button == GridClick.LEFT_BUTTON ? LOCATE : NONE;
    }
    if (!mayAdminister) {
      return REFUSED;
    }
    return button == GridClick.RIGHT_BUTTON ? CYCLE_BACK : CYCLE_FORWARD;
  }
}
