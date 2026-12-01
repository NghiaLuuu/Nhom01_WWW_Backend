package vn.edu.iuh.nhom01_www.cancelrequest.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import vn.edu.iuh.nhom01_www.cancelrequest.model.CancelRequest;

import java.util.List;
import java.util.Optional;

public interface CancelRequestRepository extends JpaRepository<CancelRequest, Long> {
    List<CancelRequest> findByStatusOrderByCreatedAtDescIdDesc(String status);
    List<CancelRequest> findAllByOrderByCreatedAtDescIdDesc();
    boolean existsByBooking_IdAndStatus(Long bookingId, String status);
    List<CancelRequest> findByBooking_IdInOrderByCreatedAtDescIdDesc(List<Long> bookingIds);

    @Query("SELECT r.booking.id FROM CancelRequest r WHERE r.id = :id")
    Optional<Long> findBookingIdById(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM CancelRequest r WHERE r.id = :id")
    Optional<CancelRequest> findByIdForUpdate(@Param("id") Long id);
}
