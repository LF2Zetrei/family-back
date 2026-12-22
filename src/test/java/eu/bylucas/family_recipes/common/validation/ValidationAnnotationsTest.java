package eu.bylucas.family_recipes.common.validation;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

public class ValidationAnnotationsTest {
  private static final Validator validator =
      Validation.buildDefaultValidatorFactory().getValidator();

  record PasswordHolder(@ValidPassword String value) {}

  record NameHolder(@ValidName String name) {}

  record EmailHolder(@ValidEmail String email) {}

  @ParameterizedTest
  @ValueSource(strings = {"Passw0rd!", "abcdefg1@", "Zz9#Zz9#Zz9#"})
  void validPassword_accepts(String password) {
    assertThat(validator.validate(new PasswordHolder(password))).isEmpty();
  }

  @ParameterizedTest
  @ValueSource(strings = {"short1!", "NoDigit!!", "NoSpecial123", "12345678!"})
  void validPassword_rejects(String password) {
    assertThat(validator.validate(new PasswordHolder(password))).isNotEmpty();
  }

  @ParameterizedTest
  @ValueSource(strings = {"Lucas", "Jean-Pierre", "O'Connor", "Marie Anne", "Hélène", "Zoé"})
  void validName_accepts(String name) {
    assertThat(validator.validate(new NameHolder(name))).isEmpty();
  }

  @ParameterizedTest
  @ValueSource(strings = {"L", "Lucas3", "-Lucas", "Lucas ", "Jean  Pierre", "        "})
  void validName_rejects(String name) {
    assertThat(validator.validate(new NameHolder(name))).isNotEmpty();
  }

  @ParameterizedTest
  @NullSource
  void validName_accepts_null(String name) {
    assertThat(validator.validate(new NameHolder(name))).isEmpty();
  }

  @ParameterizedTest
  @ValueSource(strings = {"test@example.com", "lucas@gmail.com", "service@outlook.com"})
  void validEmail_accepts(String email) {
    assertThat(validator.validate(new EmailHolder(email))).isEmpty();
  }

  @ParameterizedTest
  @ValueSource(strings = {"abc", "@example.com", ""})
  void validEmail_rejects(String email) {
    assertThat(validator.validate(new EmailHolder(email))).isNotEmpty();
  }

  @Test
  void validEmail_rejectsTooLong() {
    String email = "a".repeat(250) + "@example.com";
    assertThat(validator.validate(new EmailHolder(email))).isNotEmpty();
  }
}
