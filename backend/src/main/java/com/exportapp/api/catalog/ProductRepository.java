package com.exportapp.api.catalog;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductRepository extends JpaRepository<Product, Long> {

	@EntityGraph(attributePaths = "category")
	Page<Product> findAllByActiveTrue(Pageable pageable);

	@EntityGraph(attributePaths = "category")
	Page<Product> findAllByActiveTrueAndCategory_PublicId(UUID categoryPublicId, Pageable pageable);

	@EntityGraph(attributePaths = "category")
	Page<Product> findAllByCategory_PublicId(UUID categoryPublicId, Pageable pageable);

	@EntityGraph(attributePaths = "category")
	Page<Product> findAllBy(Pageable pageable);

	@EntityGraph(attributePaths = "category")
	Optional<Product> findByPublicId(UUID publicId);

	@EntityGraph(attributePaths = "category")
	Optional<Product> findByPublicIdAndActiveTrue(UUID publicId);

	boolean existsByCategoryId(Long categoryId);

	boolean existsByCategoryIdAndName(Long categoryId, String name);

}
