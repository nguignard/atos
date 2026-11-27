package fr.nguignard.users;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class UsersApiApplication {

	public static void main(String[] args) {
		SpringApplication.run(UsersApiApplication.class, args);
	}

	// The users live in France: the age is counted on the date in Paris, not on the date of the machine.
	@Bean
	Clock clock() {
		return Clock.system(ZoneId.of("Europe/Paris"));
	}
}
