package com.abc.SpringBootSecqurityEx.config;

import com.abc.SpringBootSecqurityEx.entity.AuditEvent;
import com.abc.SpringBootSecqurityEx.repository.AuditEventRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.HandlerMapping;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.time.Instant;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Records successful API mutations without storing request or response bodies. */
@Configuration
public class BusinessAuditInterceptor implements HandlerInterceptor, WebMvcConfigurer {
    private static final Logger log = LoggerFactory.getLogger(BusinessAuditInterceptor.class);
    private static final Pattern NUMERIC_ID = Pattern.compile("[0-9]{1,20}");
    private static final Pattern ID_IN_RESOURCE_PATH = Pattern.compile("/(\\d{1,20})(?:/[^/]+)?$");
    private final AuditEventRepository repository;

    public BusinessAuditInterceptor(AuditEventRepository repository) { this.repository = repository; }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(this).addPathPatterns("/api/**");
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception exception) {
        String method = request.getMethod();
        String path = request.getRequestURI();
        if (path.contains("/api/auth/") || path.contains("/api/v1/audit/")) return;
        if (exception != null || response.getStatus() >= 400 || !("POST".equals(method) || "PUT".equals(method)
                || "PATCH".equals(method) || "DELETE".equals(method))) return;

        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            String actor = auth != null && auth.isAuthenticated() ? auth.getName() : "anonymous";
            String role = auth == null ? null : auth.getAuthorities().stream()
                    .map(GrantedAuthority::getAuthority).filter(a -> a.startsWith("ROLE_")).sorted().findFirst().orElse(null);
            String route = (String) request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
            if (route == null || route.isBlank()) route = path.substring(request.getContextPath().length());
            String entityType = entityType(route);
            String entityId = numericId(path);
            String requestId = request.getHeader("X-Request-ID");
            if (requestId != null && requestId.length() > 100) requestId = requestId.substring(0, 100);
            String ip = request.getRemoteAddr();
            if (ip != null && ip.length() > 64) ip = ip.substring(0, 64);
            repository.save(AuditEvent.builder().actor(actor).role(role).action(method).entityType(entityType)
                    .entityId(entityId).occurredAt(Instant.now()).requestId(requestId).ipAddress(ip)
                    .summary(method + " " + route).httpStatus(response.getStatus()).build());
        } catch (RuntimeException failure) {
            // Auditing failures must not change the result of the business request.
            log.warn("Could not persist a business audit event");
        }
    }

    private String entityType(String route) {
        String[] segments = route.split("/");
        if (segments.length >= 5 && "api".equals(segments[1]) && "v1".equals(segments[2])) {
            return segments[4].replaceAll("\\{.*}", "");
        }
        if (segments.length >= 3 && "api".equals(segments[1])) {
            return "admin".equals(segments[2]) && segments.length > 3 ? segments[3] : segments[2];
        }
        return route;
    }

    private String numericId(String uri) {
        Matcher matcher = ID_IN_RESOURCE_PATH.matcher(uri);
        if (matcher.find()) return matcher.group(1);
        String[] segments = uri.split("/");
        if (segments.length == 0) return null;
        String last = segments[segments.length - 1];
        return NUMERIC_ID.matcher(last).matches() ? last : null;
    }
}
