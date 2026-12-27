package eu.bylucas.family_recipes.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.junit.jupiter.api.Test;

public class TokenHasherTest {

  private final TokenHasher tokenHasher = new TokenHasher();

  private String generateString() {
    return UUID.randomUUID().toString();
  }

  @Test
  void sameInput_sameOutput() {
    String input = generateString();
    String result1 = tokenHasher.hash(input);
    String result2 = tokenHasher.hash(input);

    assertThat(result1).isEqualTo(result2);
  }

  @Test
  void inputShouldBeDifferentFromOutput() {
    String input = generateString();

    assertThat(input).isNotEqualTo(tokenHasher.hash(input));
  }

  @Test
  void outputShouldBe64Characters() {
    String input = generateString();

    assertThat(tokenHasher.hash(input)).hasSize(64);
  }
}
