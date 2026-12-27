/*
 * Logisim-evolution - digital logic design tool and simulator
 * Copyright by the Logisim-evolution developers
 *
 * https://github.com/logisim-evolution/
 *
 * This is free software released under GNU GPLv3 license
 */

package com.cburch.logisim.circuit;

import com.cburch.logisim.data.Value;

import java.awt.Color;
import java.util.Objects;

public class NetColor {
  private final Color low;
  private final Color high;
  private final Color bus;

  public NetColor(Color low, Color high, Color bus) {
    this.low = low != null ? low : Value.falseColor;
    this.high = high != null ? high : Value.trueColor;
    this.bus = bus != null ? bus : Value.multiColor;
  }

  public NetColor(Color low, Color high) {
    this(low, high, low);
  }

  public Color getLow() {
    return low;
  }

  public Color getHigh() {
    return high;
  }

  public Color getBus() {
    return bus;
  }

  public static Color resolveColor(NetColor color, Value val, boolean showState) {
    if (!showState)
      return color != null ? color.bus : Color.BLACK;
    return color != null ? val.getColor(color.low, color.high, color.bus) : val.getColor();
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) return true;

    if (!(o instanceof NetColor other)) return false;

    return Objects.equals(low, other.getLow()) && Objects.equals(high, other.getHigh()) && Objects.equals(bus, other.getBus());
  }

  @Override
  public int hashCode() {
    return Objects.hash(low, high, bus);
  }
}