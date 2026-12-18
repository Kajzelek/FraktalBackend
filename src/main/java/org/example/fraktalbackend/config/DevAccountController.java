package org.example.fraktalbackend.config;

import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Lista kont testowych do przycisków „Zaloguj jako…” na stronie logowania.
 * Istnieje wyłącznie w profilu dev: bez niego ten kontroler nie powstaje, a adres zwraca 404.
 */
@RestController
@Profile("dev")
@RequestMapping("/api/auth/dev-accounts")
public class DevAccountController {

    public record DevAccountResponse(String email, String password, String name, String role, String description) {
    }

    @GetMapping
    public List<DevAccountResponse> list() {
        return DevAccounts.all().stream()
                .map(account -> new DevAccountResponse(
                        account.email(),
                        account.password(),
                        account.firstName() + " " + account.lastName(),
                        account.role().name(),
                        account.description()))
                .toList();
    }
}
