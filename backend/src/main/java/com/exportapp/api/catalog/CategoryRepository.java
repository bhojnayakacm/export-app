package com.exportapp.api.catalog;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CategoryRepository extends JpaRepository<Category, Long> {

	boolean existsByName(String name);

	Optional<Category> findByPublicId(UUID publicId);

	List<Category> findAllByOrderByNameAsc();

}
