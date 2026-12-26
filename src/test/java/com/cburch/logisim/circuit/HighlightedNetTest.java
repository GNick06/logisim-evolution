/*
 * Logisim-evolution - digital logic design tool and simulator
 * Copyright by the Logisim-evolution developers
 *
 * https://github.com/logisim-evolution/
 *
 * This is free software released under GNU GPLv3 license
 */

package com.cburch.logisim.circuit;

import com.cburch.logisim.data.BitWidth;
import com.cburch.logisim.data.Location;
import com.cburch.logisim.data.Value;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

public class HighlightedNetTest {
  @Test
  public void testNetColorEqualityAndHashCode() {
    final Color dark = new Color(10, 20, 30);
    final Color light = new Color(110, 120, 130);

    final HighlightedNet.NetColor c1 = new HighlightedNet.NetColor(dark, light);
    final HighlightedNet.NetColor c2 = new HighlightedNet.NetColor(new Color(10, 20, 30), new Color(110, 120, 130));
    final HighlightedNet.NetColor other = new HighlightedNet.NetColor(Color.BLACK, light);

    assertEquals(dark, c1.dark());
    assertEquals(light, c1.light());
    assertEquals(c1, c2);
    assertEquals(c1.hashCode(), c2.hashCode());
    assertNotEquals(c1, other);
    assertNotEquals(null, c1);
  }

  @Test
  public void testValueAndNetColorMappingPreservesErrorStates() {
    final Color low = new Color(0, 120, 140);
    final Color high = new Color(0, 215, 240);
    final Color bus = new Color(20, 30, 40);
    final HighlightedNet.NetColor netColor = new HighlightedNet.NetColor(low, high);

    // Custom low/high/bus mapping on Value
    Assertions.assertEquals(low, Value.FALSE.getColor(low, high, bus));
    assertEquals(high, Value.TRUE.getColor(low, high, bus));
    assertEquals(bus, Value.createKnown(4, 0b1010).getColor(low, high, bus));

    // NetColor uses dark for both FALSE and multi-but buses
    assertEquals(low, netColor.getColor(Value.FALSE));
    assertEquals(high, netColor.getColor(Value.TRUE));
    assertEquals(low, netColor.getColor(Value.createKnown(8, 0xAB)));

    // Error, NIL, and UNKNOWN must always keep standard Logisim colors
    assertEquals(Value.errorColor, netColor.getColor(Value.ERROR));
    assertEquals(Value.errorColor, netColor.getColor(Value.createError(BitWidth.create(4))));
    assertEquals(Value.nilColor, netColor.getColor(Value.NIL));
    assertEquals(Value.unknownColor, netColor.getColor(Value.UNKNOWN));
  }

  @Test
  public void testHighlightedNetPointsDefensiveCopyAndIntersects() {
    final Location p1 = Location.create(10, 20, false);
    final Location p2 = Location.create(30, 20, false);
    final Location p3 = Location.create(50, 20, false);
    final HighlightedNet.NetColor color = new HighlightedNet.NetColor(Color.DARK_GRAY, Color.LIGHT_GRAY);

    final HashSet<Location> input = new HashSet<>(Set.of(p1, p2));
    final HighlightedNet net = new HighlightedNet(input, color);

    // Mutating original collection must not affect HighlightedNet
    input.add(p3);
    assertEquals(Set.of(p1, p2), net.getPoints());

    // Return points must be unmodifiable
    assertThrows(UnsupportedOperationException.class, () -> net.getPoints().add(p3));

    assertTrue(net.intersects(Set.of(p2, p3)));
    assertFalse(net.intersects(Set.of(p3)));
    assertFalse(net.intersects(Set.of()));
    assertFalse(net.intersects(null));

    net.setPoints(Set.of(p3));
    assertEquals(Set.of(p3), net.getPoints());
    assertTrue(net.intersects(Set.of(p3)));
  }

  @Test
  public void testWireSetGetPoints() {
    assertTrue(WireSet.EMPTY.getPoints().isEmpty());

    final Location a = Location.create(0, 0, false);
    final Location b = Location.create(20, 0, false);
    final Location c = Location.create(20, 40, false);

    final Wire w1 = Wire.create(a, b);
    final Wire w2 = Wire.create(b, c);

    final WireSet wireSet = new WireSet(Set.of(w1, w2));
    assertEquals(Set.of(a, b, c), wireSet.getPoints());
    assertThrows(UnsupportedOperationException.class, () -> wireSet.getPoints().add(a));
  }
}
