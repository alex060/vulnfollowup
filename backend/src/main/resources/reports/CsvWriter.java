import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;

// Este programa se ejecuta en otra JVM. Lee las filas preparadas por el backend y escribe el CSV.
class CsvWriter {

    public static void main(String[] args) throws IOException {
        try (BufferedReader input = Files.newBufferedReader(Path.of(args[0]), StandardCharsets.UTF_8);
             BufferedWriter csv = Files.newBufferedWriter(Path.of(args[1]), StandardCharsets.UTF_8)) {
            csv.write("identificador,titulo,activos,proveedor,estado,severidad,puntuacion,responsable,fecha_objetivo\r\n");
            String line;
            while ((line = input.readLine()) != null) {
                String[] fields = line.split("\t", -1);
                if (fields.length != 9) {
                    throw new IOException("Se esperaban nueve campos por fila");
                }
                for (int i = 0; i < fields.length; i++) {
                    if (i > 0) {
                        csv.write(',');
                    }
                    String value = new String(Base64.getDecoder().decode(fields[i]), StandardCharsets.UTF_8);
                    csv.write(csvCell(value));
                }
                csv.write("\r\n");
            }
        }
    }

    private static String csvCell(String value) {
        String trimmed = value.stripLeading();
        if (value.startsWith("\t") || value.startsWith("\r") || value.startsWith("\n")
                || (!trimmed.isEmpty() && "=+-@".indexOf(trimmed.charAt(0)) >= 0)) {
            value = "'" + value;
        }
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}
