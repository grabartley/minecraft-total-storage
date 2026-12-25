package com.grahambartley.totalstorage.sort;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.totalstorage.config.SortOrdering;
import com.grahambartley.totalstorage.tag.PresetTag;
import com.grahambartley.totalstorage.transaction.FakeSlot;
import com.grahambartley.totalstorage.transaction.OperationResult;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class SortArrangementTest {
  private static final int STACK = 64;

  private static final Comparator<SortCandidate> BY_REGISTRY_ID =
      SortComparator.forOrdering(SortOrdering.REGISTRY_ID);

  private static final BiFunction<String, Long, SortCandidate> CANDIDATES =
      (variant, count) -> TestCandidates.of(PresetTag.STONE, variant, "", variant, count, STACK);

  private static List<FakeSlot> container(int slots) {
    final List<FakeSlot> made = new ArrayList<>(slots);
    for (int slot = 0; slot < slots; slot++) {
      made.add(new FakeSlot(STACK));
    }
    return made;
  }

  private static List<String> contentsOf(List<FakeSlot> slots) {
    return slots.stream()
        .map(slot -> slot.isResourceBlank() ? "-" : slot.getResource() + "x" + slot.getAmount())
        .toList();
  }

  private static long totalIn(List<FakeSlot> slots) {
    return slots.stream().mapToLong(FakeSlot::getAmount).sum();
  }

  private static <T> T committed(Function<TransactionContext, T> work) {
    try (Transaction transaction = Transaction.openOuter()) {
      final T result = work.apply(transaction);
      transaction.commit();
      return result;
    }
  }

  private static SortPlan<String> planFor(List<FakeSlot> slots) {
    return SortArrangement.of(slots, STACK, CANDIDATES, BY_REGISTRY_ID);
  }

  @Test
  void anEmptyContainerPlansNothing() {
    assertTrue(planFor(container(3)).isEmpty());
  }

  @Test
  void partStacksOfOneItemArePlannedAsOneStack() {
    List<FakeSlot> slots = container(4);
    slots.get(0).set("cobblestone", 30L);
    slots.get(2).set("cobblestone", 20L);

    SortPlan<String> plan = planFor(slots);

    assertEquals(1, plan.size());
    assertEquals(50L, plan.total());
  }

  @Test
  void anItemBeyondOneStackIsPlannedAsAFullStackAndARemainder() {
    List<FakeSlot> slots = container(4);
    slots.get(0).set("cobblestone", 64L);
    slots.get(1).set("cobblestone", 10L);

    SortPlan<String> plan = planFor(slots);

    assertEquals(List.of(64L, 10L), plan.stacks().stream().map(SortHolding::count).toList());
  }

  @Test
  void aContainerAlreadyHoldingTheArrangementMatchesIt() {
    List<FakeSlot> slots = container(3);
    slots.get(0).set("cobblestone", 50L);

    assertTrue(SortArrangement.matches(slots, planFor(slots)));
  }

  @Test
  void aContainerWithGapsDoesNotMatchTheArrangement() {
    List<FakeSlot> slots = container(3);
    slots.get(1).set("cobblestone", 50L);

    assertFalse(SortArrangement.matches(slots, planFor(slots)));
  }

  @Test
  void aContainerWithScatteredPartStacksDoesNotMatchTheArrangement() {
    List<FakeSlot> slots = container(3);
    slots.get(0).set("cobblestone", 30L);
    slots.get(1).set("cobblestone", 20L);

    assertFalse(SortArrangement.matches(slots, planFor(slots)));
  }

  @Test
  void applyingAnArrangementCompactsTheContainerAndConservesEverything() {
    List<FakeSlot> slots = container(5);
    slots.get(0).set("stone", 10L);
    slots.get(2).set("cobblestone", 30L);
    slots.get(4).set("cobblestone", 20L);
    long before = totalIn(slots);

    OperationResult<Long> result =
        committed(transaction -> SortArrangement.apply(slots, planFor(slots), transaction));

    assertTrue(result.committed());
    assertEquals(List.of("cobblestonex50", "stonex10", "-", "-", "-"), contentsOf(slots));
    assertEquals(before, totalIn(slots));
  }

  @Test
  void applyingAnArrangementTwiceLeavesTheSecondPassWithNothingToDo() {
    List<FakeSlot> slots = container(4);
    slots.get(1).set("cobblestone", 12L);
    slots.get(3).set("cobblestone", 5L);

    committed(transaction -> SortArrangement.apply(slots, planFor(slots), transaction));

    assertTrue(SortArrangement.matches(slots, planFor(slots)));
  }

  @Test
  void anArrangementNeedingMoreSlotsThanTheContainerHasIsRolledBack() {
    List<FakeSlot> wide = container(3);
    wide.get(0).set("stone", 1L);
    wide.get(1).set("cobblestone", 1L);
    wide.get(2).set("coal", 1L);
    SortPlan<String> plan = planFor(wide);
    List<FakeSlot> narrow = container(2);

    OperationResult<Long> result =
        committed(transaction -> SortArrangement.apply(narrow, plan, transaction));

    assertTrue(result.rolledBack());
    assertEquals(0L, totalIn(narrow));
  }

  @Test
  void applyingAnEmptyPlanIsRolledBackRatherThanEmptyingTheContainer() {
    List<FakeSlot> slots = container(2);
    slots.get(0).set("stone", 4L);

    OperationResult<Long> result =
        committed(transaction -> SortArrangement.apply(slots, SortPlan.nothing(), transaction));

    assertTrue(result.rolledBack());
    assertEquals(4L, totalIn(slots));
  }

  @Test
  void mergingOverflowsIntoAFullStackAndARemainder() {
    assertEquals(
        List.of("minecraft:cobblestone x64", "minecraft:cobblestone x26"),
        stacksOf(
            planFor(
                holding("minecraft:cobblestone", 60L, "minecraft:cobblestone", 30L),
                SortOrdering.REGISTRY_ID)));
  }

  @Test
  void differentVariantsAreNeverMergedAndFollowTheOrderingRatherThanTheirSlots() {
    assertEquals(
        List.of("minecraft:andesite x10", "minecraft:cobblestone x10"),
        stacksOf(
            planFor(
                holding("minecraft:cobblestone", 10L, "minecraft:andesite", 10L),
                SortOrdering.REGISTRY_ID)));
  }

  @Test
  void categoryOutranksIdentifierSoItemsStayGroupedByPreset() {
    assertEquals(
        List.of("minecraft:oak_log x1", "minecraft:andesite x1"),
        stacksOf(
            planFor(
                holding("minecraft:andesite", 1L, "minecraft:oak_log", 1L),
                SortOrdering.REGISTRY_ID)));
  }

  @Test
  void aMergedItemRespectsItsOwnStackLimitRatherThanSixtyFour() {
    assertEquals(
        List.of("minecraft:golden_apple x16", "minecraft:golden_apple x4"),
        stacksOf(
            planFor(
                holding("minecraft:golden_apple", 10L, "minecraft:golden_apple", 10L),
                SortOrdering.REGISTRY_ID)));
  }

  @ParameterizedTest
  @EnumSource(SortOrdering.class)
  void everyOrderingConservesEachItemWithoutNeedingMoreStacks(SortOrdering ordering) {
    SortPlan<String> plan = planFor(messy(), ordering);

    Map<String, Long> kept =
        plan.stacks().stream()
            .collect(
                Collectors.groupingBy(
                    SortHolding::variant, Collectors.summingLong(SortHolding::count)));
    assertEquals(
        Map.of(
            "minecraft:cobblestone", 80L, "minecraft:oak_log", 5L, "minecraft:golden_apple", 23L),
        kept);
    assertEquals(108L, plan.total());
    assertTrue(plan.size() <= messy().size());
  }

  @ParameterizedTest
  @EnumSource(SortOrdering.class)
  void arrangingAnArrangementChangesNothing(SortOrdering ordering) {
    SortPlan<String> once = planFor(messy(), ordering);
    List<FakeSlot> arranged = container(once.size());
    for (int slot = 0; slot < once.size(); slot++) {
      arranged.get(slot).set(once.stacks().get(slot).variant(), once.stacks().get(slot).count());
    }

    assertEquals(stacksOf(once), stacksOf(planFor(arranged, ordering)));
  }

  @Test
  void aPlanCannotBeChangedByCallers() {
    SortPlan<String> plan = planFor(messy(), SortOrdering.REGISTRY_ID);

    assertThrows(UnsupportedOperationException.class, () -> plan.stacks().remove(0));
  }

  @Test
  void arrangingWithoutSlotsOrAnOrderingIsRejected() {
    List<FakeSlot> slots = container(1);

    assertThrows(
        NullPointerException.class,
        () -> SortArrangement.of(null, STACK, CANDIDATES, BY_REGISTRY_ID));
    assertThrows(
        NullPointerException.class, () -> SortArrangement.of(slots, STACK, CANDIDATES, null));
  }

  private static List<FakeSlot> messy() {
    List<FakeSlot> slots = container(5);
    slots.get(0).set("minecraft:cobblestone", 40L);
    slots.get(1).set("minecraft:oak_log", 5L);
    slots.get(2).set("minecraft:cobblestone", 40L);
    slots.get(3).set("minecraft:golden_apple", 7L);
    slots.get(4).set("minecraft:golden_apple", 16L);
    return slots;
  }

  private static List<FakeSlot> holding(
      String first, long firstCount, String second, long secondCount) {
    List<FakeSlot> slots = container(2);
    slots.get(0).set(first, firstCount);
    slots.get(1).set(second, secondCount);
    return slots;
  }

  private static SortPlan<String> planFor(List<FakeSlot> slots, SortOrdering ordering) {
    return SortArrangement.of(
        slots, STACK, SortArrangementTest::catalogued, SortComparator.forOrdering(ordering));
  }

  private static SortCandidate catalogued(String variant, long count) {
    return switch (variant) {
      case "minecraft:oak_log" ->
          TestCandidates.of(PresetTag.WOOD, variant, "", variant, count, STACK);
      case "minecraft:golden_apple" ->
          TestCandidates.of(PresetTag.FOOD, variant, "", variant, count, 16);
      default -> TestCandidates.of(PresetTag.STONE, variant, "", variant, count, STACK);
    };
  }

  private static List<String> stacksOf(SortPlan<String> plan) {
    return plan.stacks().stream().map(stack -> stack.variant() + " x" + stack.count()).toList();
  }
}
