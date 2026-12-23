package com.abc.SpringBootSecqurityEx.secqurity;

import com.abc.SpringBootSecqurityEx.repository.AuditEventRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.anonymous;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SecurityConfigAuthorizationTest.ProbeController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, AuthEntryPointJwt.class, SimpleAccessDeniedHandler.class, SecurityConfigAuthorizationTest.ProbeController.class})
class SecurityConfigAuthorizationTest {
    @Autowired private MockMvc mvc;
    @MockitoBean private JwtUtil jwtUtil;
    @MockitoBean private CustomUserDetailsService userDetailsService;
    @MockitoBean private AuditEventRepository auditEventRepository;

    @Test
    void signInAndPublicProductReadRemainPublicButOtherRoutesRequireAuthentication() throws Exception {
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/auth/signin").with(anonymous()))
                .andExpect(status().isOk());
        mvc.perform(get("/api/products").with(anonymous())).andExpect(status().isOk());
        mvc.perform(get("/api/security/probe").with(anonymous())).andExpect(status().isUnauthorized());
    }

    @Test
    void methodRoleChecksRemainEnforcedForAuthenticatedUsers() throws Exception {
        mvc.perform(get("/api/security/probe/admin").with(user("viewer").roles("VIEWER")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/security/probe/admin").with(user("admin").roles("SUPER_ADMIN")))
                .andExpect(status().isOk());
    }

    @RestController
    public static class ProbeController {
        @PostMapping("/api/auth/signin") String signIn() { return "sign-in"; }
        @GetMapping("/api/products") String publicProducts() { return "public"; }
        @GetMapping("/api/security/probe") String protectedProbe() { return "protected"; }
        @GetMapping("/api/security/probe/admin") @PreAuthorize("hasRole('SUPER_ADMIN')") String roleProbe() { return "admin"; }
    }
}
