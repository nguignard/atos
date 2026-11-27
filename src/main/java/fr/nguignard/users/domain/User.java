package fr.nguignard.users.domain;

import java.time.LocalDate;
import java.util.Locale;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;

@Entity
@Table(name = "users")
public class User {

	public static final int MAX_USER_NAME_LENGTH = 50;

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@NotBlank
	@Size(max = MAX_USER_NAME_LENGTH)
	@Column(name = "user_name", nullable = false)
	private String userName;

	// Lower-case copy of userName: the database cannot index LOWER(user_name), so uniqueness without case lives here.
	@Column(name = "user_name_key", nullable = false)
	private String userNameKey;

	@NotNull
	@Past
	private LocalDate birthdate;

	@NotNull
	private String country;

	@Column(name = "phone_number")
	private String phoneNumber;

	@Enumerated(EnumType.STRING)
	private Gender gender;

	protected User() {
	}

	public User(String userName, LocalDate birthdate, String country) {
		this(userName, birthdate, country, null, null);
	}

	public User(String userName, LocalDate birthdate, String country, String phoneNumber, Gender gender) {
		this.userName = userName;
		this.userNameKey = userName == null ? null : userName.toLowerCase(Locale.ROOT);
		this.birthdate = birthdate;
		this.country = country;
		this.phoneNumber = phoneNumber;
		this.gender = gender;
	}

	public Long getId() {
		return id;
	}

	public String getUserName() {
		return userName;
	}

	public LocalDate getBirthdate() {
		return birthdate;
	}

	public String getCountry() {
		return country;
	}

	public String getPhoneNumber() {
		return phoneNumber;
	}

	public Gender getGender() {
		return gender;
	}
}
