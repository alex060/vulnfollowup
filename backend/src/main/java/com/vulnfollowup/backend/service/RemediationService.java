package com.vulnfollowup.backend.service;

import com.vulnfollowup.backend.dto.*;
import com.vulnfollowup.backend.model.*;
import com.vulnfollowup.backend.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * T09: seguimiento de la remediacion. Cambio de estado con reglas, comentarios con evidencia y auditoria.
 *
 * Transiciones permitidas (documentadas en docs/equipo/FICHA_T09_Pablo.md):
 *   ABIERTA -> PENDIENTE_REMEDIACION   exige responsable y fecha objetivo
 *   PENDIENTE_REMEDIACION -> RESUELTA  exige evidencia
 *   RESUELTA -> CERRADA
 *   RESUELTA -> PENDIENTE_REMEDIACION  (la correccion no era buena; se reabre el trabajo)
 * CERRADA es final. Cualquier otro salto se rechaza con 400.
 */
@Service
public class RemediationService {

    static final String ABIERTA = "ABIERTA";
    static final String PENDIENTE = "PENDIENTE_REMEDIACION";
    static final String RESUELTA = "RESUELTA";
    static final String CERRADA = "CERRADA";

    static final Map<String, Set<String>> TRANSITIONS = Map.of(
            ABIERTA, Set.of(PENDIENTE),
            PENDIENTE, Set.of(RESUELTA),
            RESUELTA, Set.of(CERRADA, PENDIENTE),
            CERRADA, Set.of());

    private final VulnerabilityRepository vulnerabilityRepository;
    private final CvssAssessmentRepository cvssRepository;
    private final CommentRepository commentRepository;
    private final AuditEventRepository auditRepository;
    private final UserRepository userRepository;

    public RemediationService(VulnerabilityRepository vulnerabilityRepository,
                              CvssAssessmentRepository cvssRepository,
                              CommentRepository commentRepository,
                              AuditEventRepository auditRepository,
                              UserRepository userRepository) {
        this.vulnerabilityRepository = vulnerabilityRepository;
        this.cvssRepository = cvssRepository;
        this.commentRepository = commentRepository;
        this.auditRepository = auditRepository;
        this.userRepository = userRepository;
    }

    /**
     * Estado + comentario con evidencia + auditoria se guardan en UNA transaccion:
     * si algo falla no queda una evidencia que parezca confirmar un cambio inexistente.
     */
    @Transactional
    public VulnerabilityResponse changeStatus(String id, StatusChangeRequest req, String username) {
        Vulnerability v = findOrThrow(id);
        User user = findUser(username);

        if (!req.versionActual().equals(v.getVersion())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Otra persona ha modificado este registro (version actual " + v.getVersion()
                            + "). Actualiza y revisa tu cambio");
        }

        String from = v.getStatus();
        String to = req.nuevoEstado().trim().toUpperCase();
        if (!TRANSITIONS.containsKey(to)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Estado no valido: " + req.nuevoEstado());
        }
        if (!TRANSITIONS.get(from).contains(to)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Transicion no permitida: " + from + " -> " + to
                            + (TRANSITIONS.get(from).isEmpty()
                            ? " (" + from + " es un estado final)"
                            : ". Desde " + from + " solo se puede pasar a " + TRANSITIONS.get(from)));
        }

        String evidence = blankToNull(req.evidencia());
        String responsible = blankToNull(req.responsable());
        LocalDate target = req.fechaObjetivo();

        if (PENDIENTE.equals(to)) {
            // Al entrar en PENDIENTE se pide quien lo arregla y para cuando; si ya los habia (reapertura) se reutilizan
            if (responsible == null) responsible = v.getResponsible();
            if (target == null) target = v.getTargetDate();
            if (responsible == null || target == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Para pasar a PENDIENTE_REMEDIACION hacen falta responsable y fecha objetivo");
            }
        }
        if (RESUELTA.equals(to) && evidence == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Para marcar la vulnerabilidad como RESUELTA hace falta una evidencia");
        }

        String before = snapshot(v);
        v.setStatus(to);
        if (PENDIENTE.equals(to)) {
            v.setResponsible(responsible);
            v.setTargetDate(target);
        }
        v = vulnerabilityRepository.saveAndFlush(v); // flush: la version nueva se ve en la respuesta

        Comment comment = new Comment();
        comment.setVulnerability(v);
        comment.setAuthor(user);
        comment.setText("Cambio de estado: " + from + " -> " + to);
        comment.setEvidence(evidence);
        commentRepository.save(comment);

        AuditEvent event = new AuditEvent();
        event.setEntityType("VULNERABILITY");
        event.setEntityId(v.getId());
        event.setAction("STATUS_CHANGE");
        event.setOldValue(before);
        event.setNewValue(snapshot(v));
        event.setPerformedBy(user);
        auditRepository.save(event);

        return VulnerabilityResponse.of(v, cvssRepository.findByVulnerabilityId(id).orElse(null));
    }

    @Transactional
    public CommentResponse addComment(String id, CommentCreateRequest req, String username) {
        Vulnerability v = findOrThrow(id);
        Comment c = new Comment();
        c.setVulnerability(v);
        c.setAuthor(findUser(username));
        c.setText(req.texto().trim());
        c.setEvidence(blankToNull(req.evidencia()));
        return CommentResponse.of(commentRepository.save(c));
    }

    @Transactional(readOnly = true)
    public List<CommentResponse> comments(String id) {
        findOrThrow(id);
        return commentRepository.findByVulnerabilityIdOrderByCreatedAtAscIdAsc(id).stream()
                .map(CommentResponse::of).toList();
    }

    @Transactional(readOnly = true)
    public List<AuditEventResponse> history(String id) {
        findOrThrow(id);
        return auditRepository.findByEntityTypeAndEntityIdOrderByPerformedAtAscIdAsc("VULNERABILITY", id).stream()
                .map(AuditEventResponse::of).toList();
    }

    private Vulnerability findOrThrow(String id) {
        return vulnerabilityRepository.findWithAssetsById(id.trim().toUpperCase())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Vulnerabilidad no encontrada"));
    }

    private User findUser(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no valido"));
    }

    private static String snapshot(Vulnerability v) {
        return "estado=" + v.getStatus() + "; responsable=" + v.getResponsible()
                + "; fechaObjetivo=" + v.getTargetDate();
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
