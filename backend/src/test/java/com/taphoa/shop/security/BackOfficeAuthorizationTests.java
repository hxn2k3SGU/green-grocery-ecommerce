package com.taphoa.shop.security;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class BackOfficeAuthorizationTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void staffCanListReturns() throws Exception {
        mockMvc.perform(get("/api/admin/returns?page=0&size=1")
                        .with(user("staff@taphoa.vn").roles("STAFF")))
                .andExpect(status().isOk());
    }

    @Test
    void managerCanListReturns() throws Exception {
        mockMvc.perform(get("/api/admin/returns?page=0&size=1")
                        .with(user("manager@taphoa.vn").roles("MANAGER")))
                .andExpect(status().isOk());
    }

    @Test
    void customerCannotListReturns() throws Exception {
        mockMvc.perform(get("/api/admin/returns?page=0&size=1")
                        .with(user("customer@example.com").roles("CUSTOMER")))
                .andExpect(status().isForbidden());
    }
}
