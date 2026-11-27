package fr.nguignard.users.application;

import java.time.LocalDate;

import fr.nguignard.users.domain.Gender;

public record RegisterUserCommand(String userName, LocalDate birthdate, String country, String phoneNumber, Gender gender) {

	public RegisterUserCommand(String userName, LocalDate birthdate, String country) {
		this(userName, birthdate, country, null, null);
	}
}
