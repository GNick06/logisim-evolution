/*
 * Logisim-evolution - digital logic design tool and simulator
 * Copyright by the Logisim-evolution developers
 *
 * https://github.com/logisim-evolution/
 *
 * This is free software released under GNU GPLv3 license
 */

package com.cburch.logisim.circuit;

import com.cburch.logisim.data.Location;
import java.awt.Color;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public class NetHighlights {
  static final NetColor[] DEFAULT_PALETTE = {
          new NetColor(new Color(0, 120, 140), new Color(0, 215, 240)),     // cyan
          new NetColor(new Color(95, 25, 145), new Color(185, 95, 255)),    // purple
          new NetColor(new Color(155, 35, 105), new Color(255, 140, 205)),  // magenta
          new NetColor(new Color(145, 110, 0), new Color(235, 190, 0)),     // gold
          new NetColor(new Color(65, 85, 105), new Color(135, 155, 190)),   // slate / steel
          new NetColor(new Color(110, 60, 25), new Color(205, 135, 80)),    // brown / tan
  };

  private final Map<Location, NetColor> colors = new HashMap<>();   // Maps a given location to a colorset

  public boolean isEmpty() {return colors.isEmpty();}

  public void clear() {colors.clear();}

  public void cycle(Collection<Location> netPoints, boolean isReverse) {
    if (netPoints == null || netPoints.isEmpty()) return;

    NetColor current = null;
    for (final Location pt : netPoints) {
      final NetColor c = colors.get(pt);
      if (c != null) {
        current = c;
        break;
      }
    }
    final NetColor next = nextColor(current, isReverse);
    if (next == null)
      colors.keySet().removeAll(netPoints);
    else {
      for (final Location pt : netPoints)
        colors.put(pt, next);
    }
  }

  private static NetColor nextColor(NetColor current, boolean isReverse) {
    if (current == null)
      return isReverse ? DEFAULT_PALETTE[DEFAULT_PALETTE.length - 1] : DEFAULT_PALETTE[0];

    int idx = -1;
    for (int i = 0; i < DEFAULT_PALETTE.length; i++) {
      if (DEFAULT_PALETTE[i].equals(current)) {
        idx = i;
        break;
      }
    }

    final int nextIdx = isReverse ? idx - 1 : idx + 1;
    if (idx == -1 || nextIdx < 0 || nextIdx >= DEFAULT_PALETTE.length) return null;
    return DEFAULT_PALETTE[nextIdx];
  }

  public NetColor getColorAt(Location pt) {
    return colors.get(pt);
  }

  Map<Location, NetColor> getColors() {
    return Collections.unmodifiableMap(colors);
  }

  void replaceAll(Map<Location, NetColor> refreshed) {
    colors.clear();
    colors.putAll(refreshed);
  }
}
