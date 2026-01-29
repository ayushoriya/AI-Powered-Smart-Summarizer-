package com.research.assistant;

import com.research.assistant.config.GeminiConfig;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.PropertySource;

@SpringBootApplication
@EnableConfigurationProperties(GeminiConfig.class)
@PropertySource(value = "classpath:application.properties", ignoreResourceNotFound = true)
@EnableCaching// Add this
public class ResearchAssistantApplication {

	public static void main(String[] args) {
		SpringApplication.run(ResearchAssistantApplication.class, args);
	}

//    @Bean
//    public ObjectMapper objectMapper() {
//        return new ObjectMapper();
//    }

}
