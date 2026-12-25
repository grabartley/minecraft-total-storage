package com.grahambartley.totalstorage.compat;

import com.grahambartley.shared.config.client.api.ConfigScreens;
import com.grahambartley.totalstorage.config.TotalStorageConfig;
import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

public final class TotalStorageModMenu implements ModMenuApi {
  @Override
  public ConfigScreenFactory<?> getModConfigScreenFactory() {
    return parent -> ConfigScreens.create(TotalStorageConfig.SPEC, parent);
  }
}
