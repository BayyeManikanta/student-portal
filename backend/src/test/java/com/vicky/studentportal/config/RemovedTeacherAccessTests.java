package com.vicky.studentportal.config;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import java.util.List;
import java.util.Optional;
import jakarta.servlet.Filter;
import org.junit.jupiter.api.*;
import org.springframework.context.annotation.*;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockServletContext;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import com.vicky.studentportal.model.StudentAccount;
import com.vicky.studentportal.repo.StudentAccountRepo;
import com.vicky.studentportal.controller.StudentRegistrationController;

class RemovedTeacherAccessTests {
    static AnnotationConfigWebApplicationContext context;
    static MockMvc mvc;
    @Configuration @EnableWebSecurity @EnableWebMvc @Import(AuthSecurityConfig.class)
    static class TestConfig {
        @Bean StudentAccountRepo accounts() { return mock(StudentAccountRepo.class); }
        @Bean ProbeController probeController() { return new ProbeController(); }
    }
    @RestController static class ProbeController {
        @GetMapping({"/admissions/review", "/admissions/review/1/documents/2", "/teacher-review",
                     "/api/privacy/admin/requests", "/api/privacy/requests", "/admissions/mine/1/details"})
        String probe() { return "protected"; }
    }
    @BeforeAll static void start() {
        context = new AnnotationConfigWebApplicationContext();
        context.setServletContext(new MockServletContext());
        context.register(TestConfig.class);
        context.refresh();
        mvc = MockMvcBuilders.webAppContextSetup(context)
                .addFilters(context.getBean("springSecurityFilterChain", Filter.class)).build();
    }
    @AfterAll static void close() { if (context != null) context.close(); }
    private MockHttpSession session(String role) {
        var security = SecurityContextHolder.createEmptyContext();
        security.setAuthentication(new UsernamePasswordAuthenticationToken("demo@example.com", "unused",
                List.of(new SimpleGrantedAuthority("ROLE_" + role))));
        var session = new MockHttpSession();
        session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, security);
        return session;
    }
    @Test void retiredRoutesDenyEvenExistingTeacherSessions() throws Exception {
        for (String role : List.of("TEACHER", "STUDENT", "PRIVACY_ADMIN"))
            for (String path : List.of("/admissions/review", "/admissions/review/1/documents/2", "/teacher-review"))
                mvc.perform(get(path).session(session(role))).andExpect(status().isForbidden());
    }
    @Test void oldTeacherCannotAccessStudentOrPrivacyApis() throws Exception {
        for (String path : List.of("/admissions/mine/1/details", "/api/privacy/admin/requests", "/api/privacy/requests"))
            mvc.perform(get(path).session(session("TEACHER"))).andExpect(status().isForbidden());
    }
    @Test void privacyAdministratorAccessRemains() throws Exception {
        mvc.perform(get("/api/privacy/admin/requests").session(session("PRIVACY_ADMIN"))).andExpect(status().isOk());
        mvc.perform(get("/api/privacy/admin/requests").session(session("STUDENT"))).andExpect(status().isForbidden());
    }
    @Test void studentAccessRemains() throws Exception {
        mvc.perform(get("/admissions/mine/1/details").session(session("STUDENT"))).andExpect(status().isOk());
        mvc.perform(get("/api/privacy/requests").session(session("STUDENT"))).andExpect(status().isOk());
    }
    @Test void onlySupportedRolesCanLogIn() {
        var accounts = context.getBean(StudentAccountRepo.class);
        var users = context.getBean(UserDetailsService.class);
        for (String role : List.of("TEACHER", "ROLE_TEACHER", "DISABLED", "STUDENT", "PRIVACY_ADMIN")) {
            var account = new StudentAccount("demo@example.com", "unused");
            ReflectionTestUtils.setField(account, "role", role);
            when(accounts.findByEmail("demo@example.com")).thenReturn(Optional.of(account));
            if (!List.of("STUDENT", "PRIVACY_ADMIN").contains(role))
                assertThrows(UsernameNotFoundException.class, () -> users.loadUserByUsername("demo@example.com"));
            else
                assertTrue(users.loadUserByUsername("demo@example.com").getAuthorities().stream()
                        .anyMatch(authority -> authority.getAuthority().equals("ROLE_" + role)));
        }
    }
    @Test void publicRegistrationCreatesOnlyStudentAccounts() {
        var accounts = mock(StudentAccountRepo.class);
        when(accounts.saveAndFlush(any(StudentAccount.class))).thenAnswer(call -> call.getArgument(0));
        var controller = new StudentRegistrationController(accounts);
        controller.register(new StudentRegistrationController.RegisterRequest("new@example.com", "fictional-test-password"));
        var captured = org.mockito.ArgumentCaptor.forClass(StudentAccount.class);
        verify(accounts).saveAndFlush(captured.capture());
        assertEquals("STUDENT", captured.getValue().getRole());
    }
}
