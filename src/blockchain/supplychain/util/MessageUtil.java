package blockchain.supplychain.util;

import blockchain.supplychain.exception.DatabaseException;
import blockchain.supplychain.exception.SupplyChainException;
import java.awt.Component;
import java.util.Map;
import javax.swing.JOptionPane;

public final class MessageUtil {

    private static final AppLogger LOG = AppLogger.getLogger(MessageUtil.class);

    private MessageUtil() {
    }

    public static void info(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Information", JOptionPane.INFORMATION_MESSAGE);
    }

    public static void error(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Error", JOptionPane.ERROR_MESSAGE);
    }

    public static void error(Component parent, Throwable error) {
        String msg = error.getMessage() != null ? error.getMessage() : error.toString();
        if (!(error instanceof SupplyChainException) || error instanceof DatabaseException) {
            LOG.error("ui.error.displayed", msg, Map.of("exceptionType", error.getClass().getSimpleName()), error);
        }
        error(parent, msg);
    }

    public static boolean confirm(Component parent, String message) {
        return JOptionPane.showConfirmDialog(parent, message, "Please Confirm",
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE) == JOptionPane.YES_OPTION;
    }
}
