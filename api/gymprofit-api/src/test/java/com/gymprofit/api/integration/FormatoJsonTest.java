package com.gymprofit.api.integration;

import com.gymprofit.api.exceptions.Response;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;

// GP-137: Jackson 3 trae otros valores de fábrica. La API se queda con los de Jackson 2
// (spring.jackson.use-jackson2-defaults) porque las apps instaladas no se actualizan solas.
@SpringBootTest
@AutoConfigureMockMvc
@DisplayName("GP-137 — el JSON sigue saliendo como con Jackson 2")
class FormatoJsonTest {

    @Autowired
    private JsonMapper mapper;

    private record Peticion(int series) {
    }

    @Test
    @DisplayName("las propiedades salen en el orden de la clase, no en alfabético")
    void orden_de_la_clase() {
        assertThat(mapper.writeValueAsString(Response.generalError(404, "no está")))
                .isEqualTo("{\"code\":404,\"message\":\"no está\",\"cause\":null}");
    }

    @Test
    @DisplayName("un null en un campo primitivo se lee como cero, no se rechaza")
    void null_en_primitivo() {
        assertThat(mapper.readValue("{\"series\":null}", Peticion.class).series()).isZero();
    }
}
