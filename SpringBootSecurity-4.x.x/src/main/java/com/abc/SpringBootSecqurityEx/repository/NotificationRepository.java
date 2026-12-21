package com.abc.SpringBootSecqurityEx.repository;

import com.abc.SpringBootSecqurityEx.entity.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long> {

    Page<Notification> findByRecipientUserNameOrderByCreatedAtDesc(
            String userName, Pageable pageable);

    Page<Notification> findByRecipientUserNameAndReadFalseOrderByCreatedAtDesc(
            String userName, Pageable pageable);

    long countByRecipientUserNameAndReadFalse(String userName);

    Optional<Notification> findByIdAndRecipientUserName(Long id, String userName);

    boolean existsByEventKey(String eventKey);

    @Modifying
    @Query("""
            update Notification n set n.read = true, n.readAt = :now
            where n.recipient.userName = :userName and n.read = false
            """)
    int markAllRead(@Param("userName") String userName, @Param("now") Instant now);
}
