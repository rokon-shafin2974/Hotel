package com.hotel.repository;

import com.hotel.entity.Booking;
import com.hotel.entity.BookingStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    List<Booking> findByStatus(BookingStatus status);
    List<Booking> findByStatusIn(Collection<BookingStatus> statuses);
    List<Booking> findByGuestIdOrderByCheckInDesc(Long guestId);
    @Query("select b from Booking b where b.customer.id = :customerId order by b.createdAt desc")
    List<Booking> findByCustomerIdOrderByCreatedAtDesc(@Param("customerId") Long customerId);
    boolean existsByRoomId(Long roomId);
    boolean existsByGuestId(Long guestId);
    boolean existsByRoomIdAndStatus(Long roomId, BookingStatus status);

    @Query("select case when count(b) > 0 then true else false end from Booking b where b.room.id = :roomId and b.status in (:statuses) and b.numberOfGuests > :capacity")
    boolean existsOverCapacityReservation(@Param("roomId") Long roomId, @Param("statuses") Collection<BookingStatus> statuses,
                                         @Param("capacity") int capacity);

    @Query("select count(b) from Booking b where b.room.id = :roomId and b.status in (:statuses) and b.checkIn < :checkOut and b.checkOut > :checkIn")
    long countOverlap(@Param("roomId") Long roomId, @Param("statuses") Collection<BookingStatus> statuses,
                      @Param("checkIn") LocalDate checkIn, @Param("checkOut") LocalDate checkOut);

    @Query("select count(b) from Booking b where b.room.id = :roomId and b.id <> :bookingId and b.status in (:statuses) and b.checkIn < :checkOut and b.checkOut > :checkIn")
    long countOverlapExcludingBooking(@Param("roomId") Long roomId, @Param("bookingId") Long bookingId,
                                      @Param("statuses") Collection<BookingStatus> statuses,
                                      @Param("checkIn") LocalDate checkIn, @Param("checkOut") LocalDate checkOut);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Booking b where b.id = :id")
    Optional<Booking> findByIdForUpdate(@Param("id") Long id);

    @Query("select distinct b.room.id from Booking b where b.status in (:statuses) and b.checkIn < :checkOut and b.checkOut > :checkIn")
    List<Long> findBookedRoomIds(@Param("statuses") Collection<BookingStatus> statuses,
                                 @Param("checkIn") LocalDate checkIn, @Param("checkOut") LocalDate checkOut);

}
