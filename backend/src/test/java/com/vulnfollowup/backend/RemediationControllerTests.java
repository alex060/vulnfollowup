package com.vulnfollowup.backend;

import com.vulnfollowup.backend.model.Asset;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** T09: remediacion (transiciones), comentarios con evidencia y auditoria. */
@SpringBootTest
@AutoConfigureMockMvc
class RemediationControllerTests {

    private static final String ID = "VFU-0001";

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

    @BeforeEach
    void setUp() {
        clean();
        Role analystRole = roleRepository.save(new Role((short) 2, "ANALYST"));
        Role viewerRole = roleRepository.save(new Role((short) 3, "VIEWER"));
        userRepository.save(new User("analyst", "$2a$10$IZB.QHpjcVd9z0bmSB/a0Oqnnv.7PJV.g3WxDHKJ9/XkBIFguQ7m2", analystRole, true));
        userRepository.save(new User("viewer", "$2a$10$LunJ8Kn11fUgpG2UWSLlEefof8aO6U05YMKfL/d.JV5ykpQIOzVhy", viewerRole, true));

        Asset a = new Asset();
        a.setName("API de pagos");
        a.setType("SERVICIO_WEB");
        a.setResponsible("Equipo");
        a.setEnvironment("PRODUCCION");
        a = assetRepository.save(a);

        Vulnerability v = new Vulnerability();
        v.setId(ID);
        v.setTitle("Inyeccion SQL en login");
        v.getAssets().add(a);
        vulnerabilityRepository.save(v);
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

    private String body(String estado, String responsable, String fecha, String evidencia, int version) {
        StringBuilder sb = new StringBuilder("{\"nuevoEstado\":\"" + estado + "\",\"versionActual\":" + version);
        if (responsable != null) sb.append(",\"responsable\":\"").append(responsable).append("\"");
        if (fecha != null) sb.append(",\"fechaObjetivo\":\"").append(fecha).append("\"");
        if (evidencia != null) sb.append(",\"evidencia\":\"").append(evidencia).append("\"");
        return sb.append("}").toString();
    }

    private org.springframework.test.web.servlet.ResultActions doPatch(String token, String body) throws Exception {
        return mockMvc.perform(patch("/api/vulnerabilities/" + ID + "/status")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    @Test
    void recorridoCompletoAbiertaPendienteResueltaCerradaConComentariosYAuditoria() throws Exception {
        String token = login("analyst", "Analyst123!");

        doPatch(token, body("PENDIENTE_REMEDIACION", "Alex", "2026-12-20", null, 0))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("PENDIENTE_REMEDIACION"))
                .andExpect(jsonPath("$.responsable").value("Alex"))
                .andExpect(jsonPath("$.fechaObjetivo").value("2026-12-20"))
                .andExpect(jsonPath("$.version").value(1));

        doPatch(token, body("RESUELTA", null, null, "Consulta parametrizada y comprobada en pruebas", 1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("RESUELTA"))
                .andExpect(jsonPath("$.version").value(2));

        doPatch(token, body("CERRADA", null, null, null, 2))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("CERRADA"))
                .andExpect(jsonPath("$.version").value(3));

        // Tres cambios -> tres comentarios (la evidencia queda en el de RESUELTA) y tres eventos de auditoria
        mockMvc.perform(get("/api/vulnerabilities/" + ID + "/comments").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[1].autor").value("analyst"))
                .andExpect(jsonPath("$[1].evidencia").value("Consulta parametrizada y comprobada en pruebas"));

        mockMvc.perform(get("/api/vulnerabilities/" + ID + "/history").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].accion").value("STATUS_CHANGE"))
                .andExpect(jsonPath("$[0].usuario").value("analyst"))
                .andExpect(jsonPath("$[0].valorAnterior").value("estado=ABIERTA; responsable=null; fechaObjetivo=null"))
                .andExpect(jsonPath("$[0].valorNuevo").value("estado=PENDIENTE_REMEDIACION; responsable=Alex; fechaObjetivo=2026-12-20"));
    }

    @Test
    void saltarPasosEsRechazadoYNoDejaComentarioNiAuditoria() throws Exception {
        String token = login("analyst", "Analyst123!");

        // ABIERTA -> RESUELTA y ABIERTA -> CERRADA estan prohibidos
        doPatch(token, body("RESUELTA", null, null, "Ya esta arreglado", 0)).andExpect(status().isBadRequest());
        doPatch(token, body("CERRADA", null, null, null, 0)).andExpect(status().isBadRequest());
        doPatch(token, body("INVENTADO", null, null, null, 0)).andExpect(status().isBadRequest());

        assertEquals(0, commentRepository.count());
        assertEquals(0, auditRepository.count());
        mockMvc.perform(get("/api/vulnerabilities/" + ID).header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.estado").value("ABIERTA"))
                .andExpect(jsonPath("$.version").value(0));
    }

    @Test
    void pendienteExigeResponsableYFechaYResueltaExigeEvidencia() throws Exception {
        String token = login("analyst", "Analyst123!");

        doPatch(token, body("PENDIENTE_REMEDIACION", null, "2026-12-20", null, 0)).andExpect(status().isBadRequest());
        doPatch(token, body("PENDIENTE_REMEDIACION", "Alex", null, null, 0)).andExpect(status().isBadRequest());
        doPatch(token, body("PENDIENTE_REMEDIACION", "Alex", "2026-12-20", null, 0)).andExpect(status().isOk());

        doPatch(token, body("RESUELTA", null, null, null, 1)).andExpect(status().isBadRequest());
        doPatch(token, body("RESUELTA", null, null, "   ", 1)).andExpect(status().isBadRequest());

        // Solo el cambio valido dejo huella
        assertEquals(1, auditRepository.count());
        assertEquals(1, commentRepository.count());
    }

    @Test
    void versionAntiguaDevuelve409() throws Exception {
        String token = login("analyst", "Analyst123!");
        doPatch(token, body("PENDIENTE_REMEDIACION", "Alex", "2026-12-20", null, 0)).andExpect(status().isOk());

        // Otro cliente que aun cree que la version es la 0
        doPatch(token, body("RESUELTA", null, null, "Evidencia", 0)).andExpect(status().isConflict());
    }

    @Test
    void cerradaEsFinalYResueltaPuedeReabrirse() throws Exception {
        String token = login("analyst", "Analyst123!");
        doPatch(token, body("PENDIENTE_REMEDIACION", "Alex", "2026-12-20", null, 0)).andExpect(status().isOk());
        doPatch(token, body("RESUELTA", null, null, "Primer intento", 1)).andExpect(status().isOk());

        // La correccion no era buena: vuelve a PENDIENTE reutilizando responsable y fecha
        doPatch(token, body("PENDIENTE_REMEDIACION", null, null, null, 2))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.responsable").value("Alex"));
        doPatch(token, body("RESUELTA", null, null, "Segundo intento", 3)).andExpect(status().isOk());
        doPatch(token, body("CERRADA", null, null, null, 4)).andExpect(status().isOk());

        doPatch(token, body("PENDIENTE_REMEDIACION", "Alex", "2027-01-10", null, 5)).andExpect(status().isBadRequest());
    }

    @Test
    void comentarioConEvidenciaSeGuardaConAutor() throws Exception {
        String token = login("analyst", "Analyst123!");

        mockMvc.perform(post("/api/vulnerabilities/" + ID + "/comments")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"texto\":\"Reproducido en pruebas\",\"evidencia\":\"captura-123.png\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.autor").value("analyst"))
                .andExpect(jsonPath("$.evidencia").value("captura-123.png"));

        mockMvc.perform(post("/api/vulnerabilities/" + ID + "/comments")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"texto\":\"   \"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/vulnerabilities/VFU-9999/comments")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"texto\":\"hola\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void viewerPuedeLeerPeroNoEscribir() throws Exception {
        String token = login("viewer", "Viewer123!");

        doPatch(token, body("PENDIENTE_REMEDIACION", "Alex", "2026-12-20", null, 0)).andExpect(status().isForbidden());
        mockMvc.perform(post("/api/vulnerabilities/" + ID + "/comments")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"texto\":\"hola\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/vulnerabilities/" + ID + "/comments").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/vulnerabilities/" + ID + "/history").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/vulnerabilities/" + ID + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("PENDIENTE_REMEDIACION", "Alex", "2026-12-20", null, 0)))
                .andExpect(status().isUnauthorized());
    }
}
