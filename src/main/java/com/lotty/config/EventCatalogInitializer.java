package com.lotty.config;

import com.lotty.dto.EventTypeCreateRequest;
import com.lotty.service.EventTypeService;
import java.util.Collections;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@Slf4j
public class EventCatalogInitializer {
    @Bean
    public ApplicationRunner initEventTypes(EventTypeService eventTypeService) {
        return args -> {
            try {
                if (!eventTypeService.exists("exposure")) {
                    log.info("Инициализация стандартного события: exposure");
                    EventTypeCreateRequest req = new EventTypeCreateRequest();
                    req.setKey("exposure");
                    req.setName("Экспозиция (Показ)");
                    req.setDescription(
                            "Факт показа варианта пользователю. Критично для атрибуции.");
                    req.setActive(true);
                    req.setRequiresExposure(false);
                    req.setFieldSchema(Collections.emptyMap());

                    eventTypeService.create(req);
                }
            } catch (Exception e) {
                log.error("Ошибка инициализации каталога событий", e);
            }
        };
    }
}
