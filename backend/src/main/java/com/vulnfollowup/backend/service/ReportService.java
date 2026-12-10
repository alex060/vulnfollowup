package com.vulnfollowup.backend.service;

import com.vulnfollowup.backend.dto.ReportJobResponse;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

@Service
public class ReportService {

    private static final Logger log = LoggerFactory.getLogger(ReportService.class);
    private static final String QUERY = """
            SELECT v.id, v.title,
                   string_agg(DISTINCT a.name, ' | ' ORDER BY a.name),
                   string_agg(DISTINCT p.name, ' | ' ORDER BY p.name),
                   v.status, c.severity, c.score, v.responsible, v.target_date
            FROM vulnerabilities v
            LEFT JOIN vulnerability_assets va ON va.vulnerability_id = v.id
            LEFT JOIN assets a ON a.id = va.asset_id
            LEFT JOIN providers p ON p.id = a.provider_id
            LEFT JOIN cvss_assessments c ON c.vulnerability_id = v.id
            WHERE v.status IN ('ABIERTA', 'PENDIENTE_REMEDIACION')
            GROUP BY v.id, c.severity, c.score
            ORDER BY v.id
            """;

    private final JdbcTemplate db;
    private final Path directory;
    private final String javaExecutable;
    private final long timeoutSeconds;
    private final ExecutorService executor = new ThreadPoolExecutor(
            1, 1, 0, TimeUnit.SECONDS, new ArrayBlockingQueue<>(8));

    public ReportService(JdbcTemplate db,
                         @Value("${app.reports.directory:target/reports}") String directory,
                         @Value("${app.reports.java-executable:}") String javaExecutable,
                         @Value("${app.reports.timeout-seconds:30}") long timeoutSeconds) {
        this.db = db;
        this.directory = Path.of(directory).toAbsolutePath();
        String binary = System.getProperty("os.name").startsWith("Windows") ? "java.exe" : "java";
        this.javaExecutable = javaExecutable.isBlank()
                ? Path.of(System.getProperty("java.home"), "bin", binary).toString()
                : javaExecutable;
        this.timeoutSeconds = timeoutSeconds;
    }

    public ReportJobResponse submit(String username) {
        long id = db.queryForObject("""
                INSERT INTO jobs (type, created_by)
                VALUES ('REPORT', (SELECT id FROM users WHERE username = ?))
                RETURNING id
                """, Long.class, username);
        ReportJobResponse queued = status(id, username);
        try {
            executor.execute(() -> generate(id));
            return queued;
        } catch (RejectedExecutionException ex) {
            finish(id, "FAILED", 0, "La cola de informes está llena. Inténtalo más tarde.");
            return status(id, username);
        }
    }

    public ReportJobResponse status(long id, String username) {
        return db.query("""
                SELECT j.id, j.status, j.created_at, j.finished_at, j.records_processed, j.message
                FROM jobs j JOIN users u ON u.id = j.created_by
                WHERE j.id = ? AND j.type = 'REPORT' AND u.username = ?
                """, (row, index) -> new ReportJobResponse(row.getLong("id"), row.getString("status"),
                row.getObject("created_at", OffsetDateTime.class),
                row.getObject("finished_at", OffsetDateTime.class),
                row.getInt("records_processed"), row.getString("message")), id, username)
                .stream().findFirst().orElseThrow(() ->
                        new ResponseStatusException(HttpStatus.NOT_FOUND, "Informe no encontrado"));
    }

    public Resource download(long id, String username) {
        if (!status(id, username).status().equals("COMPLETED")) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El CSV todavía no está disponible");
        }
        Path csv = csvPath(id);
        if (!Files.isRegularFile(csv)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "El archivo CSV ya no está disponible");
        }
        return new FileSystemResource(csv);
    }

    private void generate(long id) {
        Process process = null;
        Path work = null;
        try {
            db.update("UPDATE jobs SET status = 'RUNNING' WHERE id = ?", id);
            Files.createDirectories(directory);
            work = Files.createTempDirectory(directory, "job-" + id + "-");
            Path input = work.resolve("rows.txt");
            Path source = work.resolve("CsvWriter.java");
            Path output = work.resolve("pending.csv");

            // Base64 mantiene cada campo en una sola línea, incluso si contiene saltos o tabuladores.
            var rows = db.query(QUERY, (row, index) -> {
                String[] fields = new String[9];
                for (int i = 0; i < fields.length; i++) {
                    fields[i] = encode(row.getString(i + 1));
                }
                return String.join("\t", fields);
            });
            Files.write(input, rows, StandardCharsets.UTF_8);
            try (InputStream resource = getClass().getResourceAsStream("/reports/CsvWriter.java")) {
                if (resource == null) {
                    throw new IOException("Falta el programa CsvWriter");
                }
                Files.copy(resource, source);
            }

            log.info("Informe {}: iniciando proceso Java", id);
            process = new ProcessBuilder(javaExecutable, source.toString(), input.toString(), output.toString())
                    .redirectErrorStream(true)
                    .redirectOutput(work.resolve("process.log").toFile())
                    .start();
            if (!process.waitFor(timeoutSeconds, TimeUnit.SECONDS)) {
                finish(id, "FAILED", 0, "El proceso CSV superó el tiempo máximo.");
                return;
            }

            int exitCode = process.exitValue();
            log.info("Informe {}: el proceso terminó con código {}", id, exitCode);
            if (exitCode != 0 || !Files.isRegularFile(output) || Files.size(output) == 0) {
                log.warn("Salida del proceso CSV del informe {}: {}", id,
                        Files.readString(work.resolve("process.log"), StandardCharsets.UTF_8));
                throw new IOException("El proceso no produjo un CSV válido");
            }
            Files.move(output, csvPath(id), StandardCopyOption.REPLACE_EXISTING);
            finish(id, "COMPLETED", rows.size(), null);
            log.info("Informe {}: CSV disponible en {}", id, csvPath(id));
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            finish(id, "FAILED", 0, "El proceso CSV se interrumpió.");
        } catch (IOException | RuntimeException ex) {
            log.warn("No se pudo generar el informe {}", id, ex);
            finish(id, "FAILED", 0, "No se pudo generar el CSV. Consulta el registro del backend.");
        } finally {
            if (process != null && process.isAlive()) {
                process.destroyForcibly();
                try {
                    process.waitFor(5, TimeUnit.SECONDS);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                }
            }
            if (work != null) {
                cleanWorkDirectory(work);
            }
        }
    }

    private static String encode(String field) {
        String value = field == null ? "" : field;
        return Base64.getEncoder().encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }

    private void cleanWorkDirectory(Path work) {
        try {
            for (String file : new String[]{"rows.txt", "CsvWriter.java", "pending.csv", "process.log"}) {
                Files.deleteIfExists(work.resolve(file));
            }
            Files.deleteIfExists(work);
        } catch (IOException ex) {
            log.warn("No se pudo limpiar el directorio temporal {}", work, ex);
        }
    }

    private Path csvPath(long id) {
        return directory.resolve("pendientes-" + id + ".csv");
    }

    private void finish(long id, String status, int records, String message) {
        db.update("""
                UPDATE jobs SET status = ?, finished_at = now(), records_processed = ?, message = ?
                WHERE id = ?
                """, status, records, message, id);
    }

    @PreDestroy
    void shutdown() {
        executor.close();
    }
}
