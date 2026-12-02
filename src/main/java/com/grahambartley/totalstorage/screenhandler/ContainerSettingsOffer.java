package com.grahambartley.totalstorage.screenhandler;

import com.grahambartley.totalstorage.terminal.TerminalMessages;
import java.util.Optional;
import net.minecraft.text.Text;

public enum ContainerSettingsOffer {
  OFFERED,
  NO_NETWORK,
  DENIED;

  public static ContainerSettingsOffer of(boolean inARunningNetwork, boolean mayAdminister) {
    if (!inARunningNetwork) {
      return NO_NETWORK;
    }
    return mayAdminister ? OFFERED : DENIED;
  }

  public boolean isOffered() {
    return this == OFFERED;
  }

  public Optional<Text> refusal() {
    return switch (this) {
      case OFFERED -> Optional.empty();
      case NO_NETWORK -> Optional.of(TerminalMessages.containerInNoNetwork());
      case DENIED -> Optional.of(TerminalMessages.notYours());
    };
  }
}
