package blockchain.supplychain.util;

import blockchain.supplychain.exception.DatabaseException;
import blockchain.supplychain.exception.SupplyChainException;
import java.awt.Component;
import javax.swing.JOptionPane;

/** Pop-up messages, so errors are visible to the user (not only in the console). */
public final class MessageUtil {

    private MessageUtil() {
    }

    public static void info(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Information", JOptionPane.INFORMATION_MESSAGE);
    }

    public static void error(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Error", JOptionPane.ERROR_MESSAGE);
    }

    public static void error(Component parent, Throwable error) {
        // Expected business errors only need the pop-up; unexpected ones are also printed.
        if (!(error instanceof SupplyChainException) || error instanceof DatabaseException) {
            error.printStackTrace();
        }
        error(parent, error.getMessage() != null ? error.getMessage() : error.toString());
    }

    public static boolean confirm(Component parent, String message) {
        return JOptionPane.showConfirmDialog(parent, message, "Please Confirm",
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE) == JOptionPane.YES_OPTION;
    }
}
