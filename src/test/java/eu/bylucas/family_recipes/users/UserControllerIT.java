package eu.bylucas.family_recipes.users;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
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

@SpringBootTest
@AutoConfigureMockMvc
public class UserControllerIT {
  @Autowired private MockMvc mockMvc;

  private static final String BASE_AUTH = "/api/v1/auth";
  private static final String BASE_USER = "/api/v1/users";
  private static final String PASSWORD = "Passw0rd!";
  private static final String NEW_PASSWORD = "NewPassw0rd!";

  private String uniqueEmail() {
    return "test" + UUID.randomUUID() + "@example.com";
  }

  private ResultActions register(String email) throws Exception {
    return mockMvc.perform(
        post(BASE_AUTH + "/register")
            .contentType(MediaType.APPLICATION_JSON)
            .content(
                """
                {"name": "Test", "email": "%s", "password": "%s"}
                """
                    .formatted(email, PASSWORD)));
  }

  private ResultActions login(String email, String password) throws Exception {
    return mockMvc.perform(
        post(BASE_AUTH + "/login")
            .contentType(MediaType.APPLICATION_JSON)
            .content(
                """
                {"email": "%s", "password": "%s"}
                """
                    .formatted(email, password)));
  }

  private String registerAndLogin(String email) throws Exception {
    register(email).andExpect(status().isCreated());

    return login(email, PASSWORD)
        .andExpect(status().isOk())
        .andReturn()
        .getResponse()
        .getContentAsString();
  }

  private ResultActions logout(String accessToken) throws Exception {
    return mockMvc.perform(
        post(BASE_AUTH + "/logout").header("Authorization", "Bearer " + accessToken));
  }

  private ResultActions updateMe(String accessToken, String json) throws Exception {
    return mockMvc.perform(
        patch(BASE_USER + "/me")
            .header("Authorization", "Bearer " + accessToken)
            .contentType(MediaType.APPLICATION_JSON)
            .content(json));
  }

  private ResultActions updateMyPassword(
      String accessToken, String currentPassword, String newPassword) throws Exception {
    return mockMvc.perform(
        put(BASE_USER + "/me/password")
            .header("Authorization", "Bearer " + accessToken)
            .contentType(MediaType.APPLICATION_JSON)
            .content(
                """
                {"currentPassword": "%s", "newPassword": "%s"}
                """
                    .formatted(currentPassword, newPassword)));
  }

  private ResultActions refresh(String refreshToken) throws Exception {
    return mockMvc.perform(
        post(BASE_AUTH + "/refresh")
            .contentType(MediaType.APPLICATION_JSON)
            .content(
                """
                {"refreshToken": "%s"}
                """
                    .formatted(refreshToken)));
  }

  private ResultActions me(String accessToken) throws Exception {
    return mockMvc.perform(get(BASE_USER + "/me").header("Authorization", "Bearer " + accessToken));
  }

  @Test
  void me_returnsCurrentUser() throws Exception {
    String email = uniqueEmail();
    String body = registerAndLogin(email);
    String accessToken = JsonPath.read(body, "$.accessToken");

    me(accessToken)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.email").value(email))
        .andExpect(jsonPath("$.name").value("Test"));
  }

  @Test
  void me_withRevokedToken_returns401() throws Exception {
    String body = registerAndLogin(uniqueEmail());
    String accessToken = JsonPath.read(body, "$.accessToken");
    logout(accessToken).andExpect(status().isOk());

    me(accessToken)
        .andExpect(status().isUnauthorized())
        .andExpect(header().string("WWW-Authenticate", containsString("revoked")));
  }

  @Test
  void updateMe_changesName() throws Exception {
    String email = uniqueEmail();
    String body = registerAndLogin(email);
    String accessToken = JsonPath.read(body, "$.accessToken");

    updateMe(
            accessToken,
            """
            {"name": "Nouveau"}
            """)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.name").value("Nouveau"))
        .andExpect(jsonPath("$.email").value(email));
  }

  @Test
  void updateMyPassword_changesPassword() throws Exception {
    String email = uniqueEmail();
    String body = registerAndLogin(email);
    String accessToken = JsonPath.read(body, "$.accessToken");

    updateMyPassword(accessToken, PASSWORD, NEW_PASSWORD).andExpect(status().isNoContent());

    login(email, PASSWORD).andExpect(status().isUnauthorized());
    login(email, NEW_PASSWORD).andExpect(status().isOk());
  }

  @Test
  void updateMyPassword_withWrongCurrentPassword_returns401() throws Exception {
    String email = uniqueEmail();
    String body = registerAndLogin(email);
    String accessToken = JsonPath.read(body, "$.accessToken");

    updateMyPassword(accessToken, "WrongPassw0rd!", NEW_PASSWORD)
        .andExpect(status().isUnauthorized());

    login(email, PASSWORD).andExpect(status().isOk());
  }

  @Test
  void updateMyPassword_revokesRefreshToken() throws Exception {
    String body = registerAndLogin(uniqueEmail());
    String accessToken = JsonPath.read(body, "$.accessToken");
    String refreshToken = JsonPath.read(body, "$.refreshToken");

    updateMyPassword(accessToken, PASSWORD, NEW_PASSWORD).andExpect(status().isNoContent());

    refresh(refreshToken).andExpect(status().isUnauthorized());
  }
}
