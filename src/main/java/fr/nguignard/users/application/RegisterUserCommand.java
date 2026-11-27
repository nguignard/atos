package fr.nguignard.users.application;

import java.time.LocalDate;

public record RegisterUserCommand(String userName, LocalDate birthdate, String country) {
}
