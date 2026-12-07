package com.example.orderManagment.repository;

import com.example.orderManagment.entity.IdempotencyRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface IdempotencyRecordRepository extends JpaRepository<IdempotencyRecord,Long> {

    Optional<IdempotencyRecord> findByCustomerIdAndIdempotencyKey(Long customerID,String idempotencyKey);
}
