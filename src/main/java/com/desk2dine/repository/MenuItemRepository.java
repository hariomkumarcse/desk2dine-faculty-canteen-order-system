package com.desk2dine.repository;

import com.desk2dine.model.MenuItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MenuItemRepository extends JpaRepository<MenuItem, Long> {

    List<MenuItem> findByAvailableTrueOrderByCategoryAscNameAsc();

    List<MenuItem> findAllByOrderByCategoryAscNameAsc();

    Optional<MenuItem> findFirstByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCase(String name);
}
