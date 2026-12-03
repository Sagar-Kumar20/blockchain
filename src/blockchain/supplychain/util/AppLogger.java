package blockchain.supplychain.util;

import blockchain.supplychain.config.AppConfig;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.Instant;
import java.util.Collections;
import java.util.Map;
import java.util.logging.ConsoleHandler;
import java.util.logging.FileHandler;
import java.util.logging.Formatter;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

public final class AppLogger {

    @SuppressWarnings("unused")
    private static final Logger ROOT = configureRoot();
    private final Logger delegate;

    private AppLogger(Class<?> owner) {
        this.delegate = Logger.getLogger(owner.getName());
    }

    public static AppLogger getLogger(Class<?> owner) {
        return new AppLogger(owner);
    }

    public void info(String event, String message, Map<String, Object> context) {
        log(Level.INFO, event, message, context, null);
    }

    public void warn(String event, String message, Map<String, Object> context) {
        log(Level.WARNING, event, message, context, null);
    }

    public void error(String event, String message, Map<String, Object> context, Throwable error) {
        log(Level.SEVERE, event, message, context, error);
    }

    private void log(Level level, String event, String message, Map<String, Object> context, Throwable error) {
        if (!delegate.isLoggable(level)) {
            return;
        }
        LogRecord record = new LogRecord(level, message);
        record.setLoggerName(delegate.getName());
        record.setParameters(new Object[] {event, context == null ? Collections.emptyMap() : context});
        record.setThrown(error);
        delegate.log(record);
    }

    private static Logger configureRoot() {
        Logger root = Logger.getLogger("blockchain.supplychain");
        root.setUseParentHandlers(false);
        Level level;
        try {
            level = Level.parse(AppConfig.getLogLevel().toUpperCase());
        } catch (IllegalArgumentException e) {
            level = Level.INFO;
        }
        root.setLevel(level);

        Formatter jsonFormatter = new JsonLogFormatter();
        ConsoleHandler console = new ConsoleHandler();
        console.setLevel(level);
        console.setFormatter(jsonFormatter);
        root.addHandler(console);

        try {
            Files.createDirectories(Paths.get("logs"));
            FileHandler fh = new FileHandler("logs/chaintrack-%g.log", 2_000_000, 5, true);
            fh.setLevel(level);
            fh.setFormatter(jsonFormatter);
            root.addHandler(fh);
        } catch (IOException ignored) {
        }
        return root;
    }

    private static final class JsonLogFormatter extends Formatter {
        @Override
        public String format(LogRecord r) {
            Object[] params = r.getParameters();
            String event = params != null && params.length > 0 ? String.valueOf(params[0]) : "app.log";
            @SuppressWarnings("unchecked")
            Map<String, Object> ctx = (params != null && params.length > 1 && params[1] instanceof Map)
                    ? (Map<String, Object>) params[1] : Collections.emptyMap();

            StringBuilder sb = new StringBuilder(256);
            sb.append("{\"timestamp\":\"").append(Instant.ofEpochMilli(r.getMillis())).append('"')
              .append(",\"level\":\"").append(r.getLevel().getName()).append('"')
              .append(",\"logger\":\"").append(escape(r.getLoggerName())).append('"')
              .append(",\"thread\":\"").append(escape(Thread.currentThread().getName())).append('"')
              .append(",\"event\":\"").append(escape(event)).append('"')
              .append(",\"message\":\"").append(escape(r.getMessage())).append('"');

            if (!ctx.isEmpty()) {
                sb.append(",\"context\":{");
                boolean first = true;
                for (Map.Entry<String, Object> e : ctx.entrySet()) {
                    if (!first) sb.append(',');
                    first = false;
                    sb.append('"').append(escape(e.getKey())).append("\":\"")
                      .append(escape(String.valueOf(e.getValue()))).append('"');
                }
                sb.append('}');
            }
            if (r.getThrown() != null) {
                Throwable t = r.getThrown();
                sb.append(",\"exception\":\"").append(escape(t.getClass().getName())).append('"')
                  .append(",\"exceptionMessage\":\"").append(escape(t.getMessage())).append('"');
            }
            return sb.append("}\n").toString();
        }

        private static String escape(String s) {
            if (s == null) return "";
            return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r");
        }
    }
}
