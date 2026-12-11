package com.vulnfollowup.backend;

import com.vulnfollowup.backend.model.Role;
import com.vulnfollowup.backend.model.User;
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

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AuthSecurityTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private UserRepository userRepository;

    @BeforeEach
    void setUp() {
        userRepository.deleteAll();
        roleRepository.deleteAll();

        Role adminRole = roleRepository.save(new Role((short) 1, "ADMIN"));
        Role analystRole = roleRepository.save(new Role((short) 2, "ANALYST"));
        Role viewerRole = roleRepository.save(new Role((short) 3, "VIEWER"));

        // Mismos hashes BCrypt de database/seed_data.sql para comprobar compatibilidad con T03
        userRepository.save(new User("admin", "$2a$10$X4IMwHV5z/iA5h5v/7XKC.L98Ucr0odPKw7lHqiTgJmQfCRUv9zpy", adminRole, true));
        userRepository.save(new User("analyst", "$2a$10$IZB.QHpjcVd9z0bmSB/a0Oqnnv.7PJV.g3WxDHKJ9/XkBIFguQ7m2", analystRole, true));
        userRepository.save(new User("viewer", "$2a$10$LunJ8Kn11fUgpG2UWSLlEefof8aO6U05YMKfL/d.JV5ykpQIOzVhy", viewerRole, true));
        userRepository.save(new User("inactivo", "$2a$10$LunJ8Kn11fUgpG2UWSLlEefof8aO6U05YMKfL/d.JV5ykpQIOzVhy", viewerRole, false));
    }

    @Test
    void healthEndpointEsPublico() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void loginValidoDevuelveTokenYSinHash() throws Exception {
        String body = """
                {"username": "analyst", "password": "Analyst123!"}
                """;

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("analyst"))
                .andExpect(jsonPath("$.role").value("ANALYST"))
                .andExpect(jsonPath("$.type").value("Bearer"))
                .andExpect(jsonPath("$.authenticated").value(true))
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(content().string(not(containsString("passwordHash"))))
                .andExpect(content().string(not(containsString("$2a$"))));
    }

    @Test
    void loginPasswordErroneaDevuelve401() throws Exception {
        String body = """
                {"username": "analyst", "password": "Incorrecta!"}
                """;

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void loginUsuarioInactivoDevuelve401() throws Exception {
        String body = """
                {"username": "inactivo", "password": "Viewer123!"}
                """;

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void loginCamposVaciosDevuelve400() throws Exception {
        String body = """
                {"username": "", "password": ""}
                """;

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void peticionProtegidaSinTokenDevuelve401() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/assets"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void peticionConTokenManipuladoDevuelve401() throws Exception {
        String token = obtenerToken("analyst", "Analyst123!");
        String tokenRoto = token.substring(0, token.length() - 3) + "xxx";

        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer " + tokenRoto))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void viewerPuedeLeerPeroNoEscribirDevuelve403() throws Exception {
        String viewerToken = obtenerToken("viewer", "Viewer123!");

        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer " + viewerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("VIEWER"));

        // Pruebas de escritura prohibida para VIEWER (revision de Pablo en T04)
        mockMvc.perform(post("/api/assets")
                        .header("Authorization", "Bearer " + viewerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        mockMvc.perform(patch("/api/vulnerabilities/VFU-0001/status")
                        .header("Authorization", "Bearer " + viewerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/providers")
                        .header("Authorization", "Bearer " + viewerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void analystNoPuedeGestionarProveedoresYAdminSiPasaFiltro() throws Exception {
        String analystToken = obtenerToken("analyst", "Analyst123!");
        String adminToken = obtenerToken("admin", "Admin123!");

        mockMvc.perform(post("/api/providers")
                        .header("Authorization", "Bearer " + analystToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());

        // ANALYST supera el filtro de seguridad en /api/assets (400 porque el cuerpo vacio no valida; ya existe el controlador de T05)
        mockMvc.perform(post("/api/assets")
                        .header("Authorization", "Bearer " + analystToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        // ADMIN supera el filtro de seguridad en /api/providers (400 porque el cuerpo vacio no valida; ya existe el controlador de T12)
        mockMvc.perform(post("/api/providers")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    private String obtenerToken(String username, String password) throws Exception {
        String body = String.format("{\"username\":\"%s\",\"password\":\"%s\"}", username, password);
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("token").asString();
    }
}
