package fr.nguignard.users.application;

import fr.nguignard.users.domain.User;

public interface FindUser {

	User find(long id);
}
