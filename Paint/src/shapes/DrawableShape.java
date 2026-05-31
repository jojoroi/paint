package shapes;

import java.awt.Graphics2D;

/**
 * Common interface for all drawable shapes.
 * Every shape knows how to render itself via Graphics2D.
 */
public interface DrawableShape {
    void draw(Graphics2D g2d);
}
