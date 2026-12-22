package eu.bylucas.family_recipes;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class FamilyRecipesApplication {

  public static void main(String[] args) {
    SpringApplication.run(FamilyRecipesApplication.class, args);
  }
}
