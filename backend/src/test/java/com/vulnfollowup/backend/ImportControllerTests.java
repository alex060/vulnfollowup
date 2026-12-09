package com.vulnfollowup.backend;

import com.vulnfollowup.backend.model.Asset;
import com.vulnfollowup.backend.model.Provider;
import com.vulnfollowup.backend.model.Role;
import com.vulnfollowup.backend.model.User;
import com.vulnfollowup.backend.repository.AssetRepository;
import com.vulnfollowup.backend.repository.CvssAssessmentRepository;
import com.vulnfollowup.backend.repository.ProviderRepository;
import com.vulnfollowup.backend.repository.RoleRepository;
import com.vulnfollowup.backend.repository.UserRepository;
import com.vulnfollowup.backend.repository.VulnerabilityRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ImportControllerTests {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private VulnerabilityRepository vulnerabilityRepository;
    @Autowired private CvssAssessmentRepository cvssAssessmentRepository;
    @Autowired private AssetRepository assetRepository;
    @Autowired private ProviderRepository providerRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;

    private Long assetId;

    @BeforeEach
    void setUp() {
        cvssAssessmentRepository.deleteAll();
        vulnerabilityRepository.deleteAll();
        assetRepository.deleteAll();
        providerRepository.deleteAll();
        userRepository.deleteAll();
        roleRepository.deleteAll();

        Role analystRole = roleRepository.save(new Role((short) 2, "ANALYST"));
        Role viewerRole = roleRepository.save(new Role((short) 3, "VIEWER"));

        userRepository.save(new User("analyst", "$2a$10$IZB.QHpjcVd9z0bmSB/a0Oqnnv.7PJV.g3WxDHKJ9/XkBIFguQ7m2", analystRole, true));
        userRepository.save(new User("viewer", "$2a$10$LunJ8Kn11fUgpG2UWSLlEefof8aO6U05YMKfL/d.JV5ykpQIOzVhy", viewerRole, true));

        Provider p = new Provider();
        p.setName("HostingSur");
        p.setService("Cloud");
        p.setCriticality("ALTA");
        providerRepository.save(p);

        Asset a = new Asset();
        a.setName("API de pagos");
        a.setType("SERVICIO_WEB");
        a.setResponsible("Equipo Pasarela");
        a.setEnvironment("PRODUCCION");
        a.setStatus("ACTIVO");
        a.setProvider(p);
        assetId = assetRepository.save(a).getId();
    }

    private String login(String user, String pass) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + user + "\",\"password\":\"" + pass + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode node = objectMapper.readTree(res.getResponse().getContentAsString());
        return node.get("token").asText();
    }

    @Test
    void importarLoteValidoDe20Registros() throws Exception {
        String token = login("analyst", "Analyst123!");
        List<String> items = new ArrayList<>();
        for (int i = 1; i <= 20; i++) {
            String id = String.format("VFU-%04d", 100 + i);
            items.add("""
                    {
                      "id": "%s",
                      "titulo": "Vulnerabilidad lote %d",
                      "descripcion": "Prueba de importacion",
                      "cvssVersion": "3.1",
                      "cvssVector": "CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:H/I:H/A:H",
                      "score": 9.8,
                      "severidad": "CRITICA",
                      "assetIds": [%d]
                    }
                    """.formatted(id, i, assetId));
        }
        String json = "[" + String.join(",", items) + "]";

        mockMvc.perform(post("/api/imports/vulnerabilities")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.importedCount").value(20));

        assertEquals(20, vulnerabilityRepository.count());
    }

    @Test
    void importarLoteInvalidoHaceRollbackYNoGuardaNada() throws Exception {
        String token = login("analyst", "Analyst123!");
        String json = """
                [
                  {
                    "id": "VFU-0201",
                    "titulo": "Registro valido 1",
                    "descripcion": "Ok",
                    "cvssVersion": "3.1",
                    "cvssVector": "CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:H/I:H/A:H",
                    "score": 9.8,
                    "severidad": "CRITICA",
                    "assetIds": [%d]
                  },
                  {
                    "id": "VFU-0202",
                    "titulo": "Registro con error CVSS",
                    "descripcion": "Severidad incoherente",
                    "cvssVersion": "3.1",
                    "cvssVector": "CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:H/I:H/A:H",
                    "score": 9.8,
                    "severidad": "BAJA",
                    "assetIds": [%d]
                  }
                ]
                """.formatted(assetId, assetId);

        mockMvc.perform(post("/api/imports/vulnerabilities")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Registro 2:")));

        assertEquals(0, vulnerabilityRepository.count());
    }

    @Test
    void viewerNoPuedeImportar() throws Exception {
        String token = login("viewer", "Viewer123!");
        mockMvc.perform(post("/api/imports/vulnerabilities")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("[]"))
                .andExpect(status().isForbidden());
    }
}
