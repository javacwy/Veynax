package com.abc.SpringBootSecqurityEx.secqurity;

import com.abc.SpringBootSecqurityEx.controller.AdminController;
import com.abc.SpringBootSecqurityEx.entity.User;
import com.abc.SpringBootSecqurityEx.enums.ERole;
import com.abc.SpringBootSecqurityEx.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authorization.AuthorityAuthorizationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;

import java.lang.reflect.Proxy;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Timeout(value = 5, unit = TimeUnit.SECONDS)
class LegacyAdminRoleAuthorizationTest {
    private final UserRepository users;
    private final CustomUserDetailsService userDetailsService = new CustomUserDetailsService();
    private final AuthorityAuthorizationManager<Object> legacyAdminGuard =
            AuthorityAuthorizationManager.hasAuthority("ROLE_ADMIN");
    private User currentUser;

    LegacyAdminRoleAuthorizationTest() throws ReflectiveOperationException {
        users = (UserRepository) Proxy.newProxyInstance(UserRepository.class.getClassLoader(),
                new Class<?>[]{UserRepository.class}, (proxy, method, args) -> {
                    if (method.getName().equals("findByUserName")) return Optional.ofNullable(currentUser);
                    if (method.getName().equals("toString")) return "In-memory UserRepository test double";
                    if (method.getName().equals("hashCode")) return System.identityHashCode(proxy);
                    if (method.getName().equals("equals")) return proxy == args[0];
                    return null;
                });
        var repositoryField = CustomUserDetailsService.class.getDeclaredField("userRepository");
        repositoryField.setAccessible(true);
        repositoryField.set(userDetailsService, users);
    }

    @Test
    void superAdminReceivesLegacyAdminAuthorityAndPassesLegacyGuard() {
        assertLegacyAdminDecision(ERole.SUPER_ADMIN, true);
    }

    @Test
    void factoryAdminReceivesLegacyAdminAuthorityAndPassesLegacyGuard() {
        assertLegacyAdminDecision(ERole.FACTORY_ADMIN, true);
    }

    @Test
    void rolesWithoutApprovedLegacyAdminAliasAreDenied() {
        for (ERole role : List.of(ERole.MANAGER, ERole.SUPERVISOR, ERole.OPERATOR,
                ERole.QUALITY_INSPECTOR, ERole.SALES_MANAGER, ERole.HR_MANAGER,
                ERole.FINANCE_MANAGER, ERole.VIEWER)) {
            assertLegacyAdminDecision(role, false);
        }
    }

    @Test
    void legacyAdminControllerKeepsTheApprovedRoleGuard() throws Exception {
        PreAuthorize classGuard = AdminController.class.getAnnotation(PreAuthorize.class);
        PreAuthorize statisticsGuard = AdminController.class.getMethod("getSystemStatistics")
                .getAnnotation(PreAuthorize.class);

        assertEquals("hasAuthority('ROLE_ADMIN')", classGuard.value());
        assertEquals("hasRole('ADMIN')", statisticsGuard.value());
    }

    private void assertLegacyAdminDecision(ERole role, boolean expected) {
        User user = new User();
        user.setUserName("phase-zero-test");
        user.setPassword("not-used");
        user.setRoles(EnumSet.of(role));
        currentUser = user;

        UserDetails details = userDetailsService.loadUserByUsername("phase-zero-test");
        Authentication authentication = UsernamePasswordAuthenticationToken.authenticated(
                details, null, details.getAuthorities());
        assertEquals(expected, details.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN")), role.name());
        assertEquals(expected, legacyAdminGuard.authorize(() -> authentication, new Object()).isGranted(), role.name());
        if (expected) assertTrue(details.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_" + role.name())));
        else assertFalse(details.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN")));
    }
}
