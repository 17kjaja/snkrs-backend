package cl.duoc.snkrs;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class SnkrsIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;

    @Test
    void flujoCompletoAuthProductosYBoletas() throws Exception {
        // 1. Registro y token
        String regBody = "{\"nombre\":\"Cliente Test\",\"email\":\"integ@test.cl\",\"password\":\"Test123\"}";
        String regResp = mvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON).content(regBody))
                .andExpect(status().is2xxSuccessful())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn().getResponse().getContentAsString();
        String token = mapper.readTree(regResp).get("token").asText();

        // 2. Refresh y /yo
        mvc.perform(post("/api/v1/auth/refresh").header("Authorization", "Bearer " + token))
                .andExpect(status().is2xxSuccessful())
                .andExpect(jsonPath("$.token").isNotEmpty());

        mvc.perform(get("/api/v1/auth/yo").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.usuario.email").value("integ@test.cl"));

        // 3. Catálogo público
        String prodResp = mvc.perform(get("/api/v1/productos"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode primerProducto = mapper.readTree(prodResp).get(0);
        long productoId = primerProducto.get("id").asLong();
        String talla = primerProducto.get("tallas").get(0).asText();

        // 4. Crear boleta y consultar /mias
        String boletaBody = "{\"direccion\":\"Av. Siempre Viva 742\",\"detalles\":[{\"productoId\":" + productoId + ",\"talla\":\"" + talla + "\",\"cantidad\":1}]}";
        mvc.perform(post("/api/v1/boletas")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(boletaBody))
                .andExpect(status().is2xxSuccessful())
                .andExpect(jsonPath("$.codigo").isNotEmpty());

        mvc.perform(get("/api/v1/boletas/mias").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        // 5. Seguridad por rol (CLIENTE no puede ver usuarios; ADMIN sí)
        mvc.perform(get("/api/v1/usuarios").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());

        String adminResp = mvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"admin@snkrs.cl\",\"password\":\"Admin123\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String adminToken = mapper.readTree(adminResp).get("token").asText();

        mvc.perform(get("/api/v1/usuarios").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
    }
}
