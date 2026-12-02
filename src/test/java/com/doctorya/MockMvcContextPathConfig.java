package com.doctorya;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

// MockMvc no aplica server.servlet.context-path por si solo. Esta configuracion de pruebas
// lo establece una vez, para que las pruebas llamen a las mismas rutas que la API real (/api/...).
@Configuration
class MockMvcContextPathConfig {

    @Bean
    MockMvcBuilderCustomizer contextPathCustomizer(
            @Value("${server.servlet.context-path:}") String contextPath) {
        return builder -> builder.defaultRequest(
                MockMvcRequestBuilders.get("/").contextPath(contextPath));
    }
}
