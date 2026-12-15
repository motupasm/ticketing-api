package com.motupa.ticketing.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.motupa.ticketing.entity.Booking;
import com.motupa.ticketing.entity.BookingStatus;

public interface BookingRepository extends JpaRepository<Booking, Long> {

        @Query("""
                        select coalesce(sum(b.quantity), 0L)
                        from Booking b
                        where b.event.id = :eventId and b.status = :status
                        """)
        long sumQuantityByEventAndStatus(@Param("eventId") Long eventId,
                        @Param("status") BookingStatus status);

        @Query("""
                        select b from Booking b
                        join fetch b.event
                        where b.user.id = :userId
                        order by b.createdAt desc
                        """)
        List<Booking> findingByUserIdWithEvent(@Param("userId") Long userId);

        boolean existsByEventId(Long eventId);

        @Query("""
                        select new com.motupa.ticketing.repository.EventBookedCount(b.event.id, sum(b.quantity))
                        from Booking b
                        where b.event.id in :eventIds and b.status = :status
                        group by b.event.id
                        """)
        List<EventBookedCount> countConfirmedByEvents(@Param("eventIds") List<Long> eventIds,
                        @Param("status") BookingStatus status);
}
