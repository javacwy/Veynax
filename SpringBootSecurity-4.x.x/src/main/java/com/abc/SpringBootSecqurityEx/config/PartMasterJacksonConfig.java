package com.abc.SpringBootSecqurityEx.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Jackson 2 mapper for the Part Master JSON attribute payload. */
@Configuration
public class PartMasterJacksonConfig {
    @Bean
    public ObjectMapper partMasterObjectMapper() {
        return new ObjectMapper();
    }
}
