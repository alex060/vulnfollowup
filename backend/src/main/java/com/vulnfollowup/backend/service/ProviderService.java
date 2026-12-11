package com.vulnfollowup.backend.service;

import com.vulnfollowup.backend.dto.ProviderCreateRequest;
import com.vulnfollowup.backend.dto.ProviderReportResponse;
import com.vulnfollowup.backend.dto.ProviderReportResponse.ActivoItem;
import com.vulnfollowup.backend.dto.ProviderReportResponse.PendienteItem;
import com.vulnfollowup.backend.dto.ProviderResponse;
import com.vulnfollowup.backend.dto.ProviderUpdateRequest;
import com.vulnfollowup.backend.model.Asset;
import com.vulnfollowup.backend.model.AuditEvent;
import com.vulnfollowup.backend.model.CvssAssessment;
import com.vulnfollowup.backend.model.Provider;
import com.vulnfollowup.backend.model.User;
import com.vulnfollowup.backend.model.Vulnerability;
import com.vulnfollowup.backend.repository.AssetRepository;
import com.vulnfollowup.backend.repository.AuditEventRepository;
import com.vulnfollowup.backend.repository.CvssAssessmentRepository;
import com.vulnfollowup.backend.repository.ProviderRepository;
import com.vulnfollowup.backend.repository.UserRepository;
import com.vulnfollowup.backend.repository.VulnerabilityRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * T12. Regla de riesgo (documentada en docs/sge/provider_business_rules.md):
 * <ul>
 *   <li><b>En riesgo</b> = criticidad ALTA <b>y</b> al menos una vulnerabilidad CRITICA ABIERTA o
 *       PENDIENTE_REMEDIACION en algun activo ACTIVO del proveedor (las dos condiciones a la vez).</li>
 *   <li><b>Revision pendiente</b> = no hay revision registrada o la ultima fue hace mas de
 *       {@code app.providers.review-months} meses (12 por defecto). Se muestra ademas de "En riesgo", no la sustituye.</li>
 *   <li>Una vulnerabilidad RESUELTA o CERRADA ya no cuenta como pendiente.</li>
 * </ul>
 * Todo se calcula en cada consulta desde los datos actuales; no se guarda ningun indicador.
 */
@Service
public class ProviderService {

    static final Set<String> VALID_CRITICALITY = Set.of("BAJA", "MEDIA", "ALTA");
    static final Set<String> PENDING_STATUSES = Set.of("ABIERTA", "PENDIENTE_REMEDIACION");

    private final ProviderRepository providerRepository;
    private final AssetRepository assetRepository;
    private final VulnerabilityRepository vulnerabilityRepository;
    private final CvssAssessmentRepository cvssRepository;
    private final AuditEventRepository auditRepository;
    private final UserRepository userRepository;
    private final int reviewMonths;

    public ProviderService(ProviderRepository providerRepository,
                           AssetRepository assetRepository,
                           VulnerabilityRepository vulnerabilityRepository,
                           CvssAssessmentRepository cvssRepository,
                           AuditEventRepository auditRepository,
                           UserRepository userRepository,
                           @Value("${app.providers.review-months:12}") int reviewMonths) {
        this.providerRepository = providerRepository;
        this.assetRepository = assetRepository;
        this.vulnerabilityRepository = vulnerabilityRepository;
        this.cvssRepository = cvssRepository;
        this.auditRepository = auditRepository;
        this.userRepository = userRepository;
        this.reviewMonths = reviewMonths;
    }

    @Transactional(readOnly = true)
    public List<ProviderResponse> findAll() {
        return providerRepository.findAllByOrderByIdAsc().stream()
                .map(p -> ProviderResponse.of(p, isReviewOverdue(p)))
                .toList();
    }

    @Transactional(readOnly = true)
    public ProviderResponse findById(Long id) {
        Provider p = findOrThrow(id);
        return ProviderResponse.of(p, isReviewOverdue(p));
    }

    @Transactional
    public ProviderResponse create(ProviderCreateRequest req, String username) {
        String name = req.nombre().trim();
        if (providerRepository.existsByNameIgnoreCase(name)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe un proveedor con ese nombre");
        }
        Provider p = new Provider();
        p.setName(name);
        p.setService(req.servicio().trim());
        p.setCriticality(normalizeCriticality(req.criticidad()));
        p.setContractReference(blankToNull(req.contratoReferencia()));
        p.setContact(blankToNull(req.contacto()));
        checkReviewDate(req.ultimaRevision());
        p.setLastReview(req.ultimaRevision());
        p = providerRepository.save(p);
        audit(p, "CREATE", null, snapshot(p), username);
        return ProviderResponse.of(p, isReviewOverdue(p));
    }

    @Transactional
    public ProviderResponse update(Long id, ProviderUpdateRequest req, String username) {
        Provider p = findOrThrow(id);
        String before = snapshot(p);

        if (req.nombre() != null && !req.nombre().isBlank()) {
            String name = req.nombre().trim();
            if (providerRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe un proveedor con ese nombre");
            }
            p.setName(name);
        }
        if (req.servicio() != null && !req.servicio().isBlank()) p.setService(req.servicio().trim());
        if (req.criticidad() != null && !req.criticidad().isBlank()) {
            p.setCriticality(normalizeCriticality(req.criticidad()));
        }
        if (req.contratoReferencia() != null) p.setContractReference(blankToNull(req.contratoReferencia()));
        if (req.contacto() != null) p.setContact(blankToNull(req.contacto()));
        if (req.ultimaRevision() != null) {
            checkReviewDate(req.ultimaRevision());
            p.setLastReview(req.ultimaRevision());
        }
        if (req.activo() != null) p.setActive(req.activo());

        p = providerRepository.save(p);
        audit(p, "UPDATE", before, snapshot(p), username);
        return ProviderResponse.of(p, isReviewOverdue(p));
    }

    /** Informe: activos del proveedor y pendientes sin duplicar las vulnerabilidades compartidas. */
    @Transactional(readOnly = true)
    public ProviderReportResponse report(Long id) {
        Provider p = findOrThrow(id);
        List<Asset> assets = assetRepository.findByProviderIdAndStatusOrderByIdAsc(id, "ACTIVO");
        List<Vulnerability> pending = vulnerabilityRepository.findPendingByProvider(id, PENDING_STATUSES);

        Map<String, CvssAssessment> cvss = pending.isEmpty() ? Map.of()
                : cvssRepository.findByVulnerabilityIdIn(pending.stream().map(Vulnerability::getId).toList())
                .stream().collect(Collectors.toMap(c -> c.getVulnerability().getId(), Function.identity()));

        List<PendienteItem> items = pending.stream().map(v -> {
            CvssAssessment c = cvss.get(v.getId());
            List<String> affected = v.getAssets().stream()
                    .filter(a -> a.getProvider() != null && id.equals(a.getProvider().getId()))
                    .map(Asset::getName).sorted().toList();
            return new PendienteItem(v.getId(), v.getTitle(), v.getStatus(),
                    c != null ? c.getSeverity() : null, c != null ? c.getScore() : null,
                    v.getTargetDate(), affected);
        }).sorted(Comparator.comparing(PendienteItem::id)).toList();

        int criticas = (int) items.stream().filter(i -> "CRITICA".equals(i.severidad())).count();
        boolean overdue = isReviewOverdue(p);
        boolean atRisk = "ALTA".equals(p.getCriticality()) && criticas > 0;
        String level = atRisk ? "ALTO" : (!items.isEmpty() || overdue ? "MEDIO" : "BAJO");

        return new ProviderReportResponse(p.getId(), p.getName(), p.getCriticality(), p.getLastReview(),
                overdue, atRisk, level, assets.size(), items.size(), criticas,
                assets.stream().map(a -> new ActivoItem(a.getId(), a.getName(), a.getEnvironment())).toList(),
                items);
    }

    boolean isReviewOverdue(Provider p) {
        return p.getLastReview() == null
                || p.getLastReview().plusMonths(reviewMonths).isBefore(LocalDate.now());
    }

    private void checkReviewDate(LocalDate date) {
        if (date != null && date.isAfter(LocalDate.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La fecha de revision no puede ser futura");
        }
    }

    private String normalizeCriticality(String value) {
        String c = value.trim().toUpperCase();
        if (!VALID_CRITICALITY.contains(c)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Criticidad no valida (usa BAJA, MEDIA o ALTA)");
        }
        return c;
    }

    private Provider findOrThrow(Long id) {
        return providerRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Proveedor no encontrado"));
    }

    private void audit(Provider p, String action, String oldValue, String newValue, String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no valido"));
        AuditEvent e = new AuditEvent();
        e.setEntityType("PROVIDER");
        e.setEntityId(String.valueOf(p.getId()));
        e.setAction(action);
        e.setOldValue(oldValue);
        e.setNewValue(newValue);
        e.setPerformedBy(user);
        auditRepository.save(e);
    }

    private String snapshot(Provider p) {
        return "nombre=" + p.getName() + ", servicio=" + p.getService() + ", criticidad=" + p.getCriticality()
                + ", contrato=" + p.getContractReference() + ", contacto=" + p.getContact()
                + ", ultimaRevision=" + p.getLastReview() + ", activo=" + p.isActive();
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
