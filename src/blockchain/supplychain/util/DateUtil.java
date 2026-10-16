package blockchain.supplychain.util;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

public final class DateUtil {

    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("dd-MM-yyyy hh:mm:ss a");

    private DateUtil() {
    }

    public static String format(long epochMillis) {
        return LocalDateTime.ofInstant(Instant.ofEpochMilli(epochMillis), ZoneId.systemDefault()).format(FORMAT);
    }

    private static final DateTimeFormatter SHORT = DateTimeFormatter.ofPattern("dd-MM-yy HH:mm:ss");

    /** Compact form for table columns. */
    public static String formatShort(long epochMillis) {
        return LocalDateTime.ofInstant(Instant.ofEpochMilli(epochMillis), ZoneId.systemDefault()).format(SHORT);
    }

    public static String format(LocalDateTime time) {
        return time == null ? "" : time.format(FORMAT);
    }
}
