package eu.bylucas.family_recipes.authentication;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.jayway.jsonpath.JsonPath;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest(properties = "rate-limit.login.per-ip=1000")
@AutoConfigureMockMvc
public class AuthControllerIT {
  @Autowired private MockMvc mockMvc;

  private static final String BASE = "/api/v1/auth";
  private static final String PASSWORD = "Passw0rd!";

  private String uniqueEmail() {
    return "test" + UUID.randomUUID() + "@example.com";
  }

  private ResultActions register(String email) throws Exception {
    return mockMvc.perform(
        post(BASE + "/register")
            .contentType(MediaType.APPLICATION_JSON)
            .content(
                """
                {"name": "Test", "email": "%s", "password": "%s"}
                """
                    .formatted(email, PASSWORD)));
  }

  private ResultActions login(String email, String password) throws Exception {
    return mockMvc.perform(
        post(BASE + "/login")
            .contentType(MediaType.APPLICATION_JSON)
            .content(
                """
                {"email": "%s", "password": "%s"}
                """
                    .formatted(email, password)));
  }

  private ResultActions refresh(String refreshToken) throws Exception {
    return mockMvc.perform(
        post(BASE + "/refresh")
            .contentType(MediaType.APPLICATION_JSON)
            .content(
                """
                {"refreshToken" : "%s"}
                """
                    .formatted(refreshToken)));
  }

  // Registers a new user, logs in and returns the JSON body of the login response.
  private String registerAndLogin(String email) throws Exception {
    register(email).andExpect(status().isCreated());

    return login(email, PASSWORD)
        .andExpect(status().isOk())
        .andReturn()
        .getResponse()
        .getContentAsString();
  }

  private ResultActions logout(String accessToken) throws Exception {
    return mockMvc.perform(post(BASE + "/logout").header("Authorization", "Bearer " + accessToken));
  }

  @Test
  void register_returns201() throws Exception {
    register(uniqueEmail())
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.message").value("User registered successfully"));
  }

  @Test
  void register_withExistingEmail_returns409() throws Exception {
    String email = uniqueEmail();
    register(email).andExpect(status().isCreated());

    register(email)
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.detail").value("Email already used"));
  }

  @Test
  void register_withInvalidEmail_returns400() throws Exception {
    register("abc")
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.detail").value("Validation failed"))
        .andExpect(jsonPath("$.errors.email").exists());
  }

  @Test
  void login_withBrokenJson_returns400() throws Exception {
    mockMvc
        .perform(
            post(BASE + "/login").contentType(MediaType.APPLICATION_JSON).content("{\"email\":"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.detail").value("Malformed JSON request"));
  }

  @Test
  void login_withWrongPassword_returns401() throws Exception {
    String email = uniqueEmail();
    register(email).andExpect(status().isCreated());

    login(email, "Wr0ngPass!")
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.detail").value("Invalid credentials"));
  }

  @Test
  void login_returns200() throws Exception {
    String email = uniqueEmail();
    register(email).andExpect(status().isCreated());

    login(email, PASSWORD)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.accessToken").exists())
        .andExpect(jsonPath("$.refreshToken").exists())
        .andExpect(jsonPath("$.tokenType").value("Bearer"))
        .andExpect(jsonPath("$.email").value(email));
  }

  @Test
  void refresh_returns200() throws Exception {
    String body = registerAndLogin(uniqueEmail());
    String refreshToken = JsonPath.read(body, "$.refreshToken");

    refresh(refreshToken)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.accessToken").exists())
        .andExpect(jsonPath("$.refreshToken").value(not(refreshToken)));
  }

  @Test
  void refresh_withOldToken_returns401() throws Exception {
    String body = registerAndLogin(uniqueEmail());
    String refreshToken = JsonPath.read(body, "$.refreshToken");
    refresh(refreshToken).andExpect(status().isOk());

    refresh(refreshToken)
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.detail").value("Invalid or expired refresh token"));
  }

  @Test
  void logout_withoutToken_returns401() throws Exception {
    mockMvc.perform(post(BASE + "/logout")).andExpect(status().isUnauthorized());
  }

  @Test
  void logout_withInvalidToken_returns401() throws Exception {
    logout("not-a-jwt").andExpect(status().isUnauthorized());
  }

  @Test
  void logout_returns200() throws Exception {
    String body = registerAndLogin(uniqueEmail());
    String accessToken = JsonPath.read(body, "$.accessToken");

    logout(accessToken).andExpect(status().isOk()).andExpect(jsonPath("$.message").exists());
  }

  @Test
  void logout_withRevokedToken_returns401() throws Exception {
    String body = registerAndLogin(uniqueEmail());
    String accessToken = JsonPath.read(body, "$.accessToken");
    logout(accessToken).andExpect(status().isOk());

    logout(accessToken)
        .andExpect(status().isUnauthorized())
        .andExpect(header().string("WWW-Authenticate", containsString("revoked")));
  }

  @Test
  void login_tooManyAttempts_returns429() throws Exception {
    String email = uniqueEmail();
    register(email).andExpect(status().isCreated());
    String wrongPassword = "Passw0rdButFalse!";

    for (int i = 0; i < 5; i++) {
      login(email, wrongPassword).andExpect(status().isUnauthorized());
    }

    login(email, PASSWORD)
        .andExpect(status().isTooManyRequests())
        .andExpect(header().exists("Retry-After"));
    login(email.toUpperCase(), PASSWORD)
        .andExpect(status().isTooManyRequests())
        .andExpect(header().exists("Retry-After"));
  }
}
