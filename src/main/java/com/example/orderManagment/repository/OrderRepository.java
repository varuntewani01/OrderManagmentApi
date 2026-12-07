package com.example.orderManagment.repository;

import com.example.orderManagment.entity.Order;
import com.example.orderManagment.entity.Status;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.support.PageableExecutionUtils;

public interface OrderRepository extends JpaRepository<Order, Long> {
    @Query("""
             SELECT o From Order o
             WHERE o.customerId = :customerId
            AND (:status is NULL OR o.status = :status )
            """)
    Page<Order> findCustomerOrders(@Param("customerId") Long customerId, @Param("status") Status status, Pageable page);


}
