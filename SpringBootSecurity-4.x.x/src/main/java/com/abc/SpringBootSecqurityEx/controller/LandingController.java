package com.abc.SpringBootSecqurityEx.controller;

import com.abc.SpringBootSecqurityEx.repository.UserRepository;
import com.abc.SpringBootSecqurityEx.service.LandingService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/landing")
@PreAuthorize("isAuthenticated()")
public class LandingController {
 private final UserRepository users; private final LandingService landing;
 public LandingController(UserRepository users,LandingService landing){this.users=users;this.landing=landing;}
 @GetMapping public LandingResponse current(Authentication auth){return new LandingResponse(landing.routeFor(users.findByUserName(auth.getName()).map(u->u.getRoles()).orElseGet(java.util.Set::of)));}
 public record LandingResponse(String route){}
}
