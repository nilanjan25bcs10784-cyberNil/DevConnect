package com.devconnect.DevConnect.controller;

import com.devconnect.DevConnect.dto.developer.DeveloperResponse;
import com.devconnect.DevConnect.service.DeveloperService;
import com.devconnect.DevConnect.service.DuplicateResourceException;
import com.devconnect.DevConnect.service.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class DeveloperControllerTest {

    @Mock
    private DeveloperService developerService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new DeveloperController(developerService)).build();
    }

    @Test
    void createAndRetrieveDeveloperEndpoints() throws Exception {
        DeveloperResponse resp = new DeveloperResponse();
        resp.setId(1L);
        resp.setName("Alice");
        resp.setEmail("alice@example.com");
        resp.setPhoneNumber("9990001111");
        resp.setBio("Java dev");
        resp.setSkills(List.of("Java"));

        when(developerService.createDeveloper(any())).thenReturn(resp);
        when(developerService.getDeveloperById(1L)).thenReturn(Optional.of(resp));
        when(developerService.getDeveloperById(99L)).thenReturn(Optional.empty());
        when(developerService.getDevelopersBySkill("Java")).thenReturn(List.of(resp));

        mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Alice",
                                  "phoneNumber": "9990001111",
                                  "email": "alice@example.com",
                                  "bio": "Java dev",
                                  "skills": ["Java"]
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Alice"));

        mockMvc.perform(get("/api/v1/developers/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("alice@example.com"));

        mockMvc.perform(get("/api/v1/developers/99"))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/v1/developers/search").param("skill", "Java"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1));
    }

    @Test
    void conflictAndNotFoundStatusesOnMutations() throws Exception {
        when(developerService.createDeveloper(any()))
                .thenThrow(new DuplicateResourceException("Duplicate email"));
        when(developerService.replaceDeveloper(eq(99L), any()))
                .thenThrow(new ResourceNotFoundException("Not found"));

        mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Alice",
                                  "phoneNumber": "999",
                                  "email": "alice@example.com",
                                  "bio": "Bio"
                                }
                                """))
                .andExpect(status().isConflict());

        mockMvc.perform(put("/api/v1/developers/99")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Alice",
                                  "phoneNumber": "999",
                                  "email": "alice@example.com",
                                  "bio": "Bio"
                                }
                                """))
                .andExpect(status().isNotFound());
    }
}
