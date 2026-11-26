package fr.nguignard.users.domain;

import java.util.Locale;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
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

	protected User() {
	}

	public User(String userName) {
		this.userName = userName;
		this.userNameKey = userName == null ? null : userName.toLowerCase(Locale.ROOT);
	}

	public Long getId() {
		return id;
	}

	public String getUserName() {
		return userName;
	}
}
