package com.desk2dine.repository;

import com.desk2dine.model.CanteenOrder;
import com.desk2dine.model.User;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrderRepository extends JpaRepository<CanteenOrder, Long> {

    @EntityGraph(attributePaths = {"items"})
    List<CanteenOrder> findAllByOrderByPlacedAtDesc();

    @EntityGraph(attributePaths = {"items"})
    List<CanteenOrder> findByFacultyOrderByPlacedAtDesc(User faculty);
}
