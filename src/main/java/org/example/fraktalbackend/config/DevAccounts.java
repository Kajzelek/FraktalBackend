package org.example.fraktalbackend.config;

import org.example.fraktalbackend.model.Role;

import java.util.List;

/**
 * Konta testowe tworzone przez {@link DevDataSeeder} w profilu dev.
 * Ta sama lista zasila przyciski szybkiego logowania we froncie ({@link DevAccountController}),
 * więc nowe konto dodaje się tylko tutaj.
 */
public final class DevAccounts {

    public record DevAccount(
            String email,
            String password,
            String firstName,
            String lastName,
            String nickname,
            Role role,
            String description
    ) {
    }

    public static final DevAccount ADMIN = new DevAccount(
            "admin@fraktal.pl", "Admin123!", "Admin", "Fraktal", "admin", Role.ROLE_ADMIN,
            "Administrator, pełny panel admina");

    public static final DevAccount STUDENT = new DevAccount(
            "student@fraktal.pl", "Student123!", "Student", "Testowy", "student", Role.ROLE_STUDENT,
            "Uczeń z kupionym kursem „Matura podstawowa”");

    public static final DevAccount STUDENT2 = new DevAccount(
            "student@fraktal2.pl", "Student123!", "Student2", "Testowy2", "student2", Role.ROLE_STUDENT,
            "Uczeń bez kupionych kursów");

    public static final DevAccount STUDENT3 = new DevAccount(
            "student@fraktal3.pl", "Student123!", "Student3", "Testowy3", "student3", Role.ROLE_STUDENT,
            "Uczeń bez kupionych kursów");

    private DevAccounts() {
    }

    public static List<DevAccount> all() {
        return List.of(ADMIN, STUDENT, STUDENT2, STUDENT3);
    }
}
