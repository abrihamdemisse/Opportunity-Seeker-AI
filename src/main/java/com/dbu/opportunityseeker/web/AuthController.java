package com.dbu.opportunityseeker.web;

import com.dbu.opportunityseeker.domain.model.User;
import com.dbu.opportunityseeker.security.ApiTokenAuthenticationFilter;
import com.dbu.opportunityseeker.security.AuthTokenService;
import com.dbu.opportunityseeker.security.CurrentUserProvider;
import com.dbu.opportunityseeker.service.AuthService;
import com.dbu.opportunityseeker.web.dto.AuthDtos;
import com.dbu.opportunityseeker.web.dto.CommonDtos;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Locale;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository securityContextRepository;
    private final AuthService authService;
    private final CurrentUserProvider currentUserProvider;
    private final AuthTokenService authTokenService;

    public AuthController(AuthenticationManager authenticationManager,
                          SecurityContextRepository securityContextRepository,
                          AuthService authService,
                          CurrentUserProvider currentUserProvider,
                          AuthTokenService authTokenService) {
        this.authenticationManager = authenticationManager;
        this.securityContextRepository = securityContextRepository;
        this.authService = authService;
        this.currentUserProvider = currentUserProvider;
        this.authTokenService = authTokenService;
    }

    @GetMapping("/csrf")
    public AuthDtos.CsrfToken csrf(HttpServletRequest request) {
        CsrfToken token = (CsrfToken) request.getAttribute(CsrfToken.class.getName());
        return new AuthDtos.CsrfToken(token.getHeaderName(), token.getParameterName(), token.getToken());
    }

    @PostMapping("/register")
    public ResponseEntity<AuthDtos.SessionUser> register(@Valid @RequestBody AuthDtos.RegisterRequest request,
                                                         HttpServletRequest httpRequest,
                                                         HttpServletResponse httpResponse) {
        User user = authService.register(request);
        authenticate(user.getEmail(), request.password(), httpRequest, httpResponse);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(authService.sessionUser(user, authTokenService.issue(user)));
    }

    @PostMapping("/login")
    public AuthDtos.SessionUser login(@Valid @RequestBody AuthDtos.LoginRequest request,
                                      HttpServletRequest httpRequest,
                                      HttpServletResponse httpResponse) {
        Authentication authentication = authenticate(request.email(), request.password(), httpRequest, httpResponse);
        User user = authService.requireByEmail(authentication.getName());
        return authService.sessionUser(user, authTokenService.issue(user));
    }

    @PostMapping("/logout")
    public CommonDtos.MessageResponse logout(HttpServletRequest request, HttpServletResponse response) {
        authTokenService.revoke(request.getHeader(ApiTokenAuthenticationFilter.HEADER));
        new SecurityContextLogoutHandler().logout(request, response,
                SecurityContextHolder.getContext().getAuthentication());
        return new CommonDtos.MessageResponse("You are signed out.");
    }

    @GetMapping("/me")
    public ResponseEntity<AuthDtos.SessionUser> me() {
        return currentUserProvider.currentUser()
                .map(user -> ResponseEntity.ok(authService.sessionUser(user)))
                .orElseGet(() -> ResponseEntity.status(HttpStatus.UNAUTHORIZED).build());
    }

    private Authentication authenticate(String email, String password,
                                        HttpServletRequest request, HttpServletResponse response) {
        try {
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(email.trim().toLowerCase(Locale.ROOT), password));
            SecurityContext context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(authentication);
            SecurityContextHolder.setContext(context);
            securityContextRepository.saveContext(context, request, response);
            return authentication;
        } catch (BadCredentialsException exception) {
            throw new com.dbu.opportunityseeker.error.ApiException(HttpStatus.UNAUTHORIZED,
                    "INVALID_CREDENTIALS", "Email or password is not correct.");
        }
    }
}
