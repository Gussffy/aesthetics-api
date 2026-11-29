package com.gustavo.aestheticsapi;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gustavo.aestheticsapi.domain.entity.User;
import com.gustavo.aestheticsapi.domain.enums.UserRole;
import com.gustavo.aestheticsapi.repository.PaymentRepository;
import com.gustavo.aestheticsapi.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class BookingJourneyTests {
    private static final String ADMIN = "admin-journey@example.test";
    private static final String OWNER = "owner-journey@example.test";
    private static final String CLIENT = "client-journey@example.test";
    private static final String OTHER = "other-journey@example.test";
    private static final String PASSWORD = "test-only-password";

    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper json;
    @Autowired private UserRepository users;
    @Autowired private PaymentRepository payments;

    @Test
    void admin_owner_and_client_complete_the_booking_journey() throws Exception {
        var admin = new User();
        admin.setEmail(ADMIN);
        admin.setName("Admin Teste");
        admin.setPassword("unused-by-mock-authentication");
        admin.setRole(UserRole.SUPER_ADMIN);
        admin.setFirstAccess(false);
        users.save(admin);

        var invitation = body(mvc.perform(post("/web/admin/establishments")
                .with(user(ADMIN).roles("SUPER_ADMIN")).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(toJson(Map.of("name", "Estúdio Teste", "slug", "estudio-jornada",
                        "ownerName", "Dono Teste", "ownerEmail", OWNER))))
                .andExpect(status().isCreated()).andReturn());
        String token = invitation.get("token").asText();
        assertThat(users.findByEmail(OWNER).orElseThrow().getOwnerInviteHash()).isNotEqualTo(token);
        var activation = toJson(Map.of("token", token, "password", PASSWORD));
        mvc.perform(post("/web/auth/activate").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(activation))
                .andExpect(status().isNoContent());
        mvc.perform(post("/web/auth/activate").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(activation))
                .andExpect(status().isBadRequest());

        long branch = body(mvc.perform(post("/web/owner/branches").with(user(OWNER).roles("OWNER"))
                .with(csrf()).contentType(MediaType.APPLICATION_JSON).content(toJson(Map.of(
                        "name", "Unidade Teste", "address", "Rua Teste", "active", true,
                        "workingDays", 127, "opensAt", "09:00", "closesAt", "17:00"))))
                .andExpect(status().isCreated()).andReturn()).get("id").asLong();
        long service = body(mvc.perform(post("/web/owner/services").with(user(OWNER).roles("OWNER"))
                .with(csrf()).contentType(MediaType.APPLICATION_JSON).content(toJson(Map.of(
                        "name", "Massagem Teste", "category", "Bem-estar", "price", 120,
                        "durationMinutes", 45, "active", true))))
                .andExpect(status().isCreated()).andReturn()).get("id").asLong();
        mvc.perform(put("/web/owner/branches/{branch}/services/{service}", branch, service)
                .with(user(OWNER).roles("OWNER")).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(toJson(Map.of("active", true)))).andExpect(status().isOk());

        register(CLIENT);
        register(OTHER);
        String day = LocalDate.now(ZoneId.of("America/Bahia")).plusDays(1).toString();
        mvc.perform(get("/web/public/establishments/estudio-jornada/slots")
                .param("branchId", Long.toString(branch)).param("serviceId", Long.toString(service)).param("day", day))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0]").value(day + "T09:00:00"));
        String payload = reservation(branch, service, day + "T09:00:00");
        long appointment = body(mvc.perform(post("/web/appointments").with(user(CLIENT).roles("CLIENT"))
                        .with(csrf()).contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("PENDING"))
                .andReturn()).get("id").asLong();
        assertThat(payments.findByAppointmentId(appointment)).isEmpty();
        mvc.perform(post("/web/appointments").with(user(CLIENT).roles("CLIENT"))
                .with(csrf()).contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.id").value(appointment));
        mvc.perform(post("/web/appointments").with(user(OTHER).roles("CLIENT")).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(reservation(branch, service, day + "T09:30:00")))
                .andExpect(status().isConflict());
        mvc.perform(get("/web/appointments/mine").with(user(OTHER).roles("CLIENT")))
                .andExpect(status().isOk()).andExpect(content().json("[]"));
        mvc.perform(patch("/web/appointments/{id}/status", appointment).with(user(OTHER).roles("CLIENT"))
                .with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"CANCELLED\"}"))
                .andExpect(status().isNotFound());

        mvc.perform(patch("/web/appointments/{id}/status", appointment).with(user(OWNER).roles("OWNER"))
                .with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"CONFIRMED\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CONFIRMED"));
        mvc.perform(patch("/web/appointments/{id}/reschedule", appointment).with(user(CLIENT).roles("CLIENT"))
                .with(csrf()).contentType(MediaType.APPLICATION_JSON).content(toJson(Map.of("scheduledAt", day + "T10:00:00"))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PENDING"));
        mvc.perform(get("/web/appointments/agenda").with(user(OWNER).roles("OWNER")))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].scheduledAt").value(day + "T10:00:00"));
        mvc.perform(patch("/web/appointments/{id}/status", appointment).with(user(CLIENT).roles("CLIENT"))
                .with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"CANCELLED\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    private void register(String email) throws Exception {
        mvc.perform(post("/web/auth/register").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(toJson(Map.of("name", "Cliente Teste", "email", email, "password", PASSWORD))))
                .andExpect(status().isCreated());
    }

    private String reservation(long branch, long service, String time) throws Exception {
        return toJson(Map.of("branchId", branch, "serviceId", service, "scheduledAt", time, "requestKey", UUID.randomUUID()));
    }

    private String toJson(Object value) throws Exception { return json.writeValueAsString(value); }

    private JsonNode body(MvcResult result) throws Exception { return json.readTree(result.getResponse().getContentAsString()); }
}
