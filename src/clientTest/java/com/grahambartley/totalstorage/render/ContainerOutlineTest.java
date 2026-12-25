package com.grahambartley.totalstorage.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.grahambartley.totalstorage.storage.ContainerRole;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import net.minecraft.Bootstrap;
import net.minecraft.SharedConstants;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.enums.ChestType;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.BlockView;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

class ContainerOutlineTest {
  private static final double TOLERANCE = 1.0e-9;
  private static final Box BOX = new Box(0, 0, 0, 1, 2, 3);
  private static final Box BLOCK = new Box(0, 0, 0, 1, 1, 1);
  private static final Vec3d VIEWER = new Vec3d(9, 9, 9);
  private static final BlockPos CHEST = new BlockPos(4, 64, 4);

  @BeforeAll
  static void startMinecraft() {
    SharedConstants.createGameVersion();
    Bootstrap.initialize();
  }

  static Stream<Arguments> roles() {
    return Stream.of(
        Arguments.of(ContainerRole.GENERAL, true, 0),
        Arguments.of(ContainerRole.FILTERED, false, 36),
        Arguments.of(ContainerRole.EXCLUDED, true, 6),
        Arguments.of(null, true, 0));
  }

  @ParameterizedTest(name = "{0}: solid edges {1}, {2} extra lines")
  @MethodSource("roles")
  void everyRoleIsToldApartByShapeAndNotOnlyByColour(
      ContainerRole role, boolean solid, int segments) {
    assertEquals(solid, ContainerOutline.hasSolidEdges(role));
    assertEquals(segments, ContainerOutline.segments(role, BOX, VIEWER).size());
  }

  @Test
  void everyRoleHasItsOwnOpaqueColour() {
    final Set<Integer> colours = new HashSet<>();
    for (final ContainerRole role : ContainerRole.values()) {
      assertEquals(0xFF, ContainerOutline.colour(role) >>> 24);
      assertTrue(colours.add(ContainerOutline.colour(role)), role + " reuses a colour");
    }
    assertEquals(ContainerOutline.colour(ContainerRole.DEFAULT), ContainerOutline.colour(null));
  }

  @Test
  void aContainerInNoWorldIsOutlinedAlone() {
    assertEquals(new Box(CHEST), ContainerOutline.footprint(null, CHEST));
  }

  @ParameterizedTest(name = "{1} half facing {0}: partner at {2}, {3}")
  @CsvSource({
    "NORTH, LEFT, 1, 0",
    "NORTH, RIGHT, -1, 0",
    "EAST, RIGHT, 0, -1",
    "SOUTH, LEFT, -1, 0",
    "WEST, LEFT, 0, -1"
  })
  void bothHalvesOfADoubleChestShareOneOutline(
      Direction facing, ChestType type, int partnerX, int partnerZ) {
    final ChestBlock chest = mock(ChestBlock.class);
    final BlockPos partner = CHEST.add(partnerX, 0, partnerZ);

    final Box outline =
        ContainerOutline.footprint(
            world(
                chestState(chest, facing, type),
                partner,
                chestState(chest, facing, type.getOpposite())),
            CHEST);

    assertEquals(new Box(CHEST).union(new Box(partner)), outline);
  }

  @ParameterizedTest(name = "neighbour facing {0}, {1} half")
  @CsvSource({"SOUTH, RIGHT", "NORTH, LEFT", "NORTH, SINGLE"})
  void aNeighbourThatIsNotTheOtherHalfIsLeftOut(Direction facing, ChestType type) {
    final ChestBlock chest = mock(ChestBlock.class);

    assertEquals(
        new Box(CHEST),
        ContainerOutline.footprint(
            world(
                chestState(chest, Direction.NORTH, ChestType.LEFT),
                CHEST.east(),
                chestState(chest, facing, type)),
            CHEST));
  }

  @Test
  void aNeighbourOfAnotherKindOfChestIsLeftOut() {
    assertEquals(
        new Box(CHEST),
        ContainerOutline.footprint(
            world(
                chestState(mock(ChestBlock.class), Direction.NORTH, ChestType.LEFT),
                CHEST.east(),
                chestState(mock(ChestBlock.class), Direction.NORTH, ChestType.RIGHT)),
            CHEST));
  }

  @Test
  void aSingleChestIsOutlinedAlone() {
    final ChestBlock chest = mock(ChestBlock.class);

    assertEquals(
        new Box(CHEST),
        ContainerOutline.footprint(
            world(
                chestState(chest, Direction.NORTH, ChestType.SINGLE),
                CHEST.east(),
                chestState(chest, Direction.NORTH, ChestType.SINGLE)),
            CHEST));
  }

  @Test
  void aContainerThatIsNotAChestIsOutlinedAlone() {
    final BlockState barrel = mock(BlockState.class);
    when(barrel.getBlock()).thenReturn(mock(Block.class));

    assertEquals(
        new Box(CHEST), ContainerOutline.footprint(world(barrel, CHEST.east(), barrel), CHEST));
  }

  private static BlockView world(BlockState container, BlockPos beside, BlockState neighbour) {
    final BlockView world = mock(BlockView.class);
    when(world.getBlockState(CHEST)).thenReturn(container);
    when(world.getBlockState(beside)).thenReturn(neighbour);
    return world;
  }

  private static BlockState chestState(ChestBlock chest, Direction facing, ChestType type) {
    final BlockState state = mock(BlockState.class);
    when(state.getBlock()).thenReturn(chest);
    when(state.get(ChestBlock.FACING)).thenReturn(facing);
    when(state.get(ChestBlock.CHEST_TYPE)).thenReturn(type);
    return state;
  }

  @Test
  void everyEdgeIsSplitIntoDashes() {
    assertEquals(
        14.4,
        ContainerOutline.segments(ContainerRole.FILTERED, BOX, VIEWER).stream()
            .mapToDouble(segment -> segment.from().distanceTo(segment.to()))
            .sum(),
        TOLERANCE);
  }

  @Test
  void everyDashRunsAlongAnEdgeOfTheBox() {
    for (final ContainerOutline.Segment segment :
        ContainerOutline.segments(ContainerRole.FILTERED, BOX, VIEWER)) {
      final Vec3d from = segment.from();
      final Vec3d to = segment.to();
      final int fixedOnEdge =
          (from.x == to.x && onEdge(from.x, BOX.minX, BOX.maxX) ? 1 : 0)
              + (from.y == to.y && onEdge(from.y, BOX.minY, BOX.maxY) ? 1 : 0)
              + (from.z == to.z && onEdge(from.z, BOX.minZ, BOX.maxZ) ? 1 : 0);
      assertEquals(2, fixedOnEdge, "dash leaves the box edges: " + segment);
    }
  }

  @Test
  void theBottomFrontEdgeAlongXIsDashedFromCornerToCorner() {
    final List<ContainerOutline.Segment> edge =
        ContainerOutline.segments(ContainerRole.FILTERED, BOX, VIEWER).stream()
            .filter(segment -> segment.from().y == 0 && segment.to().y == 0)
            .filter(segment -> segment.from().z == 0 && segment.to().z == 0)
            .filter(segment -> segment.from().x != segment.to().x)
            .toList();

    assertEquals(3, edge.size());
    assertSpan(edge.get(0), 0.0, 0.2);
    assertSpan(edge.get(1), 0.4, 0.6);
    assertSpan(edge.get(2), 0.8, 1.0);
    assertTrue(edge.stream().allMatch(segment -> segment.from().x < segment.to().x));
  }

  private static void assertSpan(ContainerOutline.Segment segment, double start, double end) {
    assertEquals(start, segment.from().x, TOLERANCE);
    assertEquals(end, segment.to().x, TOLERANCE);
  }

  private static boolean onEdge(double value, double min, double max) {
    return value == min || value == max;
  }

  static Stream<Arguments> views() {
    return Stream.of(
        Arguments.of(
            "block seen straight on from the south",
            BLOCK,
            new Vec3d(0.5, 0.5, 6),
            EnumSet.of(Direction.SOUTH)),
        Arguments.of(
            "block seen from above, south and east",
            BLOCK,
            new Vec3d(3, 2, 4),
            EnumSet.of(Direction.EAST, Direction.UP, Direction.SOUTH)),
        Arguments.of(
            "block seen from below, north and west",
            BLOCK,
            new Vec3d(-2, -1, -3),
            EnumSet.of(Direction.WEST, Direction.DOWN, Direction.NORTH)),
        Arguments.of(
            "double chest along x seen from above and north",
            new Box(4, 64, -3, 6, 65, -2),
            new Vec3d(5, 67, -8),
            EnumSet.of(Direction.UP, Direction.NORTH)),
        Arguments.of(
            "swelled block seen from its east side",
            new Box(1.998, 69.998, 4.998, 3.002, 71.002, 6.002),
            new Vec3d(9, 70.5, 5.5),
            EnumSet.of(Direction.EAST)),
        Arguments.of(
            "viewer inside the box",
            BLOCK,
            new Vec3d(0.5, 0.5, 0.5),
            EnumSet.noneOf(Direction.class)),
        Arguments.of(
            "viewer level with a face is not in front of it",
            BLOCK,
            new Vec3d(1, 0.5, 0.5),
            EnumSet.noneOf(Direction.class)));
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("views")
  void onlyTheFacesThatPointAtTheViewerAreCrossed(
      String name, Box box, Vec3d viewer, Set<Direction> facing) {
    final Map<Direction, List<ContainerOutline.Segment>> byFace = byFace(box, viewer);

    assertEquals(facing, byFace.keySet(), name);
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("views")
  void everyEndSitsOnACornerOfTheBoxSoTheCrossIsTheSameSizeAsTheBox(
      String name, Box box, Vec3d viewer, Set<Direction> facing) {
    for (final ContainerOutline.Segment segment :
        ContainerOutline.segments(ContainerRole.EXCLUDED, box, viewer)) {
      for (final Vec3d end : List.of(segment.from(), segment.to())) {
        assertTrue(isOneOf(end.x, box.minX, box.maxX), name + " end off a corner on x: " + end);
        assertTrue(isOneOf(end.y, box.minY, box.maxY), name + " end off a corner on y: " + end);
        assertTrue(isOneOf(end.z, box.minZ, box.maxZ), name + " end off a corner on z: " + end);
      }
    }
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("views")
  void everyCrossedFaceCarriesTwoDiagonalsThatMeetAtItsCentre(
      String name, Box box, Vec3d viewer, Set<Direction> facing) {
    for (final List<ContainerOutline.Segment> diagonals : byFace(box, viewer).values()) {
      assertEquals(2, diagonals.size(), name);
      final ContainerOutline.Segment first = diagonals.get(0);
      final ContainerOutline.Segment second = diagonals.get(1);
      assertNotEquals(first.from(), second.from(), name + " draws the same diagonal twice");
      assertNotEquals(first.from(), second.to(), name + " draws the same diagonal twice");
      final Vec3d firstMiddle = midpoint(first);
      final Vec3d secondMiddle = midpoint(second);
      assertEquals(firstMiddle.x, secondMiddle.x, TOLERANCE, name);
      assertEquals(firstMiddle.y, secondMiddle.y, TOLERANCE, name);
      assertEquals(firstMiddle.z, secondMiddle.z, TOLERANCE, name);
    }
  }

  @Test
  void theSouthFaceOfABlockIsCrossedCornerToCorner() {
    assertEquals(
        List.of(
            new ContainerOutline.Segment(new Vec3d(0, 0, 1), new Vec3d(1, 1, 1)),
            new ContainerOutline.Segment(new Vec3d(0, 1, 1), new Vec3d(1, 0, 1))),
        ContainerOutline.segments(ContainerRole.EXCLUDED, BLOCK, new Vec3d(0.5, 0.5, 6)));
  }

  private static Map<Direction, List<ContainerOutline.Segment>> byFace(Box box, Vec3d viewer) {
    final Map<Direction, List<ContainerOutline.Segment>> byFace = new EnumMap<>(Direction.class);
    for (final ContainerOutline.Segment segment :
        ContainerOutline.segments(ContainerRole.EXCLUDED, box, viewer)) {
      byFace.computeIfAbsent(faceOf(box, segment), face -> new ArrayList<>()).add(segment);
    }
    return byFace;
  }

  private static Direction faceOf(Box box, ContainerOutline.Segment segment) {
    final List<Direction> flat = new ArrayList<>();
    for (final Direction.Axis axis : Direction.Axis.values()) {
      final double from = segment.from().getComponentAlongAxis(axis);
      if (from == segment.to().getComponentAlongAxis(axis)) {
        flat.add(
            Direction.from(
                axis,
                from == box.getMax(axis)
                    ? Direction.AxisDirection.POSITIVE
                    : Direction.AxisDirection.NEGATIVE));
      }
    }
    assertEquals(1, flat.size(), "not a face diagonal: " + segment);
    return flat.get(0);
  }

  private static Vec3d midpoint(ContainerOutline.Segment segment) {
    return segment.from().add(segment.to()).multiply(0.5);
  }

  private static boolean isOneOf(double value, double min, double max) {
    return Math.abs(value - min) < TOLERANCE || Math.abs(value - max) < TOLERANCE;
  }

  static Stream<Arguments> segments() {
    return Stream.of(
        Arguments.of(new Vec3d(0, 0, 0), new Vec3d(2, 0, 0), new Vec3d(1, 0, 0)),
        Arguments.of(new Vec3d(5, 3, -2), new Vec3d(5, -1, -2), new Vec3d(0, -1, 0)),
        Arguments.of(
            new Vec3d(0, 0, 0),
            new Vec3d(1, 1, 0),
            new Vec3d(0.7071067811865476, 0.7071067811865476, 0)),
        Arguments.of(
            new Vec3d(1, 0, 1),
            new Vec3d(0, 1, 0),
            new Vec3d(-0.5773502691896258, 0.5773502691896258, -0.5773502691896258)));
  }

  @ParameterizedTest
  @MethodSource("segments")
  void theNormalIsAUnitVectorPointingFromTheStartToTheEnd(Vec3d from, Vec3d to, Vec3d expected) {
    final Vec3d normal = new ContainerOutline.Segment(from, to).normal();

    assertEquals(expected.x, normal.x, TOLERANCE);
    assertEquals(expected.y, normal.y, TOLERANCE);
    assertEquals(expected.z, normal.z, TOLERANCE);
  }

  @Test
  void aSegmentCannotStartAndEndAtTheSamePoint() {
    assertThrows(
        IllegalArgumentException.class,
        () -> new ContainerOutline.Segment(new Vec3d(1, 2, 3), new Vec3d(1, 2, 3)));
  }
}
