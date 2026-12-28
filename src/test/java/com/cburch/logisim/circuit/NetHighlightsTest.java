/*
 * Logisim-evolution - digital logic design tool and simulator
 * Copyright by the Logisim-evolution developers
 *
 * https://github.com/logisim-evolution/
 *
 * This is free software released under GNU GPLv3 license
 */

package com.cburch.logisim.circuit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import com.cburch.logisim.data.BitWidth;
import com.cburch.logisim.data.Location;
import com.cburch.logisim.data.Value;
import org.junit.jupiter.api.Test;
import java.awt.Color;
import java.util.Set;

public class NetHighlightsTest {
  @Test
  public void testNetColorEqualityAndHashCode() {
    final Color low = new Color(10, 20, 30);
    final Color high = new Color(110, 120, 130);
    final Color bus = new Color(5, 10, 15);

    final NetColor c1 = new NetColor(low, high, bus);
    final NetColor c2 = new NetColor(new Color(10, 20, 30), new Color(110, 120, 130), new Color(5, 10 ,15));

    assertEquals(c1, c2);
    assertEquals(c1.hashCode(), c2.hashCode());
    assertNotEquals(c1, new NetColor(Color.BLACK, high, bus));
    assertEquals(low, new NetColor(low, high).getBus());
  }

  @Test
  public void testValueGetColorPreservesSpecialStates() {
    final Color low = new Color(0, 120, 140);
    final Color high = new Color(0, 215, 240);
    final Color bus = new Color(20, 30, 40);

    assertEquals(low, Value.FALSE.getColor(low, high, bus));
    assertEquals(high, Value.TRUE.getColor(low, high, bus));
    assertEquals(bus, Value.createKnown(4, 0b1010).getColor(low, high, bus));
    assertEquals(Value.errorColor, Value.ERROR.getColor(low, high, bus));
    assertEquals(Value.errorColor, Value.createError(BitWidth.create(4)).getColor(low, high, bus));
    assertEquals(Value.nilColor, Value.NIL.getColor(low, high, bus));
    assertEquals(Value.unknownColor, Value.UNKNOWN.getColor(low, high, bus));
  }

  @Test
  public void testNetColorResolveColor() {
    final Color low = new Color(0, 120, 140);
    final Color high = new Color(0, 215, 240);
    final Color bus = new Color(20, 30, 40);
    final NetColor color = new NetColor(low, high, bus);

    // When showState is false, always returns Color.BLACK
    assertEquals(Color.BLACK, NetColor.resolveColor(color, Value.TRUE, false));
    assertEquals(Color.BLACK, NetColor.resolveColor(color, Value.FALSE, false));
    assertEquals(Color.BLACK, NetColor.resolveColor(null, Value.TRUE, false));

    // When showState is true and custom net color is provided
    assertEquals(high, NetColor.resolveColor(color, Value.TRUE, true));
    assertEquals(low, NetColor.resolveColor(color, Value.FALSE, true));
    assertEquals(bus, NetColor.resolveColor(color, Value.createKnown(4, 0b1010), true));
    assertEquals(Value.errorColor, NetColor.resolveColor(color, Value.ERROR, true));
    assertEquals(Value.nilColor, NetColor.resolveColor(color, Value.NIL, true));
    assertEquals(Value.unknownColor, NetColor.resolveColor(color, Value.UNKNOWN, true));

    // When color is null, it should trigger dynamically the fallback to Logisim's default Value.getColor()
    assertEquals(Value.trueColor, NetColor.resolveColor(null, Value.TRUE, true));
    assertEquals(Value.falseColor, NetColor.resolveColor(null, Value.FALSE, true));
    assertEquals(Value.multiColor, NetColor.resolveColor(null, Value.createKnown(4, 0b1010), true));
  }

  @Test
  public void testCycleForwardBackwardAndClear() {
    final Location p1 = Location.create(10, 20, false);
    final Location p2 = Location.create(30, 20, false);
    final Set<Location> net = Set.of(p1, p2);
    final NetHighlights highlights = new NetHighlights();

    assertTrue(highlights.isEmpty());
    assertNull(highlights.getColorAt(p1));

   for (final NetColor expected : NetHighlights.DEFAULT_PALETTE) {
     highlights.cycle(net, false);
     assertFalse(highlights.isEmpty());
     assertEquals(expected, highlights.getColorAt(p1));
   }
   highlights.cycle(net, false);
   assertTrue(highlights.isEmpty());
   assertNull(highlights.getColorAt(p1));

   for (int i = NetHighlights.DEFAULT_PALETTE.length - 1; i >= 0; i--) {
     highlights.cycle(net, true);
     assertEquals(NetHighlights.DEFAULT_PALETTE[i], highlights.getColorAt(p2));
   }
   highlights.cycle(net, true);
   assertTrue(highlights.isEmpty());

   highlights.cycle(net, false);
   highlights.clear();
   assertTrue(highlights.isEmpty());
  }

  @Test
  public void testCycleDeduplicatesMergedNets() {
    final Location a = Location.create(0, 0, false);
    final Location b = Location.create(20, 0, false);
    final Location c = Location.create(40, 0, false);
    final NetHighlights highlights = new NetHighlights();

    highlights.cycle(Set.of(a), false);
    highlights.cycle(Set.of(b), false);
    highlights.cycle(Set.of(a, b, c), false);

    assertEquals(NetHighlights.DEFAULT_PALETTE[1], highlights.getColorAt(c));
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
