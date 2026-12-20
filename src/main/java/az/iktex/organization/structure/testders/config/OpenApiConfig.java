package az.iktex.organization.structure.testders.config;

import az.iktex.organization.structure.testders.enums.ErrorCode;
import az.iktex.organization.structure.testders.response.ErrorResponse;
import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.parameters.Parameter;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    private static final String SECURITY_SCHEME_NAME = "bearerAuth";

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("School Management API")
                        .version("1.0")
                        .description(buildDescriptionWithErrorCodes()))
                // Swagger UI-də "Authorize" düyməsi üçün JWT Bearer sxemi əlavə edilir
                .components(new Components().addSecuritySchemes(
                        SECURITY_SCHEME_NAME,
                        new SecurityScheme()
                                .name(SECURITY_SCHEME_NAME)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                ))
                // Qlobal təhlükəsizlik tələbi; @SecurityRequirements() olan endpoint-lərdə avtomatik keçilir
                .addSecurityItem(new SecurityRequirement().addList(SECURITY_SCHEME_NAME));
    }

    @Bean
    public OpenApiCustomizer globalOpenApiCustomizer() {
        return openApi -> {
            // ErrorResponse sxemini əl ilə əlavə edirik, çünki heç bir controller-in return tipi deyil
            ModelConverters.getInstance()
                    .read(ErrorResponse.class)
                    .forEach(openApi.getComponents()::addSchemas);

            if (openApi.getPaths() == null) {
                return;
            }

            Schema<?> errorRef = new Schema<>().$ref("#/components/schemas/ErrorResponse");
            Content errorContent = new Content()
                    .addMediaType("application/json", new MediaType().schema(errorRef));

            openApi.getPaths().values().forEach(pathItem ->
                    pathItem.readOperations().forEach(operation -> {
                        // Bütün endpoint-lərə Accept-Language və X-Trace-Id header parametrləri əlavə edilir
                        operation.addParametersItem(new Parameter()
                                .in("header")
                                .name("Accept-Language")
                                .description("Dil seçimi: az, eng, rus")
                                .required(false)
                                .schema(new Schema<String>().type("string")._default("az")));

                        operation.addParametersItem(new Parameter()
                                .in("header")
                                .name("X-Trace-Id")
                                .description("Sorğunun unikal izləmə ID-si (8-64 simvol: hərf, rəqəm, tire)")
                                .required(false)
                                .schema(new Schema<String>().type("string")));

                        // Bütün endpoint-lərə vahid 400, 401, 403, 404, 409, 500 xəta cavabları əlavə edilir
                        ApiResponses responses = operation.getResponses();
                        responses.putIfAbsent("400", new ApiResponse().description("Yanlış sorğu / Validasiya xətası").content(errorContent));
                        responses.putIfAbsent("401", new ApiResponse().description("Autentifikasiya tələb olunur / Token etibarsızdır").content(errorContent));
                        responses.putIfAbsent("403", new ApiResponse().description("İcazə verilmir (Giriş qadağandır)").content(errorContent));
                        responses.putIfAbsent("404", new ApiResponse().description("Resurs tapılmadı").content(errorContent));
                        responses.putIfAbsent("409", new ApiResponse().description("Konflikt (artıq mövcuddur və ya məhdudiyyət pozulub)").content(errorContent));
                        responses.putIfAbsent("500", new ApiResponse().description("Daxili server xətası").content(errorContent));
                    })
            );
        };
    }

    // Bonus: ErrorCode enum-undan avtomatik qurulan xəta kodları cədvəli
    private String buildDescriptionWithErrorCodes() {
        StringBuilder sb = new StringBuilder();
        sb.append("School Management API sənədləşməsi (Spring Security, JWT, Blacklist, AOP, Trace ID, i18n, Global Exception Handling).\n\n");
        sb.append("### Xəta kodları\n\n");
        sb.append("| Kod | HTTP | Açar |\n");
        sb.append("|---|---|---|\n");
        for (ErrorCode ec : ErrorCode.values()) {
            sb.append("| `").append(ec.getCode()).append("` | ")
                    .append(ec.getStatus().value()).append(" | `")
                    .append(ec.getMessageKey()).append("` |\n");
        }
        return sb.toString();
    }
}