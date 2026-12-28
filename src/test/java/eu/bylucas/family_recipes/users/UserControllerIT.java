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

@SpringBootTest(properties = "rate-limit.login.per-ip=1000")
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

  private ResultActions updateMyEmail(String accessToken, String currentPassword, String newEmail)
      throws Exception {
    return mockMvc.perform(
        put(BASE_USER + "/me/email")
            .header("Authorization", "Bearer " + accessToken)
            .contentType(MediaType.APPLICATION_JSON)
            .content(
                """
                {"currentPassword": "%s", "newEmail": "%s"}
                """
                    .formatted(currentPassword, newEmail)));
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

  private ResultActions deleteMyAccount(String accessToken, String currentPassword)
      throws Exception {
    return mockMvc.perform(
        delete(BASE_USER + "/me")
            .header("Authorization", "Bearer " + accessToken)
            .contentType(MediaType.APPLICATION_JSON)
            .content(
                """
                {"currentPassword": "%s"}
                """
                    .formatted(currentPassword)));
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

  @Test
  void updateMyEmail_changesEmail() throws Exception {
    String email = uniqueEmail();
    String newEmail = uniqueEmail();
    String body = registerAndLogin(email);
    String accessToken = JsonPath.read(body, "$.accessToken");

    updateMyEmail(accessToken, PASSWORD, newEmail).andExpect(status().isNoContent());

    login(newEmail, PASSWORD).andExpect(status().isOk());
    login(email, PASSWORD).andExpect(status().isUnauthorized());
  }

  @Test
  void updateMyEmail_withWrongCurrentPassword_returns401() throws Exception {
    String email = uniqueEmail();
    String newEmail = uniqueEmail();
    String body = registerAndLogin(email);
    String accessToken = JsonPath.read(body, "$.accessToken");

    updateMyEmail(accessToken, "WrongPassw0rd!", newEmail).andExpect(status().isUnauthorized());

    login(email, PASSWORD).andExpect(status().isOk());
  }

  @Test
  void updateMyEmail_revokesRefreshToken() throws Exception {
    String body = registerAndLogin(uniqueEmail());
    String newEmail = uniqueEmail();
    String accessToken = JsonPath.read(body, "$.accessToken");
    String refreshToken = JsonPath.read(body, "$.refreshToken");

    updateMyEmail(accessToken, PASSWORD, newEmail).andExpect(status().isNoContent());

    refresh(refreshToken).andExpect(status().isUnauthorized());
  }

  @Test
  void updateMyEmail_withEmailAlreadyUsed_returns409() throws Exception {
    String takenEmail = uniqueEmail();
    register(takenEmail).andExpect(status().isCreated());

    String email = uniqueEmail();
    String body = registerAndLogin(email);
    String accessToken = JsonPath.read(body, "$.accessToken");

    updateMyEmail(accessToken, PASSWORD, takenEmail).andExpect(status().isConflict());

    login(email, PASSWORD).andExpect(status().isOk());
  }

  @Test
  void deleteMyAccount_deletesUser() throws Exception {
    String email = uniqueEmail();
    String body = registerAndLogin(email);
    String accessToken = JsonPath.read(body, "$.accessToken");

    deleteMyAccount(accessToken, PASSWORD).andExpect(status().isNoContent());

    login(email, PASSWORD).andExpect(status().isUnauthorized());
    me(accessToken)
        .andExpect(status().isUnauthorized())
        .andExpect(header().string("WWW-Authenticate", containsString("revoked")));
  }

  @Test
  void deleteMyAccount_withWrongPassword_returns401() throws Exception {
    String email = uniqueEmail();
    String body = registerAndLogin(email);
    String accessToken = JsonPath.read(body, "$.accessToken");

    deleteMyAccount(accessToken, "WrongPassw0rd!").andExpect(status().isUnauthorized());

    login(email, PASSWORD).andExpect(status().isOk());
  }
}
