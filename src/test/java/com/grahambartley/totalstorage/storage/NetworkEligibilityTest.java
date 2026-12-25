package com.grahambartley.totalstorage.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.grahambartley.totalstorage.MinecraftBootstrap;
import com.grahambartley.totalstorage.config.TestConfigs;
import java.util.Map;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@ExtendWith(MinecraftBootstrap.class)
class NetworkEligibilityTest {
  private static final BlockPos POSITION = new BlockPos(1, 64, 1);

  @ParameterizedTest(name = "denied by the tag={0}, override={1}")
  @CsvSource({
    "false, ,      true",
    "true,  ,      false",
    "false, true,  true",
    "false, false, false",
    "true,  true,  true",
    "true,  false, false",
  })
  void aBlockIsAllowedByItsOverrideOrElseByTheTag(
      boolean deniedByTag, Boolean override, boolean allowed) {
    final Map<String, Boolean> overrides =
        override == null ? Map.of() : Map.of("minecraft:furnace", override);

    assertEquals(allowed, allowsAFurnace(deniedByTag, overrides));
  }

  @ParameterizedTest(name = "denied by the tag={0}")
  @CsvSource({"false, true", "true, false"})
  void anOverrideForAnotherBlockChangesNothing(boolean deniedByTag, boolean allowed) {
    assertEquals(allowed, allowsAFurnace(deniedByTag, Map.of("minecraft:barrel", deniedByTag)));
  }

  private static boolean allowsAFurnace(boolean deniedByTag, Map<String, Boolean> overrides) {
    final BlockState furnace = mock(BlockState.class);
    when(furnace.getBlock()).thenReturn(Blocks.FURNACE);
    when(furnace.isIn(any(TagKey.class)))
        .thenAnswer(
            call ->
                deniedByTag
                    && call.<TagKey<?>>getArgument(0)
                        .id()
                        .toString()
                        .equals("total-storage:network_ineligible"));
    final World world = mock(World.class);
    when(world.getBlockState(POSITION)).thenReturn(furnace);

    return new NetworkEligibility(() -> TestConfigs.withOverrides(overrides))
        .allowsBlockAt(world, POSITION);
  }
}
