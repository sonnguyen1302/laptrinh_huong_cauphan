package core.contracts;

import java.util.List;

/**
 * DTO mô tả phần giải thích quy tắc, công thức, thông số tham chiếu và bảng tra cứu
 * của một tính năng ({@link IToolComponent}). Host tự động hiển thị phần giải thích này
 * mà không cần biết chi tiết nghiệp vụ bên trong từng plugin.
 */
public class CalculationGuide {

    /** Một thẻ thông số nổi bật (VD: "Giảm trừ gia cảnh bản thân" → "11.000.000đ"). */
    public record HighlightStat(String label, String value) {
        public String getLabel() { return label; }
        public String getValue() { return value; }
    }

    private final List<String> notes;
    private final String formulaSummary;
    private final List<HighlightStat> highlights;
    private final String tableTitle;
    private final List<String> tableHeaders;
    private final List<List<String>> tableRows;

    public CalculationGuide(
            List<String> notes,
            String formulaSummary,
            List<HighlightStat> highlights,
            String tableTitle,
            List<String> tableHeaders,
            List<List<String>> tableRows) {
        this.notes = notes != null ? List.copyOf(notes) : List.of();
        this.formulaSummary = formulaSummary;
        this.highlights = highlights != null ? List.copyOf(highlights) : List.of();
        this.tableTitle = tableTitle;
        this.tableHeaders = tableHeaders != null ? List.copyOf(tableHeaders) : List.of();
        this.tableRows = tableRows != null ? List.copyOf(tableRows) : List.of();
    }

    public CalculationGuide(List<String> notes, String formulaSummary, List<HighlightStat> highlights) {
        this(notes, formulaSummary, highlights, null, List.of(), List.of());
    }

    public List<String> getNotes() {
        return notes;
    }

    public String getFormulaSummary() {
        return formulaSummary;
    }

    public List<HighlightStat> getHighlights() {
        return highlights;
    }

    public String getTableTitle() {
        return tableTitle;
    }

    public List<String> getTableHeaders() {
        return tableHeaders;
    }

    public List<List<String>> getTableRows() {
        return tableRows;
    }

    public boolean hasTable() {
        return !tableHeaders.isEmpty() && !tableRows.isEmpty();
    }
}
