package com.grahambartley.totalstorage.screen;

import com.grahambartley.shared.controls.Condition;
import com.grahambartley.shared.controls.client.Conditions;
import com.grahambartley.shared.controls.client.Controls;
import com.grahambartley.totalstorage.TotalStorage;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public final class ModKeyBindings {
  private static final String CATEGORY = "key.categories." + TotalStorage.MOD_ID;

  private static KeyBinding depositAll;
  private static KeyBinding quickStack;
  private static KeyBinding sort;

  private ModKeyBindings() {}

  public static void register() {
    depositAll = bind("deposit_all", GLFW.GLFW_KEY_R, Conditions.screen(TerminalScreen.class));
    quickStack = bind("quick_stack", GLFW.GLFW_KEY_V, inWorldOr(InventoryScreen.class));
    sort = bind("sort", GLFW.GLFW_KEY_B, inWorldOr(HandledScreen.class));
  }

  public static KeyBinding quickStack() {
    return quickStack;
  }

  public static KeyBinding sort() {
    return sort;
  }

  public static boolean isDepositAll(int keyCode, int scanCode) {
    return depositAll != null && depositAll.matchesKey(keyCode, scanCode);
  }

  public static boolean isQuickStack(int keyCode, int scanCode) {
    return quickStack != null && quickStack.matchesKey(keyCode, scanCode);
  }

  public static boolean isSort(int keyCode, int scanCode) {
    return sort != null && sort.matchesKey(keyCode, scanCode);
  }

  private static Condition inWorldOr(Class<? extends Screen> screen) {
    return Conditions.anyOf(Conditions.inWorld(), Conditions.screen(screen));
  }

  private static KeyBinding bind(String name, int key, Condition condition) {
    return Controls.register(
        new KeyBinding(
            "key." + TotalStorage.MOD_ID + "." + name, InputUtil.Type.KEYSYM, key, CATEGORY),
        condition);
  }
}
