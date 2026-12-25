package com.grahambartley.totalstorage.screen;

public final class EnumCycle {
  private EnumCycle() {}

  public static <E extends Enum<E>> E next(E current) {
    return step(current, 1);
  }

  public static <E extends Enum<E>> E previous(E current) {
    return step(current, -1);
  }

  private static <E extends Enum<E>> E step(E current, int by) {
    final E[] values = current.getDeclaringClass().getEnumConstants();
    return values[Math.floorMod(current.ordinal() + by, values.length)];
  }
}
