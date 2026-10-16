package blockchain.supplychain.ui;

import blockchain.supplychain.model.ParticipantStatus;
import blockchain.supplychain.model.ProductStatus;
import blockchain.supplychain.model.TransactionType;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.util.Collections;
import java.util.Set;
import javax.swing.JTable;
import javax.swing.table.DefaultTableCellRenderer;

/**
 * Colours table cells by meaning (event type, product status, participant
 * status) and paints TAMPERED blocks with a red background.
 * It OVERRIDES a method of Swing's DefaultTableCellRenderer - Swing calls our
 * version for every cell (polymorphism).
 */
public class LedgerCellRenderer extends DefaultTableCellRenderer {

    private Set<Integer> flaggedBlocks = Collections.emptySet();

    /** Block numbers (first column) that should be shown in red. */
    public void setFlaggedBlocks(Set<Integer> flaggedBlocks) {
        this.flaggedBlocks = flaggedBlocks;
    }

    @Override
    public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                   boolean hasFocus, int row, int column) {
        Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
        c.setFont(table.getFont());
        c.setForeground(UITheme.TEXT);
        if (!isSelected) {
            c.setBackground(row % 2 == 0 ? UITheme.CARD : UITheme.BACKGROUND);
            Object first = table.getModel().getValueAt(table.convertRowIndexToModel(row), 0);
            if (first instanceof Integer && flaggedBlocks.contains(first)) {
                c.setBackground(UITheme.FLAGGED);
            }
        }
        Color color = colorFor(value);
        if (color != null) {
            c.setForeground(color);
            c.setFont(table.getFont().deriveFont(Font.BOLD));
        }
        return c;
    }

    static Color colorFor(Object value) {
        if (value instanceof TransactionType) {
            switch ((TransactionType) value) {
                case GENESIS:  return UITheme.PURPLE;
                case CREATED:  return UITheme.PRIMARY_LIGHT;
                case SHIPPED:  return UITheme.WARNING;
                case RECEIVED: return UITheme.ACCENT;
                default:       return UITheme.SUCCESS;
            }
        }
        if (value instanceof ProductStatus) {
            ProductStatus s = (ProductStatus) value;
            return s == ProductStatus.IN_TRANSIT ? UITheme.WARNING
                    : s == ProductStatus.SOLD ? UITheme.SUCCESS : UITheme.PRIMARY_LIGHT;
        }
        if (value instanceof ParticipantStatus) {
            ParticipantStatus s = (ParticipantStatus) value;
            return s == ParticipantStatus.ACTIVE ? UITheme.SUCCESS
                    : s == ParticipantStatus.PENDING ? UITheme.WARNING : UITheme.DANGER;
        }
        return null;
    }
}
