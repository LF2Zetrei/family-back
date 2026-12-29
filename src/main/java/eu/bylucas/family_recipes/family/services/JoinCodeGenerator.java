package eu.bylucas.family_recipes.family.services;

import java.security.SecureRandom;
import org.springframework.stereotype.Component;

@Component
public class JoinCodeGenerator {

  private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
  private static final SecureRandom secureRandom = new SecureRandom();

  public String generate() {
    StringBuilder result = new StringBuilder();
    for (int i = 0; i < 8; i++) {
      int position = secureRandom.nextInt(ALPHABET.length());
      result.append(ALPHABET.charAt(position));
    }
    return result.toString();
  }
}
