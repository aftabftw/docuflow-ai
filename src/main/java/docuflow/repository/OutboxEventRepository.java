package docuflow.repository;

import docuflow.entity.OutboxEvent;
import docuflow.entity.OutboxStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, Long> {

    @Query("""
        SELECT e FROM OutboxEvent e
        WHERE e.status = :status
          AND (e.nextRetryAt IS NULL OR e.nextRetryAt <= :now)
        ORDER BY e.createdAt ASC
    """)
    List<OutboxEvent> findReadyEvents(
            @Param("status") OutboxStatus status,
            @Param("now") LocalDateTime now,
            Pageable pageable
    );

    @Transactional
    @Modifying
    @Query("""
        UPDATE OutboxEvent e
        SET e.status = :publishing,
            e.claimedAt = :claimedAt
        WHERE e.id = :id
          AND e.status = :pending
    """)
    int claimEvent(
            @Param("id") Long id,
            @Param("pending") OutboxStatus pending,
            @Param("publishing") OutboxStatus publishing,
            @Param("claimedAt") LocalDateTime claimedAt
    );

    @Transactional
    @Modifying
    @Query("""
        UPDATE OutboxEvent e
        SET e.status = :pending,
            e.claimedAt = NULL,
            e.nextRetryAt = :now
        WHERE e.status = :publishing
          AND e.claimedAt < :cutoff
    """)
    int releaseStaleEvents(
            @Param("publishing") OutboxStatus publishing,
            @Param("pending") OutboxStatus pending,
            @Param("cutoff") LocalDateTime cutoff,
            @Param("now") LocalDateTime now
    );
}
