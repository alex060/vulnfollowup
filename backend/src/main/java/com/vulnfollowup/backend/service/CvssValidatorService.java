package com.vulnfollowup.backend.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import us.springett.cvss.Cvss;
import us.springett.cvss.CvssV3_1;
import us.springett.cvss.Score;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Set;
import java.util.regex.Pattern;

@Service
public class CvssValidatorService {

    private static final String SUPPORTED_VERSION = "3.1";
    // Obliga a las 8 metricas Base en orden estricto, sin ausencias ni duplicados
    private static final Pattern CVSS_31_BASE_PATTERN = Pattern.compile(
            "^CVSS:3\\.1/AV:[NALP]/AC:[LH]/PR:[NLH]/UI:[NR]/S:[UC]/C:[NLH]/I:[NLH]/A:[NLH]$"
    );
    private static final Set<String> VALID_SEVERITIES =
            Set.of("INFORMATIVA", "BAJA", "MEDIA", "ALTA", "CRITICA");

    public record ValidatedCvss(
            String version,
            String vector,
            BigDecimal score,
            String severity
    ) {
    }

    public ValidatedCvss validateAndNormalize(
            String rawVersion,
            String rawVector,
            BigDecimal clientScore,
            String rawSeverity) {

        if (rawVersion == null || !SUPPORTED_VERSION.equals(rawVersion.trim())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Solo se admite CVSS 3.1 Base (decision de T01)");
        }

        if (rawVector == null || rawVector.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El vector CVSS es obligatorio");
        }
        String vector = rawVector.trim();
        if (!CVSS_31_BASE_PATTERN.matcher(vector).matches()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Vector CVSS 3.1 mal formado, con metricas ausentes o repetidas");
        }

        BigDecimal calculatedScore = calculateScore(vector);

        if (clientScore == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El score CVSS es obligatorio");
        }
        if (clientScore.compareTo(BigDecimal.ZERO) < 0 || clientScore.compareTo(new BigDecimal("10.0")) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El score debe estar entre 0.0 y 10.0");
        }
        if (clientScore.scale() > 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El score solo admite un decimal");
        }
        if (calculatedScore.compareTo(clientScore) != 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El score (" + clientScore + ") no corresponde al vector CVSS 3.1 (esperado " + calculatedScore + ")");
        }

        String computedSeverity = severityFor(calculatedScore);
        if (rawSeverity != null && !rawSeverity.isBlank()) {
            String sev = rawSeverity.trim().toUpperCase();
            if (!VALID_SEVERITIES.contains(sev)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Severidad no valida");
            }
            if (!sev.equals(computedSeverity)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "La severidad '" + sev + "' no corresponde al score " + calculatedScore
                                + " (debe ser " + computedSeverity + ")");
            }
        }

        return new ValidatedCvss(SUPPORTED_VERSION, vector, calculatedScore, computedSeverity);
    }

    public BigDecimal calculateScore(String vector) {
        try {
            Cvss parsed = Cvss.fromVector(vector);
            if (!(parsed instanceof CvssV3_1 cvss31)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "El vector no corresponde a una definicion valida de CVSS 3.1 Base");
            }
            Score result = cvss31.calculateScore();
            return BigDecimal.valueOf(result.getBaseScore()).setScale(1, RoundingMode.HALF_UP);
        } catch (ResponseStatusException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No se pudo interpretar el vector CVSS 3.1");
        }
    }

    public String severityFor(BigDecimal score) {
        if (score.compareTo(BigDecimal.ZERO) == 0) return "INFORMATIVA";
        if (score.compareTo(new BigDecimal("4.0")) < 0) return "BAJA";
        if (score.compareTo(new BigDecimal("7.0")) < 0) return "MEDIA";
        if (score.compareTo(new BigDecimal("9.0")) < 0) return "ALTA";
        return "CRITICA";
    }
}
