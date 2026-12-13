package school;

/** Одна строка CSV: школьный округ (в файле колонка "school" = название, "district" = код). */
public record SchoolDistrict(
        int code,
        String name,
        String county,
        String grades,
        int students,
        double teachers,
        double calworks,
        double lunch,
        int computer,
        double expenditure,
        double income,
        double english,
        double read,
        double math) {
}