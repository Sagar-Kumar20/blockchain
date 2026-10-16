package blockchain.supplychain.ui;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.Insets;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.table.JTableHeader;

/** Colours, fonts and ready-made styled components, so every screen looks the same. */
public final class UITheme {

    public static final String APP_NAME = "ChainTrack";

    public static final Color PRIMARY = new Color(30, 27, 75);
    public static final Color PRIMARY_LIGHT = new Color(79, 70, 229);
    public static final Color ACCENT = new Color(13, 148, 136);
    public static final Color SUCCESS = new Color(22, 128, 61);
    public static final Color WARNING = new Color(202, 112, 8);
    public static final Color DANGER = new Color(190, 30, 45);
    public static final Color PURPLE = new Color(126, 34, 206);
    public static final Color BACKGROUND = new Color(243, 244, 248);
    public static final Color CARD = Color.WHITE;
    public static final Color BORDER = new Color(217, 220, 230);
    public static final Color TEXT = new Color(30, 32, 40);
    public static final Color MUTED = new Color(105, 112, 125);
    public static final Color FLAGGED = new Color(255, 214, 214);

    private UITheme() {
    }

    public static Font font(int style, int size) {
        return new Font("Segoe UI", style, size);
    }

    public static Font mono(int size) {
        return new Font(Font.MONOSPACED, Font.PLAIN, size);
    }

    public static JButton button(String text, Color background) {
        JButton b = new JButton(text);
        b.setFont(font(Font.BOLD, 13));
        b.setBackground(background);
        b.setForeground(Color.WHITE);
        b.setOpaque(true);
        b.setFocusPainted(false);
        b.setBorderPainted(false);
        b.setMargin(new Insets(2, 6, 2, 6));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    public static JButton primaryButton(String text) { return button(text, PRIMARY_LIGHT); }
    public static JButton accentButton(String text)  { return button(text, ACCENT); }
    public static JButton dangerButton(String text)  { return button(text, DANGER); }
    public static JButton greyButton(String text)    { return button(text, MUTED); }

    /** A white box used to group information. */
    public static JPanel card() {
        JPanel p = new JPanel(null);
        p.setBackground(CARD);
        p.setBorder(BorderFactory.createLineBorder(BORDER));
        return p;
    }

    public static void styleTable(JTable table) {
        table.setRowHeight(26);
        table.setFont(font(Font.PLAIN, 13));
        table.setGridColor(BORDER);
        table.setSelectionBackground(new Color(199, 210, 254));
        table.setSelectionForeground(TEXT);
        table.setAutoCreateRowSorter(true);          // click a header to sort
        table.setFillsViewportHeight(true);
        table.setBackground(CARD);
        table.setDefaultRenderer(Object.class, new LedgerCellRenderer());
        table.setDefaultRenderer(Number.class, new LedgerCellRenderer());
        JTableHeader header = table.getTableHeader();
        header.setFont(font(Font.BOLD, 13));
        header.setBackground(PRIMARY);
        header.setForeground(Color.WHITE);
        header.setReorderingAllowed(false);
    }

    public static void setColumnWidths(JTable table, int... widths) {
        for (int i = 0; i < widths.length && i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
    }
}
