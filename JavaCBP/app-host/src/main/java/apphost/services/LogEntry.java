package apphost.services;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Một dòng nhật ký. */
public class LogEntry {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final LocalDateTime timestamp;
    private final String componentName;
    private final String message;

    public LogEntry(LocalDateTime timestamp, String componentName, String message) {
        this.timestamp = timestamp;
        this.componentName = componentName;
        this.message = message;
    }

    public LocalDateTime getTimestamp() { return timestamp; }
    public String getComponentName() { return componentName; }
    public String getMessage() { return message; }
    public String getTimeText() { return timestamp.format(TIME); }
}
