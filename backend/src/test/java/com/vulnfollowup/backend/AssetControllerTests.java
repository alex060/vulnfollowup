package com.vulnfollowup.backend;

import com.vulnfollowup.backend.model.Provider;
import com.vulnfollowup.backend.model.Role;
import com.vulnfollowup.backend.model.User;
import com.vulnfollowup.backend.repository.AssetRepository;
import com.vulnfollowup.backend.repository.ProviderRepository;
import com.vulnfollowup.backend.repository.RoleRepository;
import com.vulnfollowup.backend.repository.UserRepository;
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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AssetControllerTests {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private AssetRepository assetRepository;
    @Autowired private ProviderRepository providerRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;

    private Long providerId;

    @BeforeEach
    void setUp() {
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
        providerId = providerRepository.save(p).getId();
    }

    private String login(String user, String pass) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + user + "\",\"password\":\"" + pass + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode node = objectMapper.readTree(res.getResponse().getContentAsString());
        return node.get("token").asString();
    }

    @Test
    void analystPuedeCrearListarYEditarActivo() throws Exception {
        String token = login("analyst", "Analyst123!");

        String body = """
                {
                  "nombre": "API de pagos",
                  "tipo": "SERVICIO_WEB",
                  "responsable": "Equipo Pasarela",
                  "entorno": "PRODUCCION",
                  "providerId": %d
                }
                """.formatted(providerId);

        MvcResult created = mockMvc.perform(post("/api/assets")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nombre").value("API de pagos"))
                .andExpect(jsonPath("$.estado").value("ACTIVO"))
                .andExpect(jsonPath("$.providerNombre").value("HostingSur"))
                .andReturn();

        long id = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/api/assets")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nombre").value("API de pagos"));

        mockMvc.perform(patch("/api/assets/" + id)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\": \"INACTIVO\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("INACTIVO"));
    }

    @Test
    void activoDuplicadoDevuelve409() throws Exception {
        String token = login("analyst", "Analyst123!");
        String body = """
                {
                  "nombre": "Portal",
                  "tipo": "APLICACION",
                  "responsable": "Equipo Web",
                  "entorno": "PRODUCCION"
                }
                """;

        mockMvc.perform(post("/api/assets")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/assets")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict());
    }

    @Test
    void viewerPuedeLeerPeroNoCrear() throws Exception {
        String token = login("viewer", "Viewer123!");

        mockMvc.perform(get("/api/assets")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/assets")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"X\",\"tipo\":\"RED\",\"responsable\":\"Eq\",\"entorno\":\"PRODUCCION\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/assets/1")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"INACTIVO\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void proveedorInexistenteYTipoInvalidoSeRechazan() throws Exception {
        String token = login("analyst", "Analyst123!");

        // Revision T05 (Alex): proveedor que no existe -> 404
        mockMvc.perform(post("/api/assets")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Servidor X\",\"tipo\":\"INFRAESTRUCTURA\",\"responsable\":\"Eq\",\"entorno\":\"PRODUCCION\",\"providerId\":99999}"))
                .andExpect(status().isNotFound());

        // Tipo de activo no permitido -> 400
        mockMvc.perform(post("/api/assets")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Servidor Y\",\"tipo\":\"INVENTADO\",\"responsable\":\"Eq\",\"entorno\":\"PRODUCCION\"}"))
                .andExpect(status().isBadRequest());

        // Edicion sobre activo inexistente -> 404
        mockMvc.perform(patch("/api/assets/99999")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"INACTIVO\"}"))
                .andExpect(status().isNotFound());
    }
}
