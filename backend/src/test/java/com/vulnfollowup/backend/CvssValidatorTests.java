package com.vulnfollowup.backend;

import com.vulnfollowup.backend.model.Asset;
import com.vulnfollowup.backend.model.Role;
import com.vulnfollowup.backend.model.User;
import com.vulnfollowup.backend.repository.*;
import com.vulnfollowup.backend.service.CvssValidatorService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class CvssValidatorTests {

    @Autowired private CvssValidatorService cvssValidatorService;
    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private CvssAssessmentRepository cvssRepository;
    @Autowired private VulnerabilityRepository vulnerabilityRepository;
    @Autowired private AssetRepository assetRepository;
    @Autowired private ProviderRepository providerRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;

    private long assetId;

    @BeforeEach
    void setUp() {
        cvssRepository.deleteAll();
        vulnerabilityRepository.deleteAll();
        assetRepository.deleteAll();
        providerRepository.deleteAll();
        userRepository.deleteAll();
        roleRepository.deleteAll();

        Role analystRole = roleRepository.save(new Role((short) 2, "ANALYST"));
        Role viewerRole = roleRepository.save(new Role((short) 3, "VIEWER"));
        userRepository.save(new User("analyst", "$2a$10$IZB.QHpjcVd9z0bmSB/a0Oqnnv.7PJV.g3WxDHKJ9/XkBIFguQ7m2", analystRole, true));
        userRepository.save(new User("viewer", "$2a$10$LunJ8Kn11fUgpG2UWSLlEefof8aO6U05YMKfL/d.JV5ykpQIOzVhy", viewerRole, true));

        Asset a = new Asset();
        a.setName("API de pagos");
        a.setType("SERVICIO_WEB");
        a.setResponsible("Equipo Pasarela");
        a.setEnvironment("PRODUCCION");
        assetId = assetRepository.save(a).getId();
    }

    @Test
    void ejemplosSeedDataYFirstCoincidenConCalculadora() {
        // Casos reales de database/seed_data.sql verificados contra FIRST CVSS 3.1
        assertValid("CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:H/I:H/A:H", "9.8", "CRITICA");
        assertValid("CVSS:3.1/AV:N/AC:L/PR:L/UI:N/S:U/C:H/I:N/A:N", "6.5", "MEDIA");
        assertValid("CVSS:3.1/AV:N/AC:L/PR:N/UI:R/S:C/C:L/I:L/A:N", "6.1", "MEDIA");
        assertValid("CVSS:3.1/AV:L/AC:L/PR:L/UI:N/S:U/C:H/I:H/A:H", "7.8", "ALTA");
        assertValid("CVSS:3.1/AV:N/AC:H/PR:N/UI:N/S:U/C:H/I:H/A:H", "8.1", "ALTA");
        assertValid("CVSS:3.1/AV:L/AC:H/PR:L/UI:R/S:U/C:L/I:N/A:N", "2.2", "BAJA");
        assertValid("CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:C/C:H/I:H/A:H", "10.0", "CRITICA");
        assertValid("CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:N/I:N/A:N", "0.0", "INFORMATIVA");
    }

    @Test
    void fronterasExactasSegunGuia() {
        assertValid("CVSS:3.1/AV:L/AC:H/PR:H/UI:N/S:U/C:L/I:L/A:L", "3.9", "BAJA");
        assertValid("CVSS:3.1/AV:N/AC:H/PR:N/UI:N/S:C/C:L/I:N/A:N", "4.0", "MEDIA");
        assertValid("CVSS:3.1/AV:N/AC:L/PR:H/UI:R/S:C/C:H/I:L/A:N", "6.9", "MEDIA");
        assertValid("CVSS:3.1/AV:N/AC:H/PR:N/UI:N/S:U/C:H/I:L/A:L", "7.0", "ALTA");
        assertValid("CVSS:3.1/AV:N/AC:H/PR:N/UI:N/S:C/C:H/I:H/A:L", "8.9", "ALTA");
        assertValid("CVSS:3.1/AV:N/AC:H/PR:N/UI:N/S:C/C:H/I:H/A:H", "9.0", "CRITICA");
    }

    @Test
    void rechazaDatosInvalidosYDesajusteVectorScore() {
        String v98 = "CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:H/I:H/A:H";

        // Version 4.0 con vector 3.1
        assertReject("4.0", v98, "9.8", "CRITICA");
        // Vector 4.0 con version 3.1
        assertReject("3.1", "CVSS:4.0/AV:N/AC:L/AT:N/PR:N/UI:N/VC:H/VI:H/VA:H/SC:N/SI:N/SA:N", "9.8", "CRITICA");
        // Puntuacion negativa y mayor que 10
        assertReject("3.1", v98, "-0.1", "BAJA");
        assertReject("3.1", v98, "10.1", "CRITICA");
        // Metrica ausente y metrica repetida
        assertReject("3.1", "CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:H/I:H", "9.8", "CRITICA");
        assertReject("3.1", "CVSS:3.1/AV:N/AV:N/AC:L/PR:N/UI:N/S:U/C:H/I:H/A:H", "9.8", "CRITICA");
        // Vector valido (9.8) pero score manipulado (5.0 MEDIA) -> debe rechazarse por incoherencia
        assertReject("3.1", v98, "5.0", "MEDIA");
        // Severidad Baja con score 9.8
        assertReject("3.1", v98, "9.8", "BAJA");
    }

    @Test
    void endpointAssessmentActualizaValoracionYRespetaPermisos() throws Exception {
        String analystToken = login("analyst", "Analyst123!");
        String viewerToken = login("viewer", "Viewer123!");

        // Creamos VFU-0001 con 9.8 CRITICA
        String createBody = """
                {
                  "id": "VFU-0001",
                  "titulo": "Fallo inicial",
                  "cvssVersion": "3.1",
                  "cvssVector": "CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:H/I:H/A:H",
                  "score": 9.8,
                  "severidad": "CRITICA",
                  "assetIds": [%d]
                }
                """.formatted(assetId);
        mockMvc.perform(post("/api/vulnerabilities")
                        .header("Authorization", "Bearer " + analystToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isCreated());

        // Recalificamos sin mandar severidad explicita -> backend calcula MEDIA para score 6.5
        String assessBody = """
                {
                  "cvssVersion": "3.1",
                  "cvssVector": "CVSS:3.1/AV:N/AC:L/PR:L/UI:N/S:U/C:H/I:N/A:N",
                  "score": 6.5
                }
                """;
        mockMvc.perform(post("/api/vulnerabilities/VFU-0001/assessment")
                        .header("Authorization", "Bearer " + analystToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(assessBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.score").value(6.5))
                .andExpect(jsonPath("$.severidad").value("MEDIA"));

        // Score que no corresponde al vector -> 400
        String badAssessBody = """
                {
                  "cvssVersion": "3.1",
                  "cvssVector": "CVSS:3.1/AV:N/AC:L/PR:L/UI:N/S:U/C:H/I:N/A:N",
                  "score": 9.8,
                  "severidad": "CRITICA"
                }
                """;
        mockMvc.perform(post("/api/vulnerabilities/VFU-0001/assessment")
                        .header("Authorization", "Bearer " + analystToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(badAssessBody))
                .andExpect(status().isBadRequest());

        // VIEWER no puede valorar -> 403
        mockMvc.perform(post("/api/vulnerabilities/VFU-0001/assessment")
                        .header("Authorization", "Bearer " + viewerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(assessBody))
                .andExpect(status().isForbidden());

        // Vulnerabilidad inexistente -> 404
        mockMvc.perform(post("/api/vulnerabilities/VFU-9999/assessment")
                        .header("Authorization", "Bearer " + analystToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(assessBody))
                .andExpect(status().isNotFound());
    }

    private void assertValid(String vector, String score, String expectedSeverity) {
        CvssValidatorService.ValidatedCvss res = cvssValidatorService.validateAndNormalize(
                "3.1", vector, new BigDecimal(score), expectedSeverity);
        assertEquals(new BigDecimal(score), res.score());
        assertEquals(expectedSeverity, res.severity());
    }

    private void assertReject(String version, String vector, String score, String severity) {
        assertThrows(ResponseStatusException.class, () ->
                cvssValidatorService.validateAndNormalize(version, vector, new BigDecimal(score), severity));
    }

    private String login(String user, String pass) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + user + "\",\"password\":\"" + pass + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("token").asString();
    }
}
