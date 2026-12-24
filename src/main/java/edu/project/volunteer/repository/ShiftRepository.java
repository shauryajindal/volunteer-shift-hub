package edu.project.volunteer.repository;

import edu.project.volunteer.model.Shift;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface ShiftRepository extends JpaRepository<Shift, Long> {
    interface Availability {
        Shift getShift();
        long getTaken();
    }

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Shift s where s.id = :id")
    Optional<Shift> lockById(long id);

    @Query("""
            select s as shift,
                   (select count(u) from Signup u
                    where u.shift = s and u.status = CONFIRMED) as taken
            from Shift s join fetch s.event e join fetch e.organizer
            where e.status = PUBLISHED and s.status = OPEN
              and s.startsAt > :now and s.startsAt >= :from and s.startsAt < :to
              and (:cause = '' or lower(e.cause) = :cause)
            order by s.startsAt, s.id
            """)
    List<Availability> discover(Instant now, Instant from, Instant to, String cause);

    @Query("""
            select s as shift,
                   (select count(u) from Signup u
                    where u.shift = s and u.status = CONFIRMED) as taken
            from Shift s join fetch s.event e join fetch e.organizer
            where e.id = :eventId
            order by s.startsAt, s.id
            """)
    List<Availability> findSchedule(long eventId);
}
