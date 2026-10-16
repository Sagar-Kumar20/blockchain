package blockchain.supplychain.ui;

import blockchain.supplychain.model.Product;
import blockchain.supplychain.model.ProductStatus;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.JPanel;

/** Draws the product's journey Manufacturer -> Distributor -> Retailer -> Consumer. */
public class JourneyPanel extends JPanel {

    private static final String[] STAGES = {"Manufacturer", "Distributor", "Retailer", "Consumer"};

    private int reached = -1;            // last stage reached
    private boolean inTransit;

    public JourneyPanel() {
        setOpaque(false);
    }

    public void showProduct(Product p) {
        if (p == null) {
            reached = -1;
        } else if (p.getStatus() == ProductStatus.SOLD) {
            reached = 3;
        } else {
            switch (p.getCurrentOwnerRole()) {
                case DISTRIBUTOR: reached = 1; break;
                case RETAILER:    reached = 2; break;
                default:          reached = 0; break;
            }
        }
        inTransit = p != null && p.getStatus() == ProductStatus.IN_TRANSIT;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int n = STAGES.length;
        int r = 15;
        int cy = 24;
        int step = (getWidth() - 100) / (n - 1);
        for (int i = 0; i < n - 1; i++) {
            int x1 = 50 + i * step + r;
            int x2 = 50 + (i + 1) * step - r;
            boolean done = i + 1 <= reached;
            boolean transit = inTransit && i == reached;
            if (transit) {
                g2.setColor(UITheme.WARNING);
                g2.setStroke(new BasicStroke(4, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1, new float[] {8, 7}, 0));
            } else {
                g2.setColor(done ? UITheme.ACCENT : UITheme.BORDER);
                g2.setStroke(new BasicStroke(4));
            }
            g2.drawLine(x1, cy, x2, cy);
            if (transit) {
                g2.setFont(UITheme.font(Font.BOLD, 11));
                String s = "IN TRANSIT";
                g2.drawString(s, (x1 + x2 - g2.getFontMetrics().stringWidth(s)) / 2, cy - 8);
            }
        }
        for (int i = 0; i < n; i++) {
            int cx = 50 + i * step;
            boolean done = i <= reached;
            g2.setColor(done ? UITheme.ACCENT : Color.WHITE);
            g2.fillOval(cx - r, cy - r, 2 * r, 2 * r);
            g2.setStroke(new BasicStroke(2));
            g2.setColor(done ? UITheme.ACCENT : UITheme.BORDER);
            g2.drawOval(cx - r, cy - r, 2 * r, 2 * r);
            g2.setColor(done ? Color.WHITE : UITheme.MUTED);
            g2.setFont(UITheme.font(Font.BOLD, 13));
            String num = String.valueOf(i + 1);
            g2.drawString(num, cx - g2.getFontMetrics().stringWidth(num) / 2, cy + 5);
            g2.setColor(done ? UITheme.TEXT : UITheme.MUTED);
            g2.setFont(UITheme.font(done ? Font.BOLD : Font.PLAIN, 12));
            g2.drawString(STAGES[i], cx - g2.getFontMetrics().stringWidth(STAGES[i]) / 2, cy + r + 18);
        }
        g2.dispose();
    }
}
