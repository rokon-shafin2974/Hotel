package com.hotel.repository;

import com.hotel.entity.GuestServiceRequest;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface GuestServiceRequestRepository extends JpaRepository<GuestServiceRequest, Long> {
    List<GuestServiceRequest> findByCustomerIdOrderByCreatedAtDesc(Long customerId);
    List<GuestServiceRequest> findAllByOrderByCreatedAtDesc();
    boolean existsByBookingIdAndTypeInAndStatusIn(Long bookingId, List<String> types, List<String> statuses);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from GuestServiceRequest r where r.id = :id")
    java.util.Optional<GuestServiceRequest> findByIdForUpdate(@Param("id") Long id);
}
