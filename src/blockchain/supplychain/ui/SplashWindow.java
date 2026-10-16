package blockchain.supplychain.ui;

import blockchain.supplychain.blockchain.Block;
import blockchain.supplychain.service.BlockchainService;
import blockchain.supplychain.util.MessageUtil;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JWindow;
import javax.swing.SwingUtilities;

/**
 * Loading screen. It does REAL work on its own thread (implements Runnable):
 * it connects to the database and, on the very first run, mines the genesis
 * block. Screen updates go back to the UI thread with invokeLater().
 */
public class SplashWindow extends JWindow implements Runnable {

    private final JProgressBar progress = new JProgressBar(0, 100);
    private volatile Throwable startupError;

    public SplashWindow() {
        JPanel panel = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g2.setPaint(new GradientPaint(0, 0, UITheme.PRIMARY, getWidth(), getHeight(), UITheme.PRIMARY_LIGHT));
                g2.fillRect(0, 0, getWidth(), getHeight());
                Logo.draw(g2, getWidth() / 2 - 45, 40, 90);
                g2.setColor(Color.WHITE);
                g2.setFont(UITheme.font(Font.BOLD, 30));
                center(g2, UITheme.APP_NAME, 175);
                g2.setFont(UITheme.font(Font.PLAIN, 16));
                g2.setColor(new Color(205, 210, 255));
                center(g2, "Blockchain Supply Chain Management System", 205);
                g2.setFont(UITheme.font(Font.ITALIC, 13));
                center(g2, "Trace  |  Verify  |  Trust", 232);
                g2.dispose();
            }

            private void center(Graphics2D g2, String s, int y) {
                g2.drawString(s, (getWidth() - g2.getFontMetrics().stringWidth(s)) / 2, y);
            }
        };
        progress.setStringPainted(true);
        progress.setFont(UITheme.font(Font.PLAIN, 12));
        progress.setForeground(UITheme.ACCENT);
        progress.setBorder(BorderFactory.createEmptyBorder(0, 40, 25, 40));
        progress.setOpaque(false);
        panel.add(progress, BorderLayout.SOUTH);
        setContentPane(panel);
        setSize(560, 330);
        setLocationRelativeTo(null);
    }

    public void start() {
        setVisible(true);
        new Thread(this, "splash-loader").start();
    }

    @Override
    public void run() {
        try {
            step(10, "Starting application...", 300);
            step(35, "Connecting to the ledger database...", 300);
            step(55, "Checking genesis block...", 0);
            Block genesis = new BlockchainService().ensureGenesis();
            step(80, genesis == null ? "Blockchain found" : "Genesis block #0 mined", 400);
            step(100, "Ready", 300);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            startupError = e;                    // shown after the login window opens
        }
        SwingUtilities.invokeLater(() -> {
            dispose();
            LoginFrame login = new LoginFrame();
            login.setVisible(true);
            if (startupError != null) {
                MessageUtil.error(login, startupError);
            }
        });
    }

    private void step(int value, String text, long sleepMs) throws InterruptedException {
        SwingUtilities.invokeLater(() -> {
            progress.setValue(value);
            progress.setString(text + "  " + value + "%");
        });
        Thread.sleep(sleepMs);
    }
}
