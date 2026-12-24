/*
 * Logisim-evolution - digital logic design tool and simulator
 * Copyright by the Logisim-evolution developers
 *
 * https://github.com/logisim-evolution/
 *
 * This is free software released under GNU GPLv3 license
 */

package com.cburch.logisim.gui.main;

import com.cburch.logisim.circuit.Circuit;
import com.cburch.logisim.circuit.HighlightedNet;
import com.cburch.logisim.circuit.Wire;
import com.cburch.logisim.circuit.WireSet;
import com.cburch.logisim.comp.Component;
import com.cburch.logisim.comp.ComponentDrawContext;
import com.cburch.logisim.data.Location;
import com.cburch.logisim.data.Value;
import com.cburch.logisim.gui.generic.GridPainter;
import com.cburch.logisim.prefs.AppPreferences;
import com.cburch.logisim.proj.Project;
import com.cburch.logisim.tools.PokeTool;
import com.cburch.logisim.util.CollectionUtil;
import com.cburch.logisim.util.GraphicsUtil;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

class CanvasPainter implements PropertyChangeListener {
  private static final Set<Component> NO_COMPONENTS = Collections.emptySet();

  private final Canvas canvas;
  private final GridPainter grid;
  private Component haloedComponent = null;
  private Circuit haloedCircuit = null;
  private WireSet highlightedWires = WireSet.EMPTY;

  private static final HighlightedNet.NetColor[] NET_HIGHLIGHT_COLORS = {
          new HighlightedNet.NetColor(new Color(0, 120, 140), new Color(0, 215, 240)),    // cyan
          new HighlightedNet.NetColor(new Color(95, 25, 145), new Color(185, 95, 255)),   // purple
          new HighlightedNet.NetColor(new Color(155, 35, 105), new Color(255, 140, 205)),   // magenta
          new HighlightedNet.NetColor(new Color(145, 110, 0), new Color(235, 190, 0)),    // gold
          new HighlightedNet.NetColor(new Color(65, 85, 105), new Color(135, 155, 190)),  // slate / steel
          new HighlightedNet.NetColor(new Color(110, 60, 25), new Color(205, 135, 80)),   // brown / tan
  };

  private final Map<Circuit, List<HighlightedNet>> highlightedNets = new HashMap<>();

  CanvasPainter(Canvas canvas) {
    this.canvas = canvas;
    this.grid = new GridPainter(canvas);

    AppPreferences.ATTRIBUTE_HALO.addPropertyChangeListener(this);
    AppPreferences.CANVAS_BG_COLOR.addPropertyChangeListener(this);
    AppPreferences.GRID_BG_COLOR.addPropertyChangeListener(this);
    AppPreferences.GRID_DOT_COLOR.addPropertyChangeListener(this);
    AppPreferences.GRID_ZOOMED_DOT_COLOR.addPropertyChangeListener(this);
    AppPreferences.COMPONENT_COLOR.addPropertyChangeListener(this);
    AppPreferences.COMPONENT_SECONDARY_COLOR.addPropertyChangeListener(this);
    AppPreferences.COMPONENT_GHOST_COLOR.addPropertyChangeListener(this);
    AppPreferences.COMPONENT_ICON_COLOR.addPropertyChangeListener(this);
  }

  private void drawWidthIncompatibilityData(Graphics base, Graphics g, Project proj) {
    final var exceptions = proj.getCurrentCircuit().getWidthIncompatibilityData();
    if (CollectionUtil.isNullOrEmpty(exceptions)) return;

    final var fm = base.getFontMetrics(g.getFont());
    for (final var ex : exceptions) {
      final var common = ex.getCommonBitWidth();
      for (int i = 0; i < ex.size(); i++) {
        final var p = ex.getPoint(i);
        final var w = ex.getBitWidth(i);

        // ensure it hasn't already been drawn
        var drawn = false;
        for (var j = 0; j < i; j++) {
          if (ex.getPoint(j).equals(p)) {
            drawn = true;
            break;
          }
        }
        if (drawn) continue;

        // compute the caption combining all similar points
        final var caption = new StringBuilder("" + w.getWidth());
        for (var j = i + 1; j < ex.size(); j++) {
          if (ex.getPoint(j).equals(p)) {
            caption.append("/" + ex.getBitWidth(j));
            break;
          }
        }
        GraphicsUtil.switchToWidth(g, 2);
        if (common != null && !w.equals(common)) {
          g.setColor(Value.widthErrorHighlightColor);
          g.drawOval(p.getX() - 5, p.getY() - 5, 10, 10);
        }
        g.setColor(Value.widthErrorColor);
        g.drawOval(p.getX() - 4, p.getY() - 4, 8, 8);
        GraphicsUtil.switchToWidth(g, 3);
        GraphicsUtil.outlineText(
            g,
            caption.toString(),
            p.getX() + 4,
            p.getY() + 1 + fm.getAscent(),
            Value.widthErrorCaptionColor,
            common != null && !w.equals(common)
                ? Value.widthErrorHighlightColor
                : Value.widthErrorCaptionBgcolor);
      }
    }
    g.setColor(Color.BLACK);
    GraphicsUtil.switchToWidth(g, 1);
  }

  private void drawWithUserState(Graphics base, Graphics g, Project proj) {
    final var circ = proj.getCurrentCircuit();
    final var sel = proj.getSelection();
    final var dragTool = canvas.getDragTool();
    var hidden = (dragTool == null)
            ? NO_COMPONENTS
            : dragTool.getHiddenComponents(canvas);
    if (hidden == null) hidden = NO_COMPONENTS;

    // draw halo around component whose attributes we are viewing
    final var showHalo = AppPreferences.ATTRIBUTE_HALO.getBoolean();
    if (showHalo
        && haloedComponent != null
        && haloedCircuit == circ
        && !hidden.contains(haloedComponent)) {
      GraphicsUtil.switchToWidth(g, 3);
      g.setColor(Canvas.HALO_COLOR);
      final var bds = haloedComponent.getBounds(g).expand(5);
      final var width = bds.getWidth();
      final var height = bds.getHeight();
      final var a = Canvas.SQRT_2 * width;
      final var b = Canvas.SQRT_2 * height;
      g.drawOval(
          (int) Math.round(bds.getX() + width / 2.0 - a / 2.0),
          (int) Math.round(bds.getY() + height / 2.0 - b / 2.0),
          (int) Math.round(a),
          (int) Math.round(b));
      GraphicsUtil.switchToWidth(g, 1);
      g.setColor(Color.BLACK);
    }

    // draw circuit and selection
    final var circState = proj.getCircuitState();
    final var context = new ComponentDrawContext(canvas, circ, circState, base, g, false);
    context.setHighlightedWires(highlightedWires);
    context.setHighlightedNets(highlightedNets.getOrDefault(circ, Collections.emptyList()));
    circ.draw(context, hidden);
    if (!(proj.getTool() instanceof PokeTool)) {
      sel.draw(context, hidden);
    }

    // draw tool
    final var tool = dragTool != null ? dragTool : proj.getTool();
    if (tool != null && !canvas.isPopupMenuUp()) {
      final var gfxCopy = g.create();
      context.setGraphics(gfxCopy);
      tool.draw(canvas, context);
      gfxCopy.dispose();
    }
  }

  private void exposeHaloedComponent(Graphics gfx) {
    final var comp = haloedComponent;
    if (comp == null) return;
    final var bds = comp.getBounds(gfx).expand(7);
    final var width = bds.getWidth();
    final var height = bds.getHeight();
    final var a = Canvas.SQRT_2 * width;
    final var b = Canvas.SQRT_2 * height;
    canvas.repaint(
        (int) Math.round(bds.getX() + width / 2.0 - a / 2.0),
        (int) Math.round(bds.getY() + height / 2.0 - b / 2.0),
        (int) Math.round(a),
        (int) Math.round(b));
  }

  //
  // accessor methods
  //
  GridPainter getGridPainter() {
    return grid;
  }

  Component getHaloedComponent() {
    return haloedComponent;
  }

  //
  // painting methods
  //
  void paintContents(Graphics g, Project proj) {
    final var size = canvas.getSize();
    final double zoomFactor = canvas.getZoomFactor();

    grid.paintGrid(g);
    g.setColor(Color.black);

    final var gfxScaled = g.create();
    if (zoomFactor != 1.0 && gfxScaled instanceof Graphics2D g2d) {
      g2d.scale(zoomFactor, zoomFactor);
    }
    final var circ = proj.getCurrentCircuit();
    if (circ == null) {
      gfxScaled.dispose();
      return;
    }
    drawWithUserState(g, gfxScaled, proj);
    drawWidthIncompatibilityData(g, gfxScaled, proj);

    final var circState = proj.getCircuitState();
    final var ptContext = new ComponentDrawContext(canvas, circ, circState, g, gfxScaled);
    ptContext.setHighlightedWires(highlightedWires);
    gfxScaled.setColor(Color.RED);
    circState.drawOscillatingPoints(ptContext);
    gfxScaled.setColor(Color.BLUE);
    proj.getSimulator().drawStepPoints(ptContext);
    gfxScaled.setColor(Color.MAGENTA); // fixme
    proj.getSimulator().drawPendingInputs(ptContext);
    gfxScaled.dispose();
  }

  @Override
  public void propertyChange(PropertyChangeEvent event) {
    if (AppPreferences.GRID_BG_COLOR.isSource(event)
        || AppPreferences.GRID_DOT_COLOR.isSource(event)
        || AppPreferences.GRID_ZOOMED_DOT_COLOR.isSource(event)
        || AppPreferences.COMPONENT_COLOR.isSource(event)
        || AppPreferences.COMPONENT_SECONDARY_COLOR.isSource(event)
        || AppPreferences.COMPONENT_GHOST_COLOR.isSource(event)
        || AppPreferences.COMPONENT_ICON_COLOR.isSource(event)) {
      canvas.repaint();
    }
  }

  void setHaloedComponent(Circuit circ, Component comp) {
    if (comp == haloedComponent) return;
    final var g = canvas.getGraphics();
    exposeHaloedComponent(g);
    haloedCircuit = circ;
    haloedComponent = comp;
    exposeHaloedComponent(g);
  }

  //
  // mutator methods
  //
  void setHighlightedWires(WireSet value) {
    highlightedWires = value == null ? WireSet.EMPTY : value;
  }

  void toggleHighlightedNet(Circuit circ, Wire wire, boolean reverse) {
    if(circ == null || wire == null) return;
    final Set<Location> netPoints = circ.getWireSet(wire).getPoints();

    if (netPoints.isEmpty()) return;

    final List<HighlightedNet> nets = highlightedNets.computeIfAbsent(circ, k->new ArrayList<>());

    // Check for if the net is already highlighted
    HighlightedNet existing = null;
    final Iterator<HighlightedNet> it = nets.iterator();
    while (it.hasNext()) {
      final HighlightedNet net = it.next();
      if (net.intersects(netPoints)) {
        if(existing == null)
          existing = net;
        else
          it.remove();
      }
    }

    if (existing == null) {
      final HighlightedNet.NetColor initialColor= reverse ? NET_HIGHLIGHT_COLORS[NET_HIGHLIGHT_COLORS.length-1] : NET_HIGHLIGHT_COLORS[0];
      nets.add(new HighlightedNet(netPoints, initialColor));
      return;
    }

    final HighlightedNet.NetColor currentColor = existing.getColor();
    int currentIndex = -1;
    for (int i = 0; i< NET_HIGHLIGHT_COLORS.length; i++)
      if (NET_HIGHLIGHT_COLORS[i].equals(currentColor)) {
        currentIndex = i;
        break;
      }

    final int nextIndex = reverse ? currentIndex-1 : currentIndex+1;
    if (currentIndex == -1 || nextIndex  < 0 || nextIndex >= NET_HIGHLIGHT_COLORS.length) {
      nets.remove(existing);
      if (nets.isEmpty())
        highlightedNets.remove(circ);
    }
    else {
      existing.setColor(NET_HIGHLIGHT_COLORS[nextIndex]);
      existing.setPoints(netPoints);
    }
  }

  void clearHighlightedNets(Circuit circ) {
    if (circ == null) {
      highlightedNets.clear();
    }
    else {
      highlightedNets.remove(circ);
    }
  }
}
