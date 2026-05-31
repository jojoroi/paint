import shapes.*;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Drawing canvas that supports:
 *  - Line, Rectangle, Circle, Donut tools (all two-click)
 *  - Live preview while hovering after the first click
 *  - Undo stack (stores snapshots of the pixel buffer)
 *  - Configurable stroke colour, fill colour, stroke width
 */
public class Canvas extends JPanel {

    // ── tool enum ──────────────────────────────────────────────────────────────
    public enum Tool { LINE, RECTANGLE, CIRCLE, DONUT }

    // ── state ──────────────────────────────────────────────────────────────────
    private BufferedImage image;
    private Graphics2D    g2d;

    private Tool    currentTool  = Tool.LINE;
    private Color   strokeColor  = Color.BLACK;
    private Color   fillColor    = null;          // null = no fill
    private float   strokeWidth  = 2f;

    private Point   firstClick   = null;
    private Point   mousePos     = null;          // for live preview

    // Undo: each entry is a copy of 'image' BEFORE the stroke was drawn
    private final Deque<BufferedImage> undoStack = new ArrayDeque<>();
    private static final int MAX_UNDO = 30;

    // ── constructor ────────────────────────────────────────────────────────────
    public Canvas(int width, int height) {
        setPreferredSize(new Dimension(width, height));
        initCanvas(width, height);
        addMouseListeners();
        addMouseMotionListeners();
    }

    // ── initialisation ─────────────────────────────────────────────────────────
    private void initCanvas(int width, int height) {
        image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        g2d   = createG2D(image);
        g2d.setColor(Color.WHITE);
        g2d.fillRect(0, 0, width, height);
    }

    private Graphics2D createG2D(BufferedImage img) {
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        return g;
    }

    // ── public API ─────────────────────────────────────────────────────────────
    public void setTool(Tool t)           { currentTool = t; firstClick = null; mousePos = null; repaint(); }
    public void setStrokeColor(Color c)   { strokeColor = c; }
    public void setFillColor(Color c)     { fillColor   = c; }
    public void clearFillColor()          { fillColor   = null; }
    public void setStrokeWidth(float w)   { strokeWidth = w; }

    /** Undo the last committed stroke. */
    public void undo() {
        if (!undoStack.isEmpty()) {
            image = undoStack.pop();
            g2d   = createG2D(image);
            firstClick = null;
            mousePos   = null;
            repaint();
        }
    }

    public boolean canUndo() { return !undoStack.isEmpty(); }

    // ── mouse listeners ────────────────────────────────────────────────────────
    private void addMouseListeners() {
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (firstClick == null) {
                    firstClick = e.getPoint();
                    mousePos   = e.getPoint();
                    repaint();
                } else {
                    commitShape(firstClick, e.getPoint());
                    firstClick = null;
                    mousePos   = null;
                    repaint();
                }
            }
        });
    }

    private void addMouseMotionListeners() {
        addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                if (firstClick != null) {
                    mousePos = e.getPoint();
                    repaint(); // triggers preview
                }
            }
        });
    }

    // ── commit a finished shape onto the persistent buffer ────────────────────
    private void commitShape(Point p1, Point p2) {
        pushUndo();
        buildShape(p1, p2).draw(g2d);
    }

    // ── build the appropriate shape ────────────────────────────────────────────
    private DrawableShape buildShape(Point p1, Point p2) {
        return switch (currentTool) {
            case LINE      -> new Line(p1.x, p1.y, p2.x, p2.y,
                                       strokeColor, strokeWidth);
            case RECTANGLE -> new Rect(p1.x, p1.y, p2.x - p1.x, p2.y - p1.y,
                                       strokeColor, fillColor, strokeWidth);
            case CIRCLE    -> {
                int r = (int) p1.distance(p2);
                yield new Circle(p1.x, p1.y, r, strokeColor, fillColor, strokeWidth);
            }
            case DONUT     -> {
                int outerR = (int) p1.distance(p2);
                int innerR = Math.max(1, outerR / 2);
                yield new Donut(p1.x, p1.y, outerR, innerR,
                                strokeColor, fillColor, strokeWidth);
            }
        };
    }

    // ── undo stack ─────────────────────────────────────────────────────────────
    private void pushUndo() {
        if (undoStack.size() >= MAX_UNDO) undoStack.removeLast();
        // Deep-copy the current image
        BufferedImage copy = new BufferedImage(image.getWidth(), image.getHeight(), image.getType());
        Graphics2D cg = copy.createGraphics();
        cg.drawImage(image, 0, 0, null);
        cg.dispose();
        undoStack.push(copy);
    }

    // ── painting ───────────────────────────────────────────────────────────────
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        // 1. Draw committed content
        g.drawImage(image, 0, 0, null);

        // 2. Draw live preview
        if (firstClick != null && mousePos != null) {
            Graphics2D pg = (Graphics2D) g.create();
            pg.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            pg.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.55f));
            buildShape(firstClick, mousePos).draw(pg);
            pg.dispose();
        }

        // 3. First-click anchor dot
        if (firstClick != null) {
            g.setColor(strokeColor);
            g.fillOval(firstClick.x - 4, firstClick.y - 4, 8, 8);
        }
    }
}
