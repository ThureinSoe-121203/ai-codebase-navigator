package com.thurein.codebase.controller;

import com.thurein.codebase.entity.Repository;
import com.thurein.codebase.entity.RepositoryStatus;
import com.thurein.codebase.exception.DuplicateResourceException;
import com.thurein.codebase.exception.ResourceNotFoundException;
import com.thurein.codebase.service.RepositoryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(RepositoryController.class)
class RepositoryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RepositoryService repositoryService;

    private Repository sample() {
        Repository repository = new Repository();
        repository.setId(1L);
        repository.setName("Demo");
        repository.setGithubUrl("https://github.com/owner/repo");
        repository.setDefaultBranch("main");
        repository.setStatus(RepositoryStatus.PENDING);
        repository.setCreatedAt(LocalDateTime.now());
        repository.setUpdatedAt(LocalDateTime.now());
        return repository;
    }

    @Test
    void createReturns201() throws Exception {
        when(repositoryService.createRepository(any())).thenReturn(sample());

        mockMvc.perform(post("/api/repositories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Demo\",\"githubUrl\":\"https://github.com/owner/repo\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Demo"))
                .andExpect(jsonPath("$.defaultBranch").value("main"));
    }

    @Test
    void createWithBlankNameReturns400() throws Exception {
        mockMvc.perform(post("/api/repositories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"githubUrl\":\"https://github.com/owner/repo\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void duplicateReturns409() throws Exception {
        when(repositoryService.createRepository(any()))
                .thenThrow(new DuplicateResourceException("Repository with this GitHub URL already exists"));

        mockMvc.perform(post("/api/repositories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Demo\",\"githubUrl\":\"https://github.com/owner/repo\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void missingRepositoryReturns404() throws Exception {
        when(repositoryService.getRepositoryById(99L))
                .thenThrow(new ResourceNotFoundException("Repository not found with id: 99"));

        mockMvc.perform(get("/api/repositories/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }
}
