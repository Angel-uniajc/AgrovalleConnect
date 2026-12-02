package com.agrovalleconnect.agrovalle_connect.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class EstadoControllerIntegrationTest {

    private static final String URL_ESTADO = "/api/v1/estado";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void consultarEstado_conCommitRender_devuelveCommit() {
        EstadoController controller = new EstadoController("abc123");

        assertThat(controller.consultar().getBody().commit()).isEqualTo("abc123");
    }

    @Test
    void consultarEstado_sinToken_responde200ConEstadoUp() throws Exception {
        mockMvc.perform(get(URL_ESTADO))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("UP"))
                .andExpect(jsonPath("$.servicio").value("agrovalle-connect"))
                .andExpect(jsonPath("$.commit").value(""));
    }

    @Test
    void enviarPostAEstado_sinToken_responde401() throws Exception {
        mockMvc.perform(post(URL_ESTADO))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void crearPedido_sinToken_responde401() throws Exception {
        mockMvc.perform(post("/api/v1/pedidos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized());
    }
}
