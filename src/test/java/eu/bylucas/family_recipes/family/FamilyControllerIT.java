package eu.bylucas.family_recipes.family;

import static org.hamcrest.Matchers.matchesPattern;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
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
public class FamilyControllerIT {
  @Autowired private MockMvc mockMvc;

  private static final String BASE_AUTH = "/api/v1/auth";
  private static final String BASE_FAMILY = "/api/v1/families";
  private static final String PASSWORD = "Passw0rd!";
  private static final String FAMILY_NAME = "Martin";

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

  private ResultActions createFamily(String accessToken, String name) throws Exception {
    return mockMvc.perform(
        post(BASE_FAMILY)
            .header("Authorization", "Bearer " + accessToken)
            .contentType(MediaType.APPLICATION_JSON)
            .content(
                """
                {"name" : "%s"}
                """
                    .formatted(name)));
  }

  @Test
  void createFamily_returns201() throws Exception {
    String email = uniqueEmail();
    String body = registerAndLogin(email);
    String accessToken = JsonPath.read(body, "$.accessToken");

    createFamily(accessToken, FAMILY_NAME)
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.name").value(FAMILY_NAME))
        .andExpect(jsonPath("$.joinCode").value(matchesPattern("^[A-HJ-NP-Z2-9]{8}$")));
  }

  @Test
  void createFamily_withSameName_returns201() throws Exception {
    String email = uniqueEmail();
    String body = registerAndLogin(email);
    String accessToken = JsonPath.read(body, "$.accessToken");

    String firstBody =
        createFamily(accessToken, FAMILY_NAME)
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.name").value(FAMILY_NAME))
            .andExpect(jsonPath("$.joinCode").value(matchesPattern("^[A-HJ-NP-Z2-9]{8}$")))
            .andReturn()
            .getResponse()
            .getContentAsString();

    String secondBody =
        createFamily(accessToken, FAMILY_NAME)
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.name").value(FAMILY_NAME))
            .andExpect(jsonPath("$.joinCode").value(matchesPattern("^[A-HJ-NP-Z2-9]{8}$")))
            .andReturn()
            .getResponse()
            .getContentAsString();

    String firstCode = JsonPath.read(firstBody, "$.joinCode");
    String secondCode = JsonPath.read(secondBody, "$.joinCode");

    assertNotEquals(firstCode, secondCode);
  }

  @Test
  void createFamily_withEmptyName_returnsBadRequest() throws Exception {
    String email = uniqueEmail();
    String body = registerAndLogin(email);
    String accessToken = JsonPath.read(body, "$.accessToken");

    createFamily(accessToken, "").andExpect(status().isBadRequest());
  }

  @Test
  void createFamily_withoutToken_returnsUnauthorized() throws Exception {
    mockMvc
        .perform(
            post(BASE_FAMILY)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {"name" : "%s"}
                    """
                        .formatted(FAMILY_NAME)))
        .andExpect(status().isUnauthorized());
  }
}
