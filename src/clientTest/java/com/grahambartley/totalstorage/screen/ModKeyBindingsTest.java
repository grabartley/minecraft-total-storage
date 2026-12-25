package com.grahambartley.totalstorage.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import com.grahambartley.shared.controls.client.Conditions;
import com.grahambartley.shared.controls.client.Controls;
import com.grahambartley.totalstorage.MinecraftBootstrap;
import java.util.function.Supplier;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.GenericContainerScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.item.ItemStack;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.lwjgl.glfw.GLFW;
import org.mockito.MockedStatic;

@ExtendWith(MinecraftBootstrap.class)
class ModKeyBindingsTest {
  private static final int SCAN_CODE = 0;

  private static final MinecraftClient CLIENT = mock(MinecraftClient.class);

  private static MockedStatic<MinecraftClient> running;
  private static KeyBinding worldPower;

  private enum Place {
    WORLD(null),
    TERMINAL(TerminalScreen.class),
    INVENTORY(InventoryScreen.class),
    CHEST(GenericContainerScreen.class),
    CHAT(ChatScreen.class);

    private final Class<? extends Screen> screen;

    Place(Class<? extends Screen> screen) {
      this.screen = screen;
    }

    private Screen open() {
      return screen == null ? null : mock(screen);
    }
  }

  private enum WorldKey {
    QUICK_STACK(GLFW.GLFW_KEY_V, ModKeyBindings::quickStack),
    SORT(GLFW.GLFW_KEY_B, ModKeyBindings::sort);

    private final InputUtil.Key key;
    private final Supplier<KeyBinding> binding;

    WorldKey(int code, Supplier<KeyBinding> binding) {
      this.key = InputUtil.Type.KEYSYM.createFromCode(code);
      this.binding = binding;
    }
  }

  @BeforeAll
  static void startTheClientWithAnotherModsWorldKey() {
    running = mockStatic(MinecraftClient.class);
    running.when(MinecraftClient::getInstance).thenReturn(CLIENT);
    ModKeyBindings.register();
    worldPower =
        Controls.register(
            new KeyBinding(
                "key.another-mod.power", GLFW.GLFW_KEY_UNKNOWN, "key.categories.another-mod"),
            Conditions.inWorld());
  }

  @AfterAll
  static void stopTheClient() {
    running.close();
  }

  @BeforeEach
  void joinAWorldWithNoKeyShared() {
    CLIENT.currentScreen = null;
    CLIENT.player = mock(ClientPlayerEntity.class);
    when(CLIENT.player.getMainHandStack()).thenReturn(ItemStack.EMPTY);
    when(CLIENT.player.getOffHandStack()).thenReturn(ItemStack.EMPTY);
    bindWorldPowerTo(InputUtil.UNKNOWN_KEY);
    KeyBinding.unpressAll();
  }

  @ParameterizedTest(name = "{0}: deposit all {1}, quick stack {2}, sort {3}")
  @CsvSource({
    "WORLD, false, true, true",
    "TERMINAL, true, false, true",
    "INVENTORY, false, true, true",
    "CHEST, false, false, true",
    "CHAT, false, false, false"
  })
  void eachKeyAppliesOnlyWhereItsActionDoes(
      Place place, boolean depositAll, boolean quickStack, boolean sort) {
    CLIENT.currentScreen = place.open();

    assertEquals(depositAll, ModKeyBindings.isDepositAll(GLFW.GLFW_KEY_R, SCAN_CODE));
    assertEquals(quickStack, ModKeyBindings.isQuickStack(GLFW.GLFW_KEY_V, SCAN_CODE));
    assertEquals(sort, ModKeyBindings.isSort(GLFW.GLFW_KEY_B, SCAN_CODE));
  }

  @ParameterizedTest(name = "{0}: deposit all {1}, quick stack {2}, sort {3}")
  @CsvSource({
    "WORLD, false, false, false",
    "TERMINAL, true, false, true",
    "INVENTORY, false, true, true",
    "CHEST, false, false, true"
  })
  void anotherModsWorldKeyTakesOnlyTheWorld(
      Place place, boolean depositAll, boolean quickStack, boolean sort) {
    CLIENT.currentScreen = place.open();

    bindWorldPowerTo(GLFW.GLFW_KEY_R);
    assertEquals(depositAll, ModKeyBindings.isDepositAll(GLFW.GLFW_KEY_R, SCAN_CODE));
    bindWorldPowerTo(GLFW.GLFW_KEY_V);
    assertEquals(quickStack, ModKeyBindings.isQuickStack(GLFW.GLFW_KEY_V, SCAN_CODE));
    bindWorldPowerTo(GLFW.GLFW_KEY_B);
    assertEquals(sort, ModKeyBindings.isSort(GLFW.GLFW_KEY_B, SCAN_CODE));
  }

  @ParameterizedTest
  @EnumSource(WorldKey.class)
  void aPressInTheWorldReachesTheBindingWhenNoOtherModWantsIt(WorldKey pressed) {
    KeyBinding.onKeyPressed(pressed.key);

    assertTrue(pressed.binding.get().wasPressed());
    assertFalse(worldPower.wasPressed());
  }

  @ParameterizedTest
  @EnumSource(WorldKey.class)
  void aPressInTheWorldGoesToTheOtherModsWorldKey(WorldKey pressed) {
    bindWorldPowerTo(pressed.key);

    KeyBinding.onKeyPressed(pressed.key);

    assertTrue(worldPower.wasPressed());
    assertFalse(pressed.binding.get().wasPressed());
  }

  private static void bindWorldPowerTo(int code) {
    bindWorldPowerTo(InputUtil.Type.KEYSYM.createFromCode(code));
  }

  private static void bindWorldPowerTo(InputUtil.Key key) {
    worldPower.setBoundKey(key);
    KeyBinding.updateKeysByCode();
  }
}
