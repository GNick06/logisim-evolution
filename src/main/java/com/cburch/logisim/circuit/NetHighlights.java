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
import com.cburch.logisim.data.Value;
import java.awt.Color;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public class NetHighlights {
  public static final class NetColor {
    private final Color low;
    private final Color high;
    private final Color bus;

    public NetColor(Color low, Color high, Color bus) {
      this.low = low;
      this.high = high;
      this.bus = bus;
    }

    public NetColor(Color low, Color high) {
      this(low, high, low);
    }

    public Color getLow() {
      return low != null ? low : Value.falseColor;
    }

    public Color getHigh() {
      return high != null ? high : Value.trueColor;
    }

    public Color getBus() {
      return bus != null ? bus : Value.multiColor;
    }

    @Override
    public boolean equals(Object o) {
      if (this == o) return true;

      if (!(o instanceof NetColor other)) return false;

      return Objects.equals(getLow(), other.getLow()) && Objects.equals(getHigh(), other.getHigh()) && Objects.equals(getBus(), other.getBus());
    }

    @Override
    public int hashCode() {
      return Objects.hash(getLow(), getHigh(), getBus());
    }
  }

  static final NetColor[] DEFAULT_PALETTE = {
          new NetColor(new Color(0, 120, 140), new Color(0, 215, 240)),    // cyan
          new NetColor(new Color(95, 25, 145), new Color(185, 95, 255)),   // purple
          new NetColor(new Color(155, 35, 105), new Color(255, 140, 205)),   // magenta
          new NetColor(new Color(145, 110, 0), new Color(235, 190, 0)),    // gold
          new NetColor(new Color(65, 85, 105), new Color(135, 155, 190)),  // slate / steel
          new NetColor(new Color(110, 60, 25), new Color(205, 135, 80)),   // brown / tan
  };

  static final class Entry {
    private Set<Location> points;
    private NetColor color;

    Entry(Collection<Location> points, NetColor color) {
      this.points = points == null ? Collections.emptySet() : new HashSet<>(points);
      this.color = color;
    }

    boolean intersects(Collection<Location> other) {
      return other != null && !Collections.disjoint(points, other);
    }

    Set<Location> getPoints() {return points;}

    void setPoints(Set<Location> points) {
      this.points = points != null ? points : Collections.emptySet();
    }

    NetColor getColor() {return color;}
  }

  private final List<Entry> entries = new ArrayList<>();

  public boolean isEmpty() {return entries.isEmpty();}

  public void clear() {entries.clear();}

  public void cycle(Collection<Location> netPoints, boolean reverse) {
    if (netPoints == null || netPoints.isEmpty()) return;

    Entry existing = null;
    final Iterator<Entry> it = entries.iterator();
    while (it.hasNext()) {
      final Entry entry = it.next();
      if (entry.intersects(netPoints)) {
        if (existing == null)
          existing = entry;
        else
          it.remove();
      }
    }

    if (existing == null) {
      final NetColor first = reverse ? DEFAULT_PALETTE[DEFAULT_PALETTE.length - 1] : DEFAULT_PALETTE[0];
      entries.add(new Entry(netPoints, first));
      return;
    }

    int currentIndex = -1;
    for (int i = 0; i < DEFAULT_PALETTE.length; i++) {
      if (DEFAULT_PALETTE[i].equals(existing.color)) {
        currentIndex = i;
        break;
      }
    }

    final int nextIndex = reverse ? currentIndex - 1 : currentIndex + 1;
    if (currentIndex == -1 || nextIndex < 0 || nextIndex >= DEFAULT_PALETTE.length)
      entries.remove(existing);
    else {
      existing.color = DEFAULT_PALETTE[nextIndex];
      existing.points = new HashSet<>(netPoints);
    }
  }

  public NetColor getColorAt(Location pt) {
    for (final Entry entry : entries)
      if (entry.points.contains(pt))
        return entry.color;
    return null;
  }

  List<Entry> getEntries() {
    return entries;
  }
}
