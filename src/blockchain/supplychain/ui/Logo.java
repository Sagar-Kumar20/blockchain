package blockchain.supplychain.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;

/** Draws the logo - three linked blocks - at any size, using Java2D (no image files). */
public final class Logo {

    private Logo() {
    }

    public static void draw(Graphics2D g2, int x, int y, int size) {
        g2.setColor(Color.WHITE);
        g2.fillRoundRect(x, y, size, size, size / 3, size / 3);
        int b = size / 4;                 // block size
        int gap = (size - 3 * b) / 4;
        int cy = y + size / 2 - b / 2;
        g2.setStroke(new BasicStroke(Math.max(2f, size / 18f)));
        for (int i = 0; i < 3; i++) {
            int bx = x + gap + i * (b + gap);
            int by = cy + (i == 1 ? -b / 3 : b / 3);
            if (i > 0) {
                int px = x + gap + (i - 1) * (b + gap) + b;
                int py = cy + (i == 2 ? -b / 3 : b / 3) + b / 2;
                g2.setColor(UITheme.ACCENT);
                g2.drawLine(px, py, bx, by + b / 2);
            }
            g2.setColor(i == 1 ? UITheme.ACCENT : UITheme.PRIMARY_LIGHT);
            g2.fillRoundRect(bx, by, b, b, b / 3, b / 3);
        }
    }
}
