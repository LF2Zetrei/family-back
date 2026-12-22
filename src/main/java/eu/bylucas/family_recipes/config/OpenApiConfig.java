package eu.bylucas.family_recipes.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

  private static final String BEARER_SCHEME = "bearerAuth";

  @Bean
  public OpenAPI familyRecipesOpenApi() {
    return new OpenAPI()
        .info(
            new Info()
                .title("Family Recipes API")
                .description("API du back-end Family Recipes")
                .version("v1"))
        // Declares the JWT scheme: Swagger UI shows an "Authorize" button
        // where you paste the access token.
        .components(
            new Components()
                .addSecuritySchemes(
                    BEARER_SCHEME,
                    new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")))
        // Applies it to every endpoint by default.
        .addSecurityItem(new SecurityRequirement().addList(BEARER_SCHEME));
  }
}
