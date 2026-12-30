package com.example.question_service.api;

import com.example.question_service.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class ApiSecurityTest extends IntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void publicCatalogDoesNotRequireToken() throws Exception {
        mockMvc.perform(get("/api/v1/companies"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/search").param("query", "spring"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/text-corrections").param("text", "кубер"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/stats/questions").param("from", "2026-01-01").param("to", "2026-01-31"))
                .andExpect(status().isOk());
    }

    @Test
    void missingQuestionIsNotFound() throws Exception {
        mockMvc.perform(get("/api/v1/questions/{id}", UUID.randomUUID()))
                .andExpect(status().isNotFound());
    }

    @Test
    void moderationRequiresModerator() throws Exception {
        mockMvc.perform(post("/api/v1/moderation/submissions/{id}/approve", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/v1/moderation/submissions/{id}/approve", UUID.randomUUID())
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_USER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void questionCatalogAdminRequiresModerator() throws Exception {
        mockMvc.perform(get("/api/v1/moderation/questions"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(patch("/api/v1/moderation/questions/{id}", UUID.randomUUID())
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_USER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"canonicalText\":\"Что такое HashMap?\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/v1/moderation/questions/{id}", UUID.randomUUID())
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/moderation/questions/delete")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_MODERATOR")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"questionIds\":[\"" + UUID.randomUUID() + "\"]}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void blankQuestionIsRejected() throws Exception {
        mockMvc.perform(post("/api/v1/submissions")
                        .with(jwt().jwt(token -> token.subject("user-1")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"proposedCompanyName":"Acme","interviewDate":"2026-10-15","track":"BACKEND","grade":"MIDDLE","technologies":["Java"],"questions":[" "]}
                                """))
                .andExpect(status().isBadRequest());
    }
}
