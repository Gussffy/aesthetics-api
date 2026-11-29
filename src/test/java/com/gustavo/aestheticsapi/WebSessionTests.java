package com.gustavo.aestheticsapi;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gustavo.aestheticsapi.domain.entity.Establishment;
import com.gustavo.aestheticsapi.domain.entity.User;
import com.gustavo.aestheticsapi.domain.enums.UserRole;
import com.gustavo.aestheticsapi.repository.EstablishmentRepository;
import com.gustavo.aestheticsapi.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class WebSessionTests {

    private static final String PASSWORD = "test-only-password";

    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper json;
    @Autowired private UserRepository users;
    @Autowired private EstablishmentRepository establishments;
    @Autowired private PasswordEncoder passwords;

    @Test
    void owner_can_restore_session_and_logout_with_csrf() throws Exception {
        User owner = createAccount("owner-web@example.test", UserRole.OWNER);
        MvcResult csrf = mvc.perform(get("/web/auth/csrf")).andExpect(status().isOk()).andReturn();
        MockHttpSession session = (MockHttpSession) csrf.getRequest().getSession(false);
        String anonymousSessionId = session.getId();
        JsonNode token = body(csrf);

        mvc.perform(post("/web/auth/session").session(session)
                        .contentType(MediaType.APPLICATION_JSON).content(credentials(owner.getEmail()))
                        .header(token.get("headerName").asText(), token.get("token").asText()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("OWNER"))
                .andExpect(jsonPath("$.token").doesNotExist());
        assertThat(session.getId()).isNotEqualTo(anonymousSessionId);

        mvc.perform(get("/web/auth/session").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.establishmentId").value(owner.getEstablishment().getId().intValue()));
        mvc.perform(get("/web/appointments/agenda").session(session)).andExpect(status().isOk());
        mvc.perform(get("/appointments/agenda").session(session)).andExpect(status().isForbidden());

        mvc.perform(post("/web/auth/logout").session(session))
                .andExpect(status().isForbidden());
        JsonNode logoutToken = body(mvc.perform(get("/web/auth/csrf").session(session))
                .andExpect(status().isOk()).andReturn());
        mvc.perform(post("/web/auth/logout").session(session)
                        .header(logoutToken.get("headerName").asText(), logoutToken.get("token").asText()))
                .andExpect(status().isNoContent());
        assertThat(session.isInvalid()).isTrue();
        mvc.perform(get("/web/auth/session")).andExpect(status().isUnauthorized());
    }

    @Test
    void client_session_cannot_read_owner_agenda() throws Exception {
        User client = createAccount("client-web@example.test", UserRole.CLIENT);
        MvcResult csrf = mvc.perform(get("/web/auth/csrf")).andExpect(status().isOk()).andReturn();
        MockHttpSession session = (MockHttpSession) csrf.getRequest().getSession(false);
        JsonNode token = body(csrf);
        mvc.perform(post("/web/auth/session").session(session)
                        .contentType(MediaType.APPLICATION_JSON).content(credentials(client.getEmail()))
                        .header(token.get("headerName").asText(), token.get("token").asText()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("CLIENT"));
        mvc.perform(get("/web/appointments/agenda").session(session)).andExpect(status().isForbidden());
    }

    @Test
    void legacy_bearer_auth_remains_independent() throws Exception {
        User owner = createAccount("owner-bearer@example.test", UserRole.OWNER);
        mvc.perform(post("/web/auth/session")
                        .contentType(MediaType.APPLICATION_JSON).content(credentials(owner.getEmail())))
                .andExpect(status().isForbidden());
        MvcResult login = mvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON).content(credentials(owner.getEmail())))
                .andExpect(status().isOk()).andReturn();
        assertThat(login.getRequest().getSession(false)).isNull();

        String authorization = "Bearer " + body(login).get("token").asText();
        mvc.perform(get("/appointments/agenda").header("Authorization", authorization)).andExpect(status().isOk());
        mvc.perform(get("/web/auth/session").header("Authorization", authorization)).andExpect(status().isUnauthorized());
    }

    private User createAccount(String email, UserRole role) {
        User account = new User();
        account.setName("Conta de teste");
        account.setEmail(email);
        account.setPassword(passwords.encode(PASSWORD));
        account.setRole(role);
        account.setFirstAccess(false);
        if (role == UserRole.OWNER) {
            Establishment establishment = new Establishment();
            establishment.setName(email);
            establishment.setSlug(email);
            establishment.setOwnerEmail(email);
            account.setEstablishment(establishments.save(establishment));
        }
        return users.save(account);
    }

    private String credentials(String email) throws Exception {
        return json.writeValueAsString(Map.of("email", email, "password", PASSWORD));
    }

    private JsonNode body(MvcResult result) throws Exception {
        return json.readTree(result.getResponse().getContentAsString());
    }
}
