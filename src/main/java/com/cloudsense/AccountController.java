package com.cloudsense;

import java.util.List;
import java.util.Map;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
class AccountController {
    record Registration(
            @NotBlank @Pattern(regexp = "[a-zA-Z0-9_-]{3,40}") String username,
            @NotBlank @Size(min = 12, max = 128) String password) {}

    private final Accounts accounts;

    AccountController(Accounts accounts) {
        this.accounts = accounts;
    }

    @GetMapping("/csrf")
    Map<String, String> csrf(CsrfToken token) {
        return Map.of("headerName", token.getHeaderName(), "token", token.getToken());
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    void register(@Valid @RequestBody Registration registration) {
        accounts.register(registration.username(), registration.password());
    }

    // Keep rejected password values out of framework validation logs.
    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    void invalidRegistration() {}

    @GetMapping("/me")
    Accounts.Profile currentUser(@AuthenticationPrincipal UserDetails user) {
        String role = user.getAuthorities().iterator().next().getAuthority().substring("ROLE_".length());
        return new Accounts.Profile(user.getUsername(), role);
    }

    @GetMapping("/admin/accounts")
    List<Accounts.Profile> accounts() {
        return accounts.list();
    }
}
