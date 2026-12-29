package apphost.services;

import core.contracts.IComponentLogger;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * Host cài đặt Required Interface {@link IComponentLogger} và tiêm vào từng Plugin.
 * Lưu tối đa 50 dòng log mới nhất trong bộ nhớ (thread-safe bằng synchronized).
 */
@Service
public class HostLoggerService implements IComponentLogger {

    private static final int MAX_ENTRIES = 50;
    private final Deque<LogEntry> entries = new ArrayDeque<>();

    @Override
    public synchronized void log(String componentName, String message) {
        entries.addFirst(new LogEntry(LocalDateTime.now(), componentName, message));
        while (entries.size() > MAX_ENTRIES) {
            entries.removeLast();
        }
    }

    /** Trả về danh sách log, mới nhất lên đầu. */
    public synchronized List<LogEntry> getLogs() {
        return new ArrayList<>(entries);
    }

    public synchronized void clearLogs() {
        entries.clear();
    }
}
