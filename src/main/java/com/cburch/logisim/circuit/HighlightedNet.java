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
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

public class HighlightedNet {
  public static final class NetColor {
    private final Color dark;   // logic-LOW
    private final Color light;  // logic-HIGH

    public NetColor(Color dark, Color light) {
      this.dark = dark;
      this.light = light;
    }

    public Color dark() {return dark;}

    public Color light() {return light;}

    public Color getColor(Value val) {return val.getColor(dark, light, dark);}

    @Override
    public boolean equals(Object o) {
      if (this == o)
        return true;
      if (! (o instanceof NetColor other))
        return false;
      return Objects.equals(dark, other.dark) && Objects.equals(light, other.light);
    }

    @Override
    public int hashCode() {
      return Objects.hash(dark, light);
    }
  }

  private Set<Location> points;   // endpoints of wire
  private NetColor color;         // color of wire

  public HighlightedNet(Collection<Location> points, NetColor color) {
    this.points = points == null ? Collections.emptySet() : new HashSet<>(points);
    this.color = color;
  }

  public Set<Location> getPoints() {
    return Collections.unmodifiableSet(points);
  }

  public NetColor getColor() {
    return color;
  }

  public void setPoints(Set<Location> points) {
    this.points = points == null ? Collections.emptySet() : new HashSet<>(points);
  }

  public boolean intersects(Collection<Location> other) {
    return other != null && !Collections.disjoint(points, other);
  }

  public void setColor(NetColor color) {this.color = color;}
}
