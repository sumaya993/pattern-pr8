import java.util.*;
import java.util.function.Function;
import java.util.stream.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.nio.file.*;
import java.io.*;

interface IReport {
    String generate();
    List<Map<String, Object>> getRows();
}

abstract class BaseReport implements IReport {
    protected List<Map<String, Object>> rows = new ArrayList<>();
    public List<Map<String, Object>> getRows() {
        return rows;
    }
    public String generate() {
        StringBuilder sb = new StringBuilder();
        if (rows.isEmpty()) {
            sb.append("Пустой отчет");
            return sb.toString();
        }
        List<String> keys = new ArrayList<>(rows.get(0).keySet());
        sb.append(String.join(" | ", keys)).append("\n");
        for (Map<String,Object> r : rows) {
            List<String> vals = keys.stream().map(k -> String.valueOf(r.getOrDefault(k,""))).collect(Collectors.toList());
            sb.append(String.join(" | ", vals)).append("\n");
        }
        return sb.toString();
    }
}

class SalesReport extends BaseReport {
    public SalesReport() {
        DateTimeFormatter f = DateTimeFormatter.ISO_DATE;
        rows = Arrays.asList(
                row("orderId","S001", "date", LocalDate.now().minusDays(10), "user","Дильназ", "amount", 12000.0),
                row("orderId","S002", "date", LocalDate.now().minusDays(5),  "user","Сумая", "amount", 25000.0),
                row("orderId","S003", "date", LocalDate.now().minusDays(3),  "user","Жеңіс", "amount", 40000.0),
                row("orderId","S004", "date", LocalDate.now().minusDays(1),  "user","Мадияр", "amount", 8000.0),
                row("orderId","S005", "date", LocalDate.now(),               "user","Дильназ", "amount", 15000.0)
        ).stream().map(m -> {
            Map<String,Object> mm = new LinkedHashMap<>();
            // preserve insertion order
            mm.putAll(m);
            return mm;
        }).collect(Collectors.toList());
    }
    private Map<String,Object> row(Object... kv) {
        Map<String,Object> m = new LinkedHashMap<>();
        for (int i=0;i<kv.length;i+=2) m.put(String.valueOf(kv[i]), kv[i+1]);
        return m;
    }
}

class UserReport extends BaseReport {
    public UserReport() {
        rows = Arrays.asList(
                userRow("u01","Дильназ","email","dilnaz@example.com","city","Almaty","joined",LocalDate.now().minusMonths(5)),
                userRow("u02","Сумая","email","sumaya@example.com","city","Nur-Sultan","joined",LocalDate.now().minusYears(1)),
                userRow("u03","Жеңіс","email","zhenis@example.com","city","Shymkent","joined",LocalDate.now().minusMonths(2)),
                userRow("u04","Мадияр","email","madiyar@example.com","city","Almaty","joined",LocalDate.now().minusDays(20))
        ).stream().map(m -> {
            Map<String,Object> mm = new LinkedHashMap<>();
            mm.putAll(m);
            return mm;
        }).collect(Collectors.toList());
    }
    private Map<String,Object> userRow(Object... kv) {
        Map<String,Object> m = new LinkedHashMap<>();
        for (int i=0;i<kv.length;i+=2) m.put(String.valueOf(kv[i]), kv[i+1]);
        return m;
    }
}

abstract class ReportDecorator implements IReport {
    protected IReport wrappee;
    public ReportDecorator(IReport r) { this.wrappee = r; }
    public List<Map<String,Object>> getRows() {
        return wrappee.getRows();
    }
    public String generate() {
        return wrappee.generate();
    }
}

class DateFilterDecorator extends ReportDecorator {
    private LocalDate from;
    private LocalDate to;
    public DateFilterDecorator(IReport r, LocalDate from, LocalDate to) {
        super(r);
        this.from = from;
        this.to = to;
    }
    public List<Map<String,Object>> getRows() {
        List<Map<String,Object>> src = wrappee.getRows();
        return src.stream()
                .filter(m -> {
                    Object d = m.get("date");
                    if (d instanceof LocalDate) {
                        LocalDate dt = (LocalDate)d;
                        boolean ge = from==null || !dt.isBefore(from);
                        boolean le = to==null || !dt.isAfter(to);
                        return ge && le;
                    }
                    return true;
                })
                .collect(Collectors.toList());
    }
    public String generate() {
        List<Map<String,Object>> saved = wrappee.getRows();
        List<Map<String,Object>> filtered = getRows();
        String res = render(filtered);
        return res;
    }
    private String render(List<Map<String,Object>> rows) {
        StringBuilder sb = new StringBuilder();
        if (rows.isEmpty()) { sb.append("Пустой отчет (фильтр по датам)"); return sb.toString(); }
        List<String> keys = new ArrayList<>(rows.get(0).keySet());
        sb.append(String.join(" | ", keys)).append("\n");
        for (Map<String,Object> r : rows) {
            List<String> vals = keys.stream().map(k -> formatVal(r.get(k))).collect(Collectors.toList());
            sb.append(String.join(" | ", vals)).append("\n");
        }
        return sb.toString();
    }
    private String formatVal(Object o) {
        if (o instanceof LocalDate) return ((LocalDate)o).toString();
        return String.valueOf(o);
    }
}

class AmountFilterDecorator extends ReportDecorator {
    private Double minAmount;
    private Double maxAmount;
    public AmountFilterDecorator(IReport r, Double min, Double max) {
        super(r); this.minAmount = min; this.maxAmount = max;
    }
    public List<Map<String,Object>> getRows() {
        List<Map<String,Object>> src = wrappee.getRows();
        return src.stream().filter(m -> {
            Object a = m.get("amount");
            if (a instanceof Number) {
                double v = ((Number)a).doubleValue();
                boolean ge = minAmount==null || v >= minAmount;
                boolean le = maxAmount==null || v <= maxAmount;
                return ge && le;
            }
            return true;
        }).collect(Collectors.toList());
    }
    public String generate() {
        List<Map<String,Object>> filtered = getRows();
        return render(filtered);
    }
    private String render(List<Map<String,Object>> rows) {
        StringBuilder sb = new StringBuilder();
        if (rows.isEmpty()) { sb.append("Пустой отчет (фильтр по сумме)"); return sb.toString(); }
        List<String> keys = new ArrayList<>(rows.get(0).keySet());
        sb.append(String.join(" | ", keys)).append("\n");
        for (Map<String,Object> r : rows) {
            List<String> vals = keys.stream().map(k -> String.valueOf(r.getOrDefault(k,""))).collect(Collectors.toList());
            sb.append(String.join(" | ", vals)).append("\n");
        }
        return sb.toString();
    }
}

class SortingDecorator extends ReportDecorator {
    private String key;
    private boolean ascending;
    public SortingDecorator(IReport r, String key, boolean asc) { super(r); this.key = key; this.ascending = asc; }
    public List<Map<String,Object>> getRows() {
        List<Map<String,Object>> src = new ArrayList<>(wrappee.getRows());
        Comparator<Map<String,Object>> cmp = (a,b) -> {
            Object va = a.get(key);
            Object vb = b.get(key);
            if (va == null && vb == null) return 0;
            if (va == null) return -1;
            if (vb == null) return 1;
            if (va instanceof Comparable && vb instanceof Comparable) {
                return ((Comparable)va).compareTo((Comparable)vb);
            }
            return String.valueOf(va).compareTo(String.valueOf(vb));
        };
        src.sort(ascending ? cmp : cmp.reversed());
        return src;
    }
    public String generate() {
        List<Map<String,Object>> sorted = getRows();
        return render(sorted);
    }
    private String render(List<Map<String,Object>> rows) {
        StringBuilder sb = new StringBuilder();
        if (rows.isEmpty()) { sb.append("Пустой отчет (сортировка)"); return sb.toString(); }
        List<String> keys = new ArrayList<>(rows.get(0).keySet());
        sb.append(String.join(" | ", keys)).append("\n");
        for (Map<String,Object> r : rows) {
            List<String> vals = keys.stream().map(k -> formatVal(r.get(k))).collect(Collectors.toList());
            sb.append(String.join(" | ", vals)).append("\n");
        }
        return sb.toString();
    }
    private String formatVal(Object o) {
        if (o instanceof LocalDate) return ((LocalDate)o).toString();
        return String.valueOf(o);
    }
}

class CsvExportDecorator extends ReportDecorator {
    private String outputPath;
    public CsvExportDecorator(IReport r, String outputPath) { super(r); this.outputPath = outputPath; }
    public String generate() {
        List<Map<String,Object>> rows = wrappee.getRows();
        if (rows.isEmpty()) return "Пустой CSV";
        List<String> keys = new ArrayList<>(rows.get(0).keySet());
        StringBuilder sb = new StringBuilder();
        sb.append(keys.stream().collect(Collectors.joining(","))).append("\n");
        for (Map<String,Object> r : rows) {
            List<String> vals = keys.stream().map(k -> escape(String.valueOf(r.getOrDefault(k,"")))).collect(Collectors.toList());
            sb.append(String.join(",", vals)).append("\n");
        }
        try {
            Files.write(Paths.get(outputPath), sb.toString().getBytes());
        } catch (IOException e) {
            return "Ошибка записи CSV: " + e.getMessage();
        }
        return "CSV экспортирован в " + outputPath;
    }
    private String escape(String s) {
        if (s.contains(",") || s.contains("\"") || s.contains("\n")) {
            s = s.replace("\"", "\"\"");
            return "\"" + s + "\"";
        }
        return s;
    }
}

class PdfExportDecorator extends ReportDecorator {
    private String filePath;
    public PdfExportDecorator(IReport r, String filePath) { super(r); this.filePath = filePath; }
    public String generate() {
        String content = wrappee.generate();
        byte[] bytes = simplePdfLike(content);
        try {
            Files.write(Paths.get(filePath), bytes);
        } catch (IOException e) {
            return "Ошибка записи PDF: " + e.getMessage();
        }
        return "PDF экспортирован в " + filePath;
    }
    private byte[] simplePdfLike(String content) {
        String header = "---- SIMPLE PDF EMULATION ----\n";
        String footer = "\n---- END ----";
        return (header + content + footer).getBytes();
    }
}

class UserAttributeFilterDecorator extends ReportDecorator {
    private String key;
    private Object value;
    public UserAttributeFilterDecorator(IReport r, String key, Object value) { super(r); this.key = key; this.value = value; }
    public List<Map<String,Object>> getRows() {
        return wrappee.getRows().stream()
                .filter(m -> Objects.equals(m.get(key), value))
                .collect(Collectors.toList());
    }
    public String generate() {
        List<Map<String,Object>> filtered = getRows();
        if (filtered.isEmpty()) return "Пустой отчет (фильтр по атрибуту пользователя)";
        List<String> keys = new ArrayList<>(filtered.get(0).keySet());
        StringBuilder sb = new StringBuilder();
        sb.append(String.join(" | ", keys)).append("\n");
        for (Map<String,Object> r : filtered) {
            List<String> vals = keys.stream().map(k -> String.valueOf(r.getOrDefault(k,""))).collect(Collectors.toList());
            sb.append(String.join(" | ", vals)).append("\n");
        }
        return sb.toString();
    }
}

class ReportBuilder {
    private IReport base;
    private List<Function<IReport,IReport>> decorators = new ArrayList<>();
    public ReportBuilder(IReport base) { this.base = base; }
    public ReportBuilder addDateFilter(LocalDate from, LocalDate to) {
        decorators.add(r -> new DateFilterDecorator(r, from, to));
        return this;
    }
    public ReportBuilder addAmountFilter(Double min, Double max) {
        decorators.add(r -> new AmountFilterDecorator(r, min, max));
        return this;
    }
    public ReportBuilder addUserAttributeFilter(String key, Object value) {
        decorators.add(r -> new UserAttributeFilterDecorator(r, key, value));
        return this;
    }
    public ReportBuilder addSorting(String key, boolean asc) {
        decorators.add(r -> new SortingDecorator(r, key, asc));
        return this;
    }
    public ReportBuilder addCsvExport(String path) {
        decorators.add(r -> new CsvExportDecorator(r, path));
        return this;
    }
    public ReportBuilder addPdfExport(String path) {
        decorators.add(r -> new PdfExportDecorator(r, path));
        return this;
    }
    public IReport build() {
        IReport r = base;
        for (Function<IReport,IReport> f : decorators) r = f.apply(r);
        return r;
    }
}

public class report {
    public static void main(String[] args) {
        IReport sales = new SalesReport();

        IReport r1 = new ReportBuilder(sales)
                .addDateFilter(LocalDate.now().minusDays(7), LocalDate.now())
                .addAmountFilter(10000.0, null)
                .addSorting("amount", false)
                .build();

        System.out.println("=== Отчет по продажам (Дильназ) — фильтр: последние 7 дней, сумма >= 10000, сортир. по убыванию суммы ===");
        System.out.println(r1.generate());

        IReport sales2 = new SalesReport();
        IReport r2 = new ReportBuilder(sales2)
                .addCsvExport("sales_export.csv")
                .build();

        System.out.println("\n=== Экспорт всего отчета продаж в CSV (Сумая) ===");
        System.out.println(r2.generate());

        IReport users = new UserReport();
        IReport r3 = new ReportBuilder(users)
                .addUserAttributeFilter("city", "Almaty")
                .addPdfExport("users_almaty.pdf")
                .build();

        System.out.println("\n=== Отчет пользователей (Жеңіс) — пользователи из Almaty, экспорт в PDF ===");
        System.out.println(r3.generate());

        IReport sales3 = new SalesReport();
        IReport r4 = new ReportBuilder(sales3)
                .addDateFilter(LocalDate.now().minusDays(30), LocalDate.now())
                .addSorting("date", true)
                .addCsvExport("sales_last30_days.csv")
                .addPdfExport("sales_last30_days.pdf")
                .build();

        System.out.println("\n=== Комплексный отчет (Мадияр) — последние 30 дней, сортировка по дате, экспорт CSV+PDF ===");
        System.out.println(r4.generate());

        System.out.println("\nФайлы экспортированы в текущую директорию программы (если разрешена запись).");
    }
}