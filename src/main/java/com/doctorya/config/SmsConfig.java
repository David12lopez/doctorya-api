package com.doctorya.config;

import com.doctorya.services.IEnvioSms;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// SMS simulado mientras no exista un proveedor: el mensaje queda en el log de la API.
// Si se declara otro bean IEnvioSms, este deja de crearse.
@Slf4j
@Configuration
public class SmsConfig {

    @Bean
    @ConditionalOnMissingBean(IEnvioSms.class)
    public IEnvioSms envioSmsSimulado() {
        return new IEnvioSms() {
            @Override
            public void enviar(String telefono, String texto) {
                log.info("SMS (simulado) para {}: {}", telefono, texto);
            }

            @Override
            public boolean esSimulado() {
                return true;
            }
        };
    }
}
