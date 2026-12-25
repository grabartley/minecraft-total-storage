package com.grahambartley.totalstorage.render;

import com.grahambartley.totalstorage.storage.ContainerRole;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.enums.ChestType;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.BlockView;
import org.jetbrains.annotations.Nullable;

public final class ContainerOutline {
  private static final int GENERAL = 0xFFE4E9F2;
  private static final int FILTERED = 0xFF4FD08A;
  private static final int EXCLUDED = 0xFFC43A2E;
  private static final int DASHES_PER_EDGE = 3;

  private ContainerOutline() {}

  public record Segment(Vec3d from, Vec3d to) {
    public Segment {
      Objects.requireNonNull(from, "from");
      Objects.requireNonNull(to, "to");
      if (from.equals(to)) {
        throw new IllegalArgumentException("a segment cannot start and end at " + from);
      }
    }

    public Vec3d normal() {
      return to.subtract(from).normalize();
    }
  }

  public static Box footprint(@Nullable BlockView world, BlockPos container) {
    final Box single = new Box(container);
    return partnerOf(world, container)
        .map(partner -> single.union(new Box(partner)))
        .orElse(single);
  }

  public static int colour(ContainerRole role) {
    return switch (orDefault(role)) {
      case GENERAL -> GENERAL;
      case FILTERED -> FILTERED;
      case EXCLUDED -> EXCLUDED;
    };
  }

  public static boolean hasSolidEdges(ContainerRole role) {
    return orDefault(role) != ContainerRole.FILTERED;
  }

  public static List<Segment> segments(ContainerRole role, Box box, Vec3d viewer) {
    return switch (orDefault(role)) {
      case GENERAL -> List.of();
      case FILTERED -> dashes(box);
      case EXCLUDED -> crosses(box, viewer);
    };
  }

  private static ContainerRole orDefault(ContainerRole role) {
    return role == null ? ContainerRole.DEFAULT : role;
  }

  private static Optional<BlockPos> partnerOf(@Nullable BlockView world, BlockPos container) {
    if (world == null) {
      return Optional.empty();
    }
    final BlockState state = world.getBlockState(container);
    if (!(state.getBlock() instanceof ChestBlock)) {
      return Optional.empty();
    }
    final ChestType type = state.get(ChestBlock.CHEST_TYPE);
    if (!DoubleChestFootprint.hasAPartner(type)) {
      return Optional.empty();
    }
    final BlockPos partner = container.offset(ChestBlock.getFacing(state));
    return stillJoined(world, partner, state.getBlock(), state.get(ChestBlock.FACING), type)
        ? Optional.of(partner)
        : Optional.empty();
  }

  private static boolean stillJoined(
      BlockView world, BlockPos partner, Block chest, Direction facing, ChestType type) {
    final BlockState state = world.getBlockState(partner);
    if (state.getBlock() != chest) {
      return false;
    }
    return DoubleChestFootprint.joins(
        facing, type, state.get(ChestBlock.FACING), state.get(ChestBlock.CHEST_TYPE));
  }

  private static List<Segment> dashes(Box box) {
    final List<Segment> segments = new ArrayList<>(12 * DASHES_PER_EDGE);
    for (final double y : List.of(box.minY, box.maxY)) {
      for (final double z : List.of(box.minZ, box.maxZ)) {
        dashEdge(segments, new Vec3d(box.minX, y, z), new Vec3d(box.maxX, y, z));
      }
    }
    for (final double x : List.of(box.minX, box.maxX)) {
      for (final double z : List.of(box.minZ, box.maxZ)) {
        dashEdge(segments, new Vec3d(x, box.minY, z), new Vec3d(x, box.maxY, z));
      }
    }
    for (final double x : List.of(box.minX, box.maxX)) {
      for (final double y : List.of(box.minY, box.maxY)) {
        dashEdge(segments, new Vec3d(x, y, box.minZ), new Vec3d(x, y, box.maxZ));
      }
    }
    return List.copyOf(segments);
  }

  private static void dashEdge(List<Segment> segments, Vec3d from, Vec3d to) {
    final Vec3d step = to.subtract(from).multiply(1.0 / (2 * DASHES_PER_EDGE - 1));
    for (int dash = 0; dash < DASHES_PER_EDGE; dash++) {
      final Vec3d start = from.add(step.multiply(2 * dash));
      segments.add(new Segment(start, start.add(step)));
    }
  }

  private static List<Segment> crosses(Box box, Vec3d viewer) {
    final List<Segment> segments = new ArrayList<>();
    for (final Direction face : Direction.values()) {
      if (pointsAt(box, face, viewer)) {
        final int[] corners = diagonalsOf(face);
        segments.add(diagonal(box, corners[0], corners[1]));
        segments.add(diagonal(box, corners[2], corners[3]));
      }
    }
    return List.copyOf(segments);
  }

  private static boolean pointsAt(Box box, Direction face, Vec3d viewer) {
    final Direction.Axis axis = face.getAxis();
    final double eye = viewer.getComponentAlongAxis(axis);
    return face.getDirection() == Direction.AxisDirection.POSITIVE
        ? eye > box.getMax(axis)
        : eye < box.getMin(axis);
  }

  private static int[] diagonalsOf(Direction face) {
    return switch (face) {
      case WEST -> new int[] {0, 3, 1, 2};
      case EAST -> new int[] {4, 7, 5, 6};
      case DOWN -> new int[] {0, 5, 1, 4};
      case UP -> new int[] {2, 7, 3, 6};
      case NORTH -> new int[] {0, 6, 2, 4};
      case SOUTH -> new int[] {1, 7, 3, 5};
    };
  }

  private static Segment diagonal(Box box, int from, int to) {
    return new Segment(corner(box, from), corner(box, to));
  }

  private static Vec3d corner(Box box, int index) {
    return new Vec3d(
        (index & 4) == 0 ? box.minX : box.maxX,
        (index & 2) == 0 ? box.minY : box.maxY,
        (index & 1) == 0 ? box.minZ : box.maxZ);
  }
}
