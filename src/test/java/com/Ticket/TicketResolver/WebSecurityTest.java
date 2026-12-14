package com.Ticket.TicketResolver;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class WebSecurityTest {
    @Autowired private MockMvc mvc;

    @Test
    void anonymousUsersCannotOpenProtectedDashboards() throws Exception {
        mvc.perform(get("/client/dashboard")).andExpect(status().is3xxRedirection());
        mvc.perform(get("/admin/dashboard")).andExpect(status().is3xxRedirection());
    }

    @Test
    void bothLoginPagesArePublic() throws Exception {
        mvc.perform(get("/client/login")).andExpect(status().isOk());
        mvc.perform(get("/admin/login")).andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "CLIENT")
    void clientCannotAccessAdminRoutes() throws Exception {
        mvc.perform(get("/admin/tickets")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCannotAccessClientRoutes() throws Exception {
        mvc.perform(get("/client/tickets")).andExpect(status().isForbidden());
    }
}
