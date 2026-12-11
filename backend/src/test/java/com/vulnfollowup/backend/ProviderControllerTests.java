package com.vulnfollowup.backend;

import com.vulnfollowup.backend.model.Asset;
import com.vulnfollowup.backend.model.CvssAssessment;
import com.vulnfollowup.backend.model.Provider;
import com.vulnfollowup.backend.model.Role;
import com.vulnfollowup.backend.model.User;
import com.vulnfollowup.backend.model.Vulnerability;
import com.vulnfollowup.backend.repository.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** T12: permisos por rol (solo ADMIN escribe), validaciones y regla de riesgo del informe. */
@SpringBootTest
@AutoConfigureMockMvc
class ProviderControllerTests {

    private static final String VECTOR = "CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:H/I:H/A:H";

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private AuditEventRepository auditRepository;
    @Autowired private CommentRepository commentRepository;
    @Autowired private CvssAssessmentRepository cvssRepository;
    @Autowired private VulnerabilityRepository vulnerabilityRepository;
    @Autowired private AssetRepository assetRepository;
    @Autowired private ProviderRepository providerRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;

    private User analyst;

    @BeforeEach
    void setUp() {
        clean();
        Role adminRole = roleRepository.save(new Role((short) 1, "ADMIN"));
        Role analystRole = roleRepository.save(new Role((short) 2, "ANALYST"));
        Role viewerRole = roleRepository.save(new Role((short) 3, "VIEWER"));
        userRepository.save(new User("admin", "$2a$10$X4IMwHV5z/iA5h5v/7XKC.L98Ucr0odPKw7lHqiTgJmQfCRUv9zpy", adminRole, true));
        analyst = userRepository.save(new User("analyst", "$2a$10$IZB.QHpjcVd9z0bmSB/a0Oqnnv.7PJV.g3WxDHKJ9/XkBIFguQ7m2", analystRole, true));
        userRepository.save(new User("viewer", "$2a$10$LunJ8Kn11fUgpG2UWSLlEefof8aO6U05YMKfL/d.JV5ykpQIOzVhy", viewerRole, true));
    }

    /** Deja la base vacia para no romper los deleteAll() de las demas clases de prueba (claves foraneas). */
    @AfterEach
    void clean() {
        auditRepository.deleteAll();
        commentRepository.deleteAll();
        cvssRepository.deleteAll();
        vulnerabilityRepository.deleteAll();
        assetRepository.deleteAll();
        providerRepository.deleteAll();
        userRepository.deleteAll();
        roleRepository.deleteAll();
    }

    private String login(String user, String pass) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + user + "\",\"password\":\"" + pass + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("token").asString();
    }

    private static String providerBody(String name, String criticality) {
        return """
                {"nombre":"%s","servicio":"Hosting","criticidad":"%s","contratoReferencia":"CONT-1",
                 "contacto":"a@b.ejemplo.es","ultimaRevision":"%s"}
                """.formatted(name, criticality, LocalDate.now().minusMonths(2));
    }

    private Provider newProvider(String name, String criticality, LocalDate lastReview) {
        Provider p = new Provider();
        p.setName(name);
        p.setService("Servicio");
        p.setCriticality(criticality);
        p.setLastReview(lastReview);
        return providerRepository.save(p);
    }

    private Asset newAsset(String name, Provider provider) {
        Asset a = new Asset();
        a.setName(name);
        a.setType("SERVICIO_WEB");
        a.setResponsible("Equipo");
        a.setEnvironment("PRODUCCION");
        a.setProvider(provider);
        return assetRepository.save(a);
    }

    private Vulnerability newVulnerability(String id, String status, String severity, BigDecimal score, Asset... assets) {
        Vulnerability v = new Vulnerability();
        v.setId(id);
        v.setTitle("Vulnerabilidad " + id);
        v.setStatus(status);
        if (!"ABIERTA".equals(status)) {
            v.setResponsible("Equipo");
            v.setTargetDate(LocalDate.now().plusDays(10));
        }
        for (Asset a : assets) v.getAssets().add(a);
        v = vulnerabilityRepository.save(v);
        CvssAssessment c = new CvssAssessment();
        c.setVulnerability(v);
        c.setCvssVersion("3.1");
        c.setVector(VECTOR);
        c.setScore(score);
        c.setSeverity(severity);
        c.setAssessedBy(analyst);
        cvssRepository.save(c);
        return v;
    }

    @Test
    void adminCreaYEditaProveedorYTodosLoConsultan() throws Exception {
        String admin = login("admin", "Admin123!");

        mockMvc.perform(post("/api/providers").header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON).content(providerBody("HostingSur", "alta")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nombre").value("HostingSur"))
                .andExpect(jsonPath("$.criticidad").value("ALTA"))
                .andExpect(jsonPath("$.revisionPendiente").value(false));

        Long id = providerRepository.findAll().get(0).getId();
        mockMvc.perform(patch("/api/providers/" + id).header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"criticidad\":\"MEDIA\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.criticidad").value("MEDIA"));

        String viewer = login("viewer", "Viewer123!");
        mockMvc.perform(get("/api/providers").header("Authorization", "Bearer " + viewer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void analystYViewerNoPuedenCrearNiEditarProveedores() throws Exception {
        Provider p = newProvider("HostingSur", "ALTA", LocalDate.now());
        for (String[] cred : new String[][]{{"analyst", "Analyst123!"}, {"viewer", "Viewer123!"}}) {
            String token = login(cred[0], cred[1]);
            mockMvc.perform(post("/api/providers").header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON).content(providerBody("Otro", "BAJA")))
                    .andExpect(status().isForbidden());
            mockMvc.perform(patch("/api/providers/" + p.getId()).header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON).content("{\"criticidad\":\"BAJA\"}"))
                    .andExpect(status().isForbidden());
            mockMvc.perform(get("/api/providers/" + p.getId() + "/report").header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk());
        }
        mockMvc.perform(get("/api/providers")).andExpect(status().isUnauthorized());
    }

    @Test
    void validacionesDuplicadoYNoEncontrado() throws Exception {
        String admin = login("admin", "Admin123!");
        mockMvc.perform(post("/api/providers").header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON).content(providerBody("HostingSur", "ALTA")))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/providers").header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON).content(providerBody("hostingsur", "ALTA")))
                .andExpect(status().isConflict());
        mockMvc.perform(post("/api/providers").header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON).content(providerBody("Nuevo", "URGENTE")))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/providers").header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"nombre\":\"\",\"servicio\":\"x\",\"criticidad\":\"ALTA\"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/providers/99999/report").header("Authorization", "Bearer " + admin))
                .andExpect(status().isNotFound());
    }

    @Test
    void informeMarcaEnRiesgoYNoDuplicaLaVulnerabilidadCompartida() throws Exception {
        Provider p = newProvider("HostingSur", "ALTA", LocalDate.now().minusMonths(1));
        Asset a1 = newAsset("API de pagos", p);
        Asset a2 = newAsset("Base de datos", p);
        newAsset("Activo de otro proveedor", newProvider("PagoSeguro", "ALTA", LocalDate.now()));
        // Una sola vulnerabilidad CRITICA que afecta a los dos activos del mismo proveedor.
        newVulnerability("VFU-0001", "ABIERTA", "CRITICA", new BigDecimal("9.8"), a1, a2);
        String viewer = login("viewer", "Viewer123!");

        mockMvc.perform(get("/api/providers/" + p.getId() + "/report").header("Authorization", "Bearer " + viewer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalActivos").value(2))
                .andExpect(jsonPath("$.totalVulnerabilidadesPendientes").value(1))
                .andExpect(jsonPath("$.vulnerabilidadesCriticas").value(1))
                .andExpect(jsonPath("$.enRiesgo").value(true))
                .andExpect(jsonPath("$.nivelRiesgoCalculado").value("ALTO"))
                .andExpect(jsonPath("$.revisionPendiente").value(false))
                .andExpect(jsonPath("$.pendientes[0].activosAfectados.length()").value(2));
    }

    @Test
    void alResolverLaVulnerabilidadDejaDeEstarEnRiesgo() throws Exception {
        Provider p = newProvider("HostingSur", "ALTA", LocalDate.now());
        Asset a1 = newAsset("API de pagos", p);
        Vulnerability v = newVulnerability("VFU-0001", "PENDIENTE_REMEDIACION", "CRITICA", new BigDecimal("9.8"), a1);
        String admin = login("admin", "Admin123!");

        mockMvc.perform(get("/api/providers/" + p.getId() + "/report").header("Authorization", "Bearer " + admin))
                .andExpect(jsonPath("$.enRiesgo").value(true));

        v.setStatus("RESUELTA");
        vulnerabilityRepository.save(v);

        mockMvc.perform(get("/api/providers/" + p.getId() + "/report").header("Authorization", "Bearer " + admin))
                .andExpect(jsonPath("$.enRiesgo").value(false))
                .andExpect(jsonPath("$.totalVulnerabilidadesPendientes").value(0))
                .andExpect(jsonPath("$.nivelRiesgoCalculado").value("BAJO"));
    }

    @Test
    void sinActivosYConRevisionVencidaMuestraRevisionPendienteSinEstarEnRiesgo() throws Exception {
        Provider sinActivos = newProvider("SoporteLocal", "ALTA", LocalDate.now().minusMonths(18));
        Provider mediaConCritica = newProvider("CorreoNube", "MEDIA", LocalDate.now());
        Asset a = newAsset("Correo", mediaConCritica);
        newVulnerability("VFU-0002", "ABIERTA", "CRITICA", new BigDecimal("9.8"), a);
        String admin = login("admin", "Admin123!");

        mockMvc.perform(get("/api/providers/" + sinActivos.getId() + "/report").header("Authorization", "Bearer " + admin))
                .andExpect(jsonPath("$.totalActivos").value(0))
                .andExpect(jsonPath("$.enRiesgo").value(false))
                .andExpect(jsonPath("$.revisionPendiente").value(true))
                .andExpect(jsonPath("$.nivelRiesgoCalculado").value("MEDIO"));

        // Criticidad MEDIA: aunque tenga una CRITICA abierta no es "En riesgo" (la regla exige criticidad ALTA).
        mockMvc.perform(get("/api/providers/" + mediaConCritica.getId() + "/report").header("Authorization", "Bearer " + admin))
                .andExpect(jsonPath("$.enRiesgo").value(false))
                .andExpect(jsonPath("$.vulnerabilidadesCriticas").value(1));
    }
}
