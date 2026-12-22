package com.example.tasks;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = "spring.datasource.url=jdbc:sqlite:target/test.db")
@AutoConfigureMockMvc
class TaskControllerTest {
    @Autowired MockMvc mvc;

    @Test
    void createsTask() throws Exception {
        mvc.perform(post("/tasks").contentType("application/json").content("{\"title\":\"Test\"}"))
           .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("Pending"));
    }

    @Test
    void rejectsEmptyTitle() throws Exception {
        mvc.perform(post("/tasks").contentType("application/json").content("{\"title\":\" \"}"))
           .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").value("Title is required"));
    }

    @Test
    void missingTaskIs404() throws Exception {
        mvc.perform(get("/tasks/999999")).andExpect(status().isNotFound());
    }
}
