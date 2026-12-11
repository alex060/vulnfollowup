package com.vulnfollowup.backend;

import com.vulnfollowup.backend.model.Asset;
import com.vulnfollowup.backend.model.Role;
import com.vulnfollowup.backend.model.User;
import com.vulnfollowup.backend.model.Vulnerability;
import com.vulnfollowup.backend.repository.*;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.ObjectMapper;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * T10: edicion simultanea de la misma vulnerabilidad.
 *
 * Dos pruebas con el mismo guion y dos resultados:
 *  1) SIN proteccion (SQL a mano que ignora la version): dos personas leen la misma fila, esperan en una barrera
 *     y guardan. La segunda escritura pisa en silencio el cambio de la primera.
 *  2) CON proteccion (el endpoint real, con @Version): las dos peticiones HTTP leen la version 0 y esperan en una
 *     barrera ANTES de comprobar nada, asi que las dos pasan la comprobacion explicita de la version. Una guarda y la
 *     otra recibe 409 desde el UPDATE ... WHERE version = ?. El cambio aceptado no se pierde.
 *
 * La opcion insegura vive solo en esta prueba; el backend normal no la tiene.
 */
@SpringBootTest
@AutoConfigureMockMvc
class ConcurrencyControllerTests {

    private static final String ID = "VFU-0001";
    private static final String MENSAJE_409 = "Otra persona ha modificado este registro. Actualiza y revisa tu cambio";

    /** Punto de encuentro de las dos peticiones. Desarmada no hace nada, asi no afecta al resto de pruebas. */
    static final class RaceGate {
        private volatile CyclicBarrier barrier;

        void arm() { barrier = new CyclicBarrier(2); }

        void disarm() { barrier = null; }

        void pass() {
            CyclicBarrier b = barrier;
            if (b == null) return;
            try {
                b.await(10, TimeUnit.SECONDS);
            } catch (Exception e) {
                throw new IllegalStateException("Las dos peticiones no coincidieron en la barrera: " + e, e);
            }
        }
    }

    static final RaceGate GATE = new RaceGate();

    /**
     * Envuelve el repositorio solo en esta clase de pruebas: justo despues de LEER la vulnerabilidad (y antes de que
     * el servicio compare versiones y escriba) las peticiones esperan a que llegue la otra.
     */
    @TestConfiguration
    static class RaceGateConfig {
        @Bean
        static BeanPostProcessor gateAfterVulnerabilityRead() {
            return new BeanPostProcessor() {
                @Override
                public Object postProcessAfterInitialization(Object bean, String beanName) {
                    if (!(bean instanceof VulnerabilityRepository repo)) return bean;
                    return Proxy.newProxyInstance(
                            VulnerabilityRepository.class.getClassLoader(),
                            new Class<?>[]{VulnerabilityRepository.class},
                            (proxy, method, args) -> {
                                Object result;
                                try {
                                    result = method.invoke(repo, args);
                                } catch (InvocationTargetException e) {
                                    throw e.getCause();
                                }
                                if (method.getName().equals("findWithAssetsById")) GATE.pass();
                                return result;
                            });
                }
            };
        }
    }

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private PlatformTransactionManager transactionManager;
    @PersistenceContext private EntityManager entityManager;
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
        userRepository.save(new User("analyst", "$2a$10$IZB.QHpjcVd9z0bmSB/a0Oqnnv.7PJV.g3WxDHKJ9/XkBIFguQ7m2", analystRole, true));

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
        GATE.disarm();
        auditRepository.deleteAll();
        commentRepository.deleteAll();
        cvssRepository.deleteAll();
        vulnerabilityRepository.deleteAll();
        assetRepository.deleteAll();
        providerRepository.deleteAll();
        userRepository.deleteAll();
        roleRepository.deleteAll();
    }

    // ---------------------------------------------------------------------------------------------------------
    // 1) SIN proteccion: el cambio de uno se pierde en silencio
    // ---------------------------------------------------------------------------------------------------------

    @Test
    void sinProteccionLaSegundaEscrituraPisaElCambioDeLaPrimera() throws Exception {
        Vulnerability v = vulnerabilityRepository.findById(ID).orElseThrow();
        v.setResponsible("Original");
        v.setTargetDate(LocalDate.of(2026, 12, 15));
        v = vulnerabilityRepository.saveAndFlush(v);
        Integer versionAntes = v.getVersion();

        CyclicBarrier barrera = new CyclicBarrier(2);
        TransactionTemplate tx = new TransactionTemplate(transactionManager);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            // Alex solo quiere cambiar el responsable; Adri solo la fecha. Cada uno guarda la fila como la leyo.
            Future<?> alex = pool.submit(() -> tx.executeWithoutResult(s -> editarSinProteccion(barrera, "Alex", null)));
            Future<?> adri = pool.submit(() -> tx.executeWithoutResult(s -> editarSinProteccion(barrera, null, "2026-12-22")));
            alex.get(30, TimeUnit.SECONDS);
            adri.get(30, TimeUnit.SECONDS);
        } finally {
            pool.shutdownNow();
        }

        Vulnerability fin = vulnerabilityRepository.findById(ID).orElseThrow();
        boolean sobreviveAlex = "Alex".equals(fin.getResponsible());
        boolean sobreviveAdri = LocalDate.of(2026, 12, 22).equals(fin.getTargetDate());
        System.out.println("[T10 sin proteccion] responsable=" + fin.getResponsible()
                + ", fechaObjetivo=" + fin.getTargetDate() + ", version=" + fin.getVersion()
                + " -> se ha perdido el cambio de " + (sobreviveAlex ? "Adri" : "Alex"));

        // Los dos cambios eran compatibles y deberian estar los dos; solo queda uno y nadie recibe un aviso
        assertTrue(sobreviveAlex ^ sobreviveAdri, "Debe sobrevivir exactamente uno de los dos cambios (se pierde el otro)");
        assertEquals(versionAntes, fin.getVersion(), "Sin proteccion ni siquiera cambia la version: no hay aviso posible");
    }

    private void editarSinProteccion(CyclicBarrier barrera, String nuevoResponsable, String nuevaFecha) {
        Object[] fila = (Object[]) entityManager.createNativeQuery(
                        "SELECT responsible, CAST(target_date AS VARCHAR) FROM vulnerabilities WHERE id = ?1")
                .setParameter(1, ID)
                .getSingleResult();
        String responsable = nuevoResponsable != null ? nuevoResponsable : (String) fila[0];
        String fecha = nuevaFecha != null ? nuevaFecha : (String) fila[1];
        try {
            barrera.await(10, TimeUnit.SECONDS); // los dos han leido antes de que ninguno escriba
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
        entityManager.createNativeQuery(
                        "UPDATE vulnerabilities SET responsible = ?1, target_date = CAST(?2 AS DATE) WHERE id = ?3")
                .setParameter(1, responsable)
                .setParameter(2, fecha)
                .setParameter(3, ID)
                .executeUpdate();
    }

    // ---------------------------------------------------------------------------------------------------------
    // 2) CON proteccion: una escritura se confirma y la otra recibe 409
    // ---------------------------------------------------------------------------------------------------------

    @Test
    void conProteccionUnaEscrituraGanaYLaOtraRecibe409SinPerderElCambio() throws Exception {
        String token = login("analyst", "Analyst123!");

        MvcResult resAlex;
        MvcResult resAdri;
        GATE.arm();
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            // Las dos leen la version 0 y esperan en la barrera; despues las dos intentan guardar
            Future<MvcResult> alex = pool.submit(() ->
                    doPatch(token, body("PENDIENTE_REMEDIACION", "Alex", "2026-12-20", null, 0)));
            Future<MvcResult> adri = pool.submit(() ->
                    doPatch(token, body("PENDIENTE_REMEDIACION", "Adri", "2026-12-22", null, 0)));
            resAlex = alex.get(30, TimeUnit.SECONDS);
            resAdri = adri.get(30, TimeUnit.SECONDS);
        } finally {
            GATE.disarm();
            pool.shutdownNow();
        }

        int statusAlex = resAlex.getResponse().getStatus();
        int statusAdri = resAdri.getResponse().getStatus();
        assertEquals(List.of(200, 409), List.of(statusAlex, statusAdri).stream().sorted().toList(),
                "Una escritura se confirma (200) y la otra recibe un conflicto (409)");

        MvcResult perdedora = statusAlex == 409 ? resAlex : resAdri;
        String ganador = statusAlex == 200 ? "Alex" : "Adri";
        String fechaGanador = statusAlex == 200 ? "2026-12-20" : "2026-12-22";

        // El mensaje exacto solo sale del manejador de @Version: las dos habian pasado la comprobacion explicita
        String mensaje = objectMapper.readTree(perdedora.getResponse().getContentAsString()).get("message").asString();
        assertEquals(MENSAJE_409, mensaje);

        // El cambio aceptado no se ha perdido y el rechazado no deja estado, comentario ni auditoria
        mockMvc.perform(get("/api/vulnerabilities/" + ID).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("PENDIENTE_REMEDIACION"))
                .andExpect(jsonPath("$.responsable").value(ganador))
                .andExpect(jsonPath("$.fechaObjetivo").value(fechaGanador))
                .andExpect(jsonPath("$.version").value(1));
        assertEquals(1, commentRepository.count());
        assertEquals(1, auditRepository.count());

        // La persona del 409 refresca (ve version 1 y el cambio del otro) y repite conscientemente SU siguiente paso
        assertEquals(200, doPatch(token, body("RESUELTA", null, null, "Consulta parametrizada y comprobada", 1))
                .getResponse().getStatus());
        mockMvc.perform(get("/api/vulnerabilities/" + ID).header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.estado").value("RESUELTA"))
                .andExpect(jsonPath("$.responsable").value(ganador))
                .andExpect(jsonPath("$.version").value(2));
        assertEquals(2, commentRepository.count());
        assertEquals(2, auditRepository.count());
    }

    // ---------------------------------------------------------------------------------------------------------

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

    private MvcResult doPatch(String token, String body) throws Exception {
        return mockMvc.perform(patch("/api/vulnerabilities/" + ID + "/status")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andReturn();
    }
}
