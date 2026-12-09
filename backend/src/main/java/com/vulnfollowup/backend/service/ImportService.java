package com.vulnfollowup.backend.service;

import com.vulnfollowup.backend.dto.ImportResultResponse;
import com.vulnfollowup.backend.dto.VulnerabilityCreateRequest;
import com.vulnfollowup.backend.model.Asset;
import com.vulnfollowup.backend.model.CvssAssessment;
import com.vulnfollowup.backend.model.User;
import com.vulnfollowup.backend.model.Vulnerability;
import com.vulnfollowup.backend.repository.AssetRepository;
import com.vulnfollowup.backend.repository.CvssAssessmentRepository;
import com.vulnfollowup.backend.repository.UserRepository;
import com.vulnfollowup.backend.repository.VulnerabilityRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class ImportService {

    private final VulnerabilityRepository vulnerabilityRepository;
    private final AssetRepository assetRepository;
    private final CvssAssessmentRepository cvssAssessmentRepository;
    private final UserRepository userRepository;
    private final CvssValidatorService cvssValidatorService;

    public ImportService(
            VulnerabilityRepository vulnerabilityRepository,
            AssetRepository assetRepository,
            CvssAssessmentRepository cvssAssessmentRepository,
            UserRepository userRepository,
            CvssValidatorService cvssValidatorService) {
        this.vulnerabilityRepository = vulnerabilityRepository;
        this.assetRepository = assetRepository;
        this.cvssAssessmentRepository = cvssAssessmentRepository;
        this.userRepository = userRepository;
        this.cvssValidatorService = cvssValidatorService;
    }

    @Transactional(rollbackFor = Exception.class)
    public ImportResultResponse importVulnerabilities(List<VulnerabilityCreateRequest> items, String username) {
        if (items == null || items.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El lote de importacion esta vacio");
        }

        User assessor = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no encontrado"));

        Set<String> seenIds = new HashSet<>();

        for (int i = 0; i < items.size(); i++) {
            int row = i + 1;
            VulnerabilityCreateRequest req = items.get(i);
            String id = req.id().trim().toUpperCase();

            if (!seenIds.add(id)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Registro " + row + ": identificador duplicado en el lote (" + id + ")");
            }
            if (vulnerabilityRepository.existsById(id)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Registro " + row + ": la vulnerabilidad ya existe (" + id + ")");
            }

            try {
                cvssValidatorService.validateAndNormalize(req.cvssVersion(), req.cvssVector(), req.score(), req.severidad());
            } catch (ResponseStatusException ex) {
                throw new ResponseStatusException(ex.getStatusCode(),
                        "Registro " + row + ": " + ex.getReason());
            }

            List<Asset> assets = assetRepository.findAllById(req.assetIds());
            if (assets.size() != new HashSet<>(req.assetIds()).size()) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Registro " + row + ": uno o mas activos no existen");
            }

            Vulnerability vuln = new Vulnerability();
            vuln.setId(id);
            vuln.setTitle(req.titulo().trim());
            vuln.setDescription(req.descripcion() != null ? req.descripcion().trim() : null);
            vuln.setStatus("ABIERTA");
            vuln.setAssets(new HashSet<>(assets));
            vulnerabilityRepository.save(vuln);

            CvssAssessment cvss = new CvssAssessment();
            cvss.setVulnerability(vuln);
            cvss.setCvssVersion("3.1");
            cvss.setVector(req.cvssVector().trim());
            cvss.setScore(req.score());
            cvss.setSeverity(req.severidad().trim().toUpperCase());
            cvss.setAssessedBy(assessor);
            cvssAssessmentRepository.save(cvss);
        }

        return new ImportResultResponse(items.size(), "Importacion completada: " + items.size() + " registros");
    }
}
