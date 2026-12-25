package com.grahambartley.totalstorage.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import com.grahambartley.shared.controls.Condition;
import com.grahambartley.shared.controls.client.Conditions;
import com.grahambartley.shared.controls.client.Controls;
import com.grahambartley.totalstorage.MinecraftBootstrap;
import java.util.function.BiPredicate;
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
import org.junit.jupiter.api.Test;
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
  private static KeyBinding anyScreenTalk;
  private static KeyBinding unconditioned;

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

  private enum Action {
    DEPOSIT_ALL(GLFW.GLFW_KEY_R, ModKeyBindings::isDepositAll),
    QUICK_STACK(GLFW.GLFW_KEY_V, ModKeyBindings::isQuickStack),
    SORT(GLFW.GLFW_KEY_B, ModKeyBindings::isSort);

    private final InputUtil.Key key;
    private final BiPredicate<Integer, Integer> matches;

    Action(int code, BiPredicate<Integer, Integer> matches) {
      this.key = InputUtil.Type.KEYSYM.createFromCode(code);
      this.matches = matches;
    }

    private boolean applies() {
      return matches.test(key.getCode(), SCAN_CODE);
    }
  }

  private enum WorldKey {
    QUICK_STACK(Action.QUICK_STACK, ModKeyBindings::quickStack),
    SORT(Action.SORT, ModKeyBindings::sort);

    private final Action action;
    private final Supplier<KeyBinding> binding;

    WorldKey(Action action, Supplier<KeyBinding> binding) {
      this.action = action;
      this.binding = binding;
    }
  }

  @BeforeAll
  static void startTheClientWithAnotherModsKeys() {
    running = mockStatic(MinecraftClient.class);
    running.when(MinecraftClient::getInstance).thenReturn(CLIENT);
    ModKeyBindings.register();
    worldPower = anotherModsKey("power", Conditions.inWorld());
    anyScreenTalk = anotherModsKey("talk", Conditions.screen(Screen.class));
    unconditioned = anotherModsKey("unconditioned");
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
    worldPower.setBoundKey(InputUtil.UNKNOWN_KEY);
    anyScreenTalk.setBoundKey(InputUtil.UNKNOWN_KEY);
    unconditioned.setBoundKey(InputUtil.UNKNOWN_KEY);
    KeyBinding.updateKeysByCode();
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

    assertEquals(depositAll, Action.DEPOSIT_ALL.applies());
    assertEquals(quickStack, Action.QUICK_STACK.applies());
    assertEquals(sort, Action.SORT.applies());
  }

  @ParameterizedTest(name = "{0} in {1}: {2}")
  @CsvSource({
    "DEPOSIT_ALL, WORLD, false",
    "DEPOSIT_ALL, TERMINAL, true",
    "DEPOSIT_ALL, INVENTORY, false",
    "DEPOSIT_ALL, CHEST, false",
    "QUICK_STACK, WORLD, false",
    "QUICK_STACK, TERMINAL, false",
    "QUICK_STACK, INVENTORY, true",
    "QUICK_STACK, CHEST, false",
    "SORT, WORLD, false",
    "SORT, TERMINAL, true",
    "SORT, INVENTORY, true",
    "SORT, CHEST, true"
  })
  void anotherModsWorldKeyTakesOnlyTheWorld(Action action, Place place, boolean applies) {
    share(worldPower, action);
    CLIENT.currentScreen = place.open();

    assertEquals(applies, action.applies());
  }

  @ParameterizedTest(name = "{0} in {1}: {2}")
  @CsvSource({
    "QUICK_STACK, INVENTORY, true",
    "QUICK_STACK, CHEST, false",
    "SORT, TERMINAL, true",
    "SORT, INVENTORY, true",
    "SORT, CHEST, true",
    "SORT, CHAT, false"
  })
  void aKeyForEveryScreenLeavesOurScreensAloneEvenWhenMinecraftWouldPickIt(
      WorldKey ours, Place place, boolean applies) {
    shareAsMinecraftsPick(anyScreenTalk, ours);
    CLIENT.currentScreen = place.open();

    assertEquals(applies, ours.action.applies());
    assertEquals(!applies, matches(anyScreenTalk, ours.action));
  }

  @ParameterizedTest(name = "{0}: {1}")
  @CsvSource({"TERMINAL, true", "INVENTORY, false"})
  void aKeyForEveryScreenLeavesDepositAllInTheTerminal(Place place, boolean applies) {
    share(anyScreenTalk, Action.DEPOSIT_ALL);
    CLIENT.currentScreen = place.open();

    assertEquals(applies, Action.DEPOSIT_ALL.applies());
    assertEquals(!applies, matches(anyScreenTalk, Action.DEPOSIT_ALL));
  }

  @ParameterizedTest(name = "{0} in {1}: {2}")
  @CsvSource({
    "DEPOSIT_ALL, WORLD, false",
    "DEPOSIT_ALL, TERMINAL, true",
    "QUICK_STACK, WORLD, true",
    "QUICK_STACK, INVENTORY, true",
    "QUICK_STACK, CHEST, false",
    "SORT, WORLD, true",
    "SORT, CHEST, true",
    "SORT, CHAT, false"
  })
  void aKeyWithNoConditionsWorksOnlyWhereOursDoesNot(Action action, Place place, boolean applies) {
    share(unconditioned, action);
    CLIENT.currentScreen = place.open();

    assertEquals(applies, action.applies());
    assertEquals(!applies, matches(unconditioned, action));
  }

  @ParameterizedTest
  @EnumSource(WorldKey.class)
  void aPressInTheWorldReachesTheBindingWhenNoOtherModWantsIt(WorldKey pressed) {
    KeyBinding.onKeyPressed(pressed.action.key);

    assertTrue(pressed.binding.get().wasPressed());
    assertFalse(worldPower.wasPressed());
  }

  @ParameterizedTest
  @EnumSource(WorldKey.class)
  void aPressInTheWorldGoesToTheOtherModsWorldKey(WorldKey pressed) {
    share(worldPower, pressed.action);

    KeyBinding.onKeyPressed(pressed.action.key);

    assertTrue(worldPower.wasPressed());
    assertFalse(pressed.binding.get().wasPressed());
  }

  @Test
  void aDepositPressInTheWorldGoesToTheOtherModsWorldKey() {
    share(worldPower, Action.DEPOSIT_ALL);

    KeyBinding.onKeyPressed(Action.DEPOSIT_ALL.key);

    assertTrue(worldPower.wasPressed());
  }

  private static KeyBinding anotherModsKey(String name, Condition... conditions) {
    return Controls.register(
        new KeyBinding(
            "key.another-mod." + name, GLFW.GLFW_KEY_UNKNOWN, "key.categories.another-mod"),
        conditions);
  }

  private static boolean matches(KeyBinding theirs, Action action) {
    return theirs.matchesKey(action.key.getCode(), SCAN_CODE);
  }

  private static void shareAsMinecraftsPick(KeyBinding theirs, WorldKey ours) {
    ours.binding.get().setBoundKey(InputUtil.UNKNOWN_KEY);
    share(theirs, ours.action);
    ours.binding.get().setBoundKey(ours.action.key);
  }

  private static void share(KeyBinding theirs, Action action) {
    theirs.setBoundKey(action.key);
    KeyBinding.updateKeysByCode();
  }
}
