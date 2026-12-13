package school;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class CsvLoader {

    /** Читает CSV и превращает каждую строку в объект SchoolDistrict. */
    public static List<SchoolDistrict> load(String path) throws IOException {
        List<String> lines = Files.readAllLines(Path.of(path), StandardCharsets.UTF_8);
        List<SchoolDistrict> result = new ArrayList<>();

        // первая строка - заголовок
        for (int i = 1; i < lines.size(); i++) {
            String line = lines.get(i).trim();
            if (line.isEmpty()) {
                continue;
            }
            String[] f = split(line);
            // f[0] - порядковый номер строки, он нам не нужен
            result.add(new SchoolDistrict(
                    Integer.parseInt(f[1]),
                    f[2],
                    f[3],
                    f[4],
                    Integer.parseInt(f[5]),
                    Double.parseDouble(f[6]),
                    Double.parseDouble(f[7]),
                    Double.parseDouble(f[8]),
                    Integer.parseInt(f[9]),
                    Double.parseDouble(f[10]),
                    Double.parseDouble(f[11]),
                    Double.parseDouble(f[12]),
                    Double.parseDouble(f[13]),
                    Double.parseDouble(f[14])));
        }
        return result;
    }

    /** Делит строку по запятым, не трогая запятые внутри кавычек, и убирает кавычки. */
    private static String[] split(String line) {
        List<String> parts = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean inQuotes = false;
        for (char c : line.toCharArray()) {
            if (c == '"') {
                inQuotes = !inQuotes;
            } else if (c == ',' && !inQuotes) {
                parts.add(cur.toString().trim());
                cur.setLength(0);
            } else {
                cur.append(c);
            }
        }
        parts.add(cur.toString().trim());
        return parts.toArray(new String[0]);
    }
}
