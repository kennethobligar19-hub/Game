package game.entity;

import java.awt.Graphics2D;

/** ABSTRACTION: anything that can be drawn promises a draw() method, nothing more. */
public interface Drawable {
    void draw(Graphics2D g);
}
