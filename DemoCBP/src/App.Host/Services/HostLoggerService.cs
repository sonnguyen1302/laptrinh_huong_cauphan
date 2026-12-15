using System.Collections.Concurrent;
using Core.Contracts;

namespace App.Host.Services;

public record LogEntry(DateTime Timestamp, string ComponentName, string Message);

/// <summary>
/// Host cài đặt Required Interface <see cref="IComponentLogger"/> và tiêm vào từng Plugin.
/// Lưu tối đa 50 dòng log mới nhất trong bộ nhớ (thread-safe).
/// </summary>
public class HostLoggerService : IComponentLogger
{
    private const int MaxEntries = 50;
    private readonly ConcurrentQueue<LogEntry> _entries = new();

    public void Log(string componentName, string message)
    {
        _entries.Enqueue(new LogEntry(DateTime.Now, componentName, message));
        while (_entries.Count > MaxEntries && _entries.TryDequeue(out _)) { }
    }

    /// <summary>Trả về danh sách log, mới nhất lên đầu.</summary>
    public IReadOnlyList<LogEntry> GetLogs() => _entries.Reverse().ToList();

    public void ClearLogs() => _entries.Clear();
}
