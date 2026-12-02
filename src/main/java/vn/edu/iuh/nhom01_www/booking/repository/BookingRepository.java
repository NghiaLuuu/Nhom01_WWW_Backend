package vn.edu.iuh.nhom01_www.booking.repository;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import vn.edu.iuh.nhom01_www.booking.model.Booking;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public interface BookingRepository extends JpaRepository<Booking, Long> {
    @Query("SELECT DISTINCT b FROM Booking b JOIN FETCH b.customer JOIN FETCH b.trip tr " +
            "JOIN FETCH tr.route LEFT JOIN FETCH b.tickets " +
            "WHERE b.createdAt >= :from AND b.createdAt < :until ORDER BY b.createdAt DESC, b.id DESC")
    List<Booking> findForReport(@Param("from") LocalDateTime from, @Param("until") LocalDateTime until);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM Booking b WHERE b.id = :id")
    Optional<Booking> findByIdForUpdate(@Param("id") Long id);

    @Query("SELECT COALESCE(SUM(b.totalPrice), 0) FROM Booking b WHERE b.status IN ('PAID', 'COMPLETED', 'PARTIALLY_CANCELLED')")
    BigDecimal sumPaidAndPartialBookingTotals();

    @Query("SELECT COALESCE(SUM(t.price), 0) FROM Ticket t WHERE t.booking.status = 'PARTIALLY_CANCELLED' AND t.status = 'CANCELLED'")
    BigDecimal sumCancelledTicketsInPartialBookings();
    List<Booking> findByTripId(Long tripId);
    List<Booking> findByStatus(String status);
    List<Booking> findByCustomer_IdOrderByCreatedAtDesc(UUID customerId);
    Optional<Booking> findByIdAndCustomer_Id(Long bookingId, UUID customerId);
    Optional<Booking> findByIdAndCustomerId(Long bookingId, UUID customerId);
    List<Booking> findByCustomer_PhoneNumberOrderByCreatedAtDesc(String phoneNumber);
    Optional<Booking> findDistinctByTickets_TicketCode(String ticketCode);

    @Query("SELECT b FROM Booking b LEFT JOIN FETCH b.customer c LEFT JOIN FETCH b.trip t ORDER BY b.createdAt DESC")
    List<Booking> findAllRecent(Pageable pageable);

    @Query("SELECT DISTINCT b FROM Booking b " +
            "LEFT JOIN FETCH b.customer " +
            "LEFT JOIN FETCH b.trip t " +
            "LEFT JOIN FETCH t.route " +
            "LEFT JOIN FETCH t.vehicle " +
            "LEFT JOIN FETCH b.tickets tk " +
            "LEFT JOIN FETCH tk.seat " +
            "WHERE b.id IN :ids")
    List<Booking> findWithDetailsByIdIn(@Param("ids") List<Long> ids);
}
