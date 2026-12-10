package br.com.luisfillipe.pedidos;
import org.junit.jupiter.api.Test;import org.springframework.beans.factory.annotation.Autowired;import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;import org.springframework.boot.test.context.SpringBootTest;import org.springframework.http.MediaType;import org.springframework.test.context.ActiveProfiles;import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
@SpringBootTest @AutoConfigureMockMvc @ActiveProfiles("test") class SecurityIntegrationTest {
 @Autowired MockMvc mvc;
 @Test void protectsResourcesAndEnforcesOperatorPermissions() throws Exception {
  mvc.perform(get("/api/products")).andExpect(status().isUnauthorized());
  String token=mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"operator@example.com\",\"password\":\"StrongPass123!\"}")).andExpect(status().isCreated()).andExpect(jsonPath("$.accessToken").isNotEmpty()).andReturn().getResponse().getContentAsString();
  String accessToken=com.fasterxml.jackson.databind.json.JsonMapper.builder().build().readTree(token).get("accessToken").asText();
  mvc.perform(get("/api/customers").header("Authorization","Bearer "+accessToken)).andExpect(status().isOk());
  mvc.perform(get("/api/products").header("Authorization","Bearer "+accessToken)).andExpect(status().isOk()).andExpect(jsonPath("$.content").isArray());
  mvc.perform(post("/api/products").header("Authorization","Bearer "+accessToken).contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Mouse\",\"price\":10.00,\"stock\":3}")).andExpect(status().isForbidden());
 }
 @Test void rejectsDuplicateRegistrationAndInvalidLogin() throws Exception {
  mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"duplicate@example.com\",\"password\":\"StrongPass123!\"}")).andExpect(status().isCreated());
  mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"duplicate@example.com\",\"password\":\"StrongPass123!\"}")).andExpect(status().isConflict());
  mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"duplicate@example.com\",\"password\":\"wrong-password\"}")).andExpect(status().isUnauthorized());
 }
}
