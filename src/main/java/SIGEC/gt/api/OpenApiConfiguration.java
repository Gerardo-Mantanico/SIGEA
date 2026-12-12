package SIGEC.gt.api;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.media.IntegerSchema;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfiguration {
    @Bean
    OpenAPI academicApi() {
        return new OpenAPI().info(new Info().title("API de Unidad Académica")
                .version("1.0.0").description("Registro de estudiantes, cursos e inscripciones."))
                .components(new Components().addSchemas("ApiError", new Schema<>()
                        .addProperty("timestamp", new StringSchema().format("date-time"))
                        .addProperty("status", new IntegerSchema())
                        .addProperty("code", new StringSchema())
                        .addProperty("message", new StringSchema())
                        .addProperty("path", new StringSchema())));
    }
}
