package school;

import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartUtils;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.data.category.DefaultCategoryDataset;

import java.io.File;
import java.io.PrintStream;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

public class Main {

    private static final String CSV_PATH = "data/schools.csv";
    private static final String DB_PATH = "schools.db";

    // Задание 2: порог расхода и 4 округа
    private static final double EXPENDITURE_MIN = 10;
    private static final List<String> COUNTIES_4 =
            List.of("Fresno", "Contra Costa", "El Dorado", "Glenn");

    // Задание 1: 10 округов на свой выбор для диаграммы
    private static final List<String> COUNTIES_10 = List.of(
            "Los Angeles", "San Diego", "Santa Clara", "Kern", "Fresno",
            "Sonoma", "Tulare", "San Mateo", "Contra Costa", "Sacramento");

    public static void main(String[] args) throws Exception {
        System.setOut(new PrintStream(System.out, true, "UTF-8"));

        List<SchoolDistrict> districts = CsvLoader.load(CSV_PATH);
        System.out.println("Прочитано из CSV объектов: " + districts.size());

        Database db = new Database(DB_PATH);
        db.createTables();
        db.saveAll(districts);
        System.out.println("Данные сохранены в БД " + DB_PATH + "\n");

        Connection conn = db.connection();
        DefaultCategoryDataset dataset = queryAvgStudents(conn);
        queryAvgExpenditure(conn);
        queryBestMath(conn);

        drawChart(dataset);
        db.close();
    }

    private static String placeholders(int n) {
        return Collections.nCopies(n, "?").stream().collect(Collectors.joining(","));
    }

    /** Запрос 1: среднее число студентов по 10 округам (данные для диаграммы). */
    private static DefaultCategoryDataset queryAvgStudents(Connection conn) throws SQLException {
        String sql = """
                SELECT c.name, AVG(d.students) AS avg_students
                FROM districts d
                JOIN counties c ON c.id = d.county_id
                WHERE c.name IN (%s)
                GROUP BY c.name
                ORDER BY avg_students DESC""".formatted(placeholders(COUNTIES_10.size()));

        DefaultCategoryDataset dataset = new DefaultCategoryDataset();
        System.out.println("=== Среднее количество студентов по 10 округам ===");
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < COUNTIES_10.size(); i++) {
                ps.setString(i + 1, COUNTIES_10.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String county = rs.getString("name");
                    double avg = rs.getDouble("avg_students");
                    System.out.printf("%-15s %10.2f%n", county, avg);
                    dataset.addValue(avg, "Среднее число студентов", county);
                }
            }
        }
        System.out.println();
        return dataset;
    }

    /** Запрос 2: средний расход в 4 округах, где расход больше 10. */
    private static void queryAvgExpenditure(Connection conn) throws SQLException {
        String in = placeholders(COUNTIES_4.size());

        String perCounty = """
                SELECT c.name, AVG(d.expenditure) AS avg_exp, COUNT(*) AS cnt
                FROM districts d
                JOIN counties c ON c.id = d.county_id
                WHERE c.name IN (%s) AND d.expenditure > ?
                GROUP BY c.name""".formatted(in);

        String overall = """
                SELECT AVG(d.expenditure)
                FROM districts d
                JOIN counties c ON c.id = d.county_id
                WHERE c.name IN (%s) AND d.expenditure > ?""".formatted(in);

        System.out.println("=== Средний расход (expenditure > " + (int) EXPENDITURE_MIN + ") ===");
        try (PreparedStatement ps = conn.prepareStatement(perCounty)) {
            bind(ps);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    System.out.printf("%-15s %10.2f  (записей: %d)%n",
                            rs.getString("name"), rs.getDouble("avg_exp"), rs.getInt("cnt"));
                }
            }
        }
        try (PreparedStatement ps = conn.prepareStatement(overall)) {
            bind(ps);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                System.out.printf("Среднее по всем 4 округам: %.2f%n%n", rs.getDouble(1));
            }
        }
    }

    private static void bind(PreparedStatement ps) throws SQLException {
        int i = 1;
        for (String county : COUNTIES_4) {
            ps.setString(i++, county);
        }
        ps.setDouble(i, EXPENDITURE_MIN);
    }

    /** Запрос 3: лучший math среди округов с числом студентов 5000-7500 и 10000-11000. */
    private static void queryBestMath(Connection conn) throws SQLException {
        String sql = """
                SELECT d.name, c.name AS county, d.students, d.math_score
                FROM districts d
                JOIN counties c ON c.id = d.county_id
                WHERE d.students BETWEEN 5000 AND 7500
                   OR d.students BETWEEN 10000 AND 11000
                ORDER BY d.math_score DESC
                LIMIT 1""";

        System.out.println("=== Лучший результат по математике (students 5000-7500 или 10000-11000) ===");
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                System.out.printf("Учебное заведение: %s%nОкруг: %s%nСтудентов: %d%nMath: %.2f%n%n",
                        rs.getString("name"), rs.getString("county"),
                        rs.getInt("students"), rs.getDouble("math_score"));
            } else {
                System.out.println("Ничего не найдено\n");
            }
        }
    }

    private static void drawChart(DefaultCategoryDataset dataset) throws Exception {
        JFreeChart chart = ChartFactory.createBarChart(
                "Среднее количество студентов по округам",
                "Округ (county)",
                "Среднее число студентов",
                dataset,
                PlotOrientation.VERTICAL,
                false, true, false);

        new File("screenshots").mkdirs();
        File out = new File("screenshots/chart_avg_students.png");
        ChartUtils.saveChartAsPNG(out, chart, 1100, 650);
        System.out.println("Диаграмма сохранена: " + out.getPath());
    }
}
