package school;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Создание SQLite-базы (3НФ) и сохранение объектов. */
public class Database {

    private final Connection conn;

    public Database(String file) throws SQLException {
        conn = DriverManager.getConnection("jdbc:sqlite:" + file);
        try (Statement st = conn.createStatement()) {
            st.execute("PRAGMA foreign_keys = ON");
        }
    }

    public Connection connection() {
        return conn;
    }

    public void createTables() throws SQLException {
        try (Statement st = conn.createStatement()) {
            st.executeUpdate("DROP TABLE IF EXISTS districts");
            st.executeUpdate("DROP TABLE IF EXISTS grade_ranges");
            st.executeUpdate("DROP TABLE IF EXISTS counties");

            st.executeUpdate("""
                    CREATE TABLE counties (
                        id   INTEGER PRIMARY KEY AUTOINCREMENT,
                        name TEXT NOT NULL UNIQUE
                    )""");

            st.executeUpdate("""
                    CREATE TABLE grade_ranges (
                        id    INTEGER PRIMARY KEY AUTOINCREMENT,
                        label TEXT NOT NULL UNIQUE
                    )""");

            st.executeUpdate("""
                    CREATE TABLE districts (
                        code           INTEGER PRIMARY KEY,
                        name           TEXT    NOT NULL,
                        county_id      INTEGER NOT NULL REFERENCES counties(id),
                        grade_range_id INTEGER NOT NULL REFERENCES grade_ranges(id),
                        students       INTEGER NOT NULL,
                        teachers       REAL,
                        calworks       REAL,
                        lunch          REAL,
                        computer       INTEGER,
                        expenditure    REAL,
                        income         REAL,
                        english        REAL,
                        read_score     REAL,
                        math_score     REAL
                    )""");
        }
    }

    public void saveAll(List<SchoolDistrict> list) throws SQLException {
        conn.setAutoCommit(false);
        Map<String, Integer> countyIds = new HashMap<>();
        Map<String, Integer> gradeIds = new HashMap<>();

        String sql = """
                INSERT INTO districts(code, name, county_id, grade_range_id, students, teachers,
                    calworks, lunch, computer, expenditure, income, english, read_score, math_score)
                VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?)""";

        try (PreparedStatement ins = conn.prepareStatement(sql)) {
            for (SchoolDistrict d : list) {
                int countyId = idFor(countyIds, "counties", "name", d.county());
                int gradeId = idFor(gradeIds, "grade_ranges", "label", d.grades());

                ins.setInt(1, d.code());
                ins.setString(2, d.name());
                ins.setInt(3, countyId);
                ins.setInt(4, gradeId);
                ins.setInt(5, d.students());
                ins.setDouble(6, d.teachers());
                ins.setDouble(7, d.calworks());
                ins.setDouble(8, d.lunch());
                ins.setInt(9, d.computer());
                ins.setDouble(10, d.expenditure());
                ins.setDouble(11, d.income());
                ins.setDouble(12, d.english());
                ins.setDouble(13, d.read());
                ins.setDouble(14, d.math());
                ins.addBatch();
            }
            ins.executeBatch();
            conn.commit();
        } catch (SQLException e) {
            conn.rollback();
            throw e;
        } finally {
            conn.setAutoCommit(true);
        }
    }

    /** Возвращает id значения в справочнике, при необходимости добавляя его. */
    private int idFor(Map<String, Integer> cache, String table, String column, String value)
            throws SQLException {
        Integer id = cache.get(value);
        if (id != null) {
            return id;
        }
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO " + table + "(" + column + ") VALUES (?)",
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, value);
            ps.executeUpdate();
            try (var keys = ps.getGeneratedKeys()) {
                keys.next();
                id = keys.getInt(1);
            }
        }
        cache.put(value, id);
        return id;
    }

    public void close() throws SQLException {
        conn.close();
    }
}
