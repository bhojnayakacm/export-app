package com.exportapp.api.identity;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface UserRepository extends JpaRepository<User, Long> {

	boolean existsByEmail(String email);

	Optional<User> findByEmail(String email);

	@Query("select u from User u join fetch u.organization where u.email = :email")
	Optional<User> findWithOrganizationByEmail(String email);

	@Query("select u from User u join fetch u.organization where u.id = :id")
	Optional<User> findWithOrganizationById(Long id);

}
