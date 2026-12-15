package com.devconnect.DevConnect;

import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.ProjectRepository;
import com.devconnect.DevConnect.repository.SkillRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
class DevConnectIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private DeveloperRepository developerRepository;

    @Autowired
    private SkillRepository skillRepository;

    private MockMvc mockMvc;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
        projectRepository.deleteAll();
        developerRepository.deleteAll();
        skillRepository.deleteAll();
    }

    @Test
    void fullEndToEndDeveloperAndProjectWorkflow() throws Exception {
        // 1. Create two developers
        MvcResult dev1Res = mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Alice Sharma",
                                  "phoneNumber": "9999900001",
                                  "email": "alice@example.com",
                                  "bio": "Backend Java developer",
                                  "city": "Bengaluru",
                                  "skills": ["Java", "Spring Boot"],
                                  "yearsOfExperience": 3.5,
                                  "githubUrl": "https://github.com/alice",
                                  "linkedInUrl": "https://linkedin.com/in/alice"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.skills", containsInAnyOrder("Java", "Spring Boot")))
                .andReturn();

        long dev1Id = objectMapper.readTree(dev1Res.getResponse().getContentAsString()).get("id").asLong();

        MvcResult dev2Res = mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Bob Verma",
                                  "phoneNumber": "9999900002",
                                  "email": "bob@example.com",
                                  "bio": "Frontend developer",
                                  "city": "Pune",
                                  "skills": ["React", "TypeScript"],
                                  "yearsOfExperience": 2.0
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();

        long dev2Id = objectMapper.readTree(dev2Res.getResponse().getContentAsString()).get("id").asLong();

        // 2. Duplicate developer returns 409 Conflict
        mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Alice Clone",
                                  "phoneNumber": "9999900001",
                                  "email": "alice@example.com",
                                  "bio": "Duplicate"
                                }
                                """))
                .andExpect(status().isConflict());

        // 3. List, get by ID, unknown ID -> 404, skill search matching & non-matching
        mockMvc.perform(get("/api/v1/developers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));

        mockMvc.perform(get("/api/v1/developers/{id}", dev1Id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Alice Sharma"));

        mockMvc.perform(get("/api/v1/developers/999999"))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/v1/developers/search").param("skill", "java"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(dev1Id));

        mockMvc.perform(get("/api/v1/developers/search").param("skill", "Cobol"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        // 4. PUT full update and PATCH partial update on developer
        mockMvc.perform(put("/api/v1/developers/{id}", dev1Id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Alice Updated",
                                  "phoneNumber": "9999900001",
                                  "email": "alice@example.com",
                                  "bio": "Senior Java dev",
                                  "city": "Hyderabad",
                                  "skills": ["Java", "Docker"],
                                  "yearsOfExperience": 4.0,
                                  "githubUrl": "https://github.com/alice-dev",
                                  "linkedInUrl": null
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Alice Updated"))
                .andExpect(jsonPath("$.linkedInUrl").value(nullValue()));

        mockMvc.perform(patch("/api/v1/developers/{id}", dev1Id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "city": "Mumbai",
                                  "bio": null
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.city").value("Mumbai"))
                .andExpect(jsonPath("$.bio").value("Senior Java dev"))
                .andExpect(jsonPath("$.name").value("Alice Updated"));

        // 5. Create project with owner + member
        String createProjectBody = """
                {
                  "projectTitle": "DevConnect Platform",
                  "projectDescription": "Developer collaboration backend",
                  "ownerId": %d,
                  "skills": ["REST", "Microservices"],
                  "techStack": ["Java", "PostgreSQL"],
                  "gitHubUrl": "https://github.com/alice/devconnect",
                  "members": [
                    { "developerId": %d, "role": "MEMBER" }
                  ]
                }
                """.formatted(dev1Id, dev2Id);

        MvcResult projRes = mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createProjectBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.projectId").isNumber())
                .andExpect(jsonPath("$.owner.id").value(dev1Id))
                .andExpect(jsonPath("$.members", hasSize(1)))
                .andExpect(jsonPath("$.members[0].developerId").value(dev2Id))
                .andReturn();

        JsonNode projJson = objectMapper.readTree(projRes.getResponse().getContentAsString());
        long projectId = projJson.get("projectId").asLong();

        // 6. Duplicate project conflict (409) and unknown owner (404)
        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "projectTitle": "DevConnect Platform",
                                  "projectDescription": "Duplicate",
                                  "ownerId": %d
                                }
                                """.formatted(dev1Id)))
                .andExpect(status().isConflict());

        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "projectTitle": "Orphan Project",
                                  "projectDescription": "Missing owner",
                                  "ownerId": 999999
                                }
                                """))
                .andExpect(status().isNotFound());

        // 7. Project skill search and projects by developer ID (both owner and member)
        mockMvc.perform(get("/api/v1/projects/search").param("skill", "postgresql"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].projectId").value(projectId));

        mockMvc.perform(get("/api/v1/projects/search").param("skill", "Haskell"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        mockMvc.perform(get("/api/v1/projects/developer/{developerId}", dev1Id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].projectId").value(projectId));

        mockMvc.perform(get("/api/v1/projects/developer/{developerId}", dev2Id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].projectId").value(projectId));

        mockMvc.perform(get("/api/v1/projects/developer/999999"))
                .andExpect(status().isNotFound());

        // 8. PUT and PATCH project
        mockMvc.perform(put("/api/v1/projects/{projectId}", projectId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "projectTitle": "DevConnect API v2",
                                  "projectDescription": "Full replacement description",
                                  "ownerId": %d,
                                  "skills": ["REST", "JPA"],
                                  "techStack": ["Java"],
                                  "gitHubUrl": null,
                                  "members": [
                                    { "developerId": %d, "role": "MENTOR" }
                                  ]
                                }
                                """.formatted(dev1Id, dev2Id)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projectTitle").value("DevConnect API v2"))
                .andExpect(jsonPath("$.gitHubUrl").value(nullValue()))
                .andExpect(jsonPath("$.members[0].role").value("MENTOR"));

        mockMvc.perform(patch("/api/v1/projects/{projectId}", projectId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "projectDescription": "Patched description"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projectTitle").value("DevConnect API v2"))
                .andExpect(jsonPath("$.projectDescription").value("Patched description"))
                .andExpect(jsonPath("$.members[0].role").value("MENTOR"));
    }
}
