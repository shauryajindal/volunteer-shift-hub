package edu.project.volunteer.repository;

import java.util.List;
import java.util.Optional;

import edu.project.volunteer.model.Signup;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SignupRepository extends JpaRepository<Signup, Long> {
    long countByShiftIdAndStatus(long shiftId, Signup.Status status);

    boolean existsByShiftIdAndActiveVolunteerId(long shiftId, long volunteerId);

    Optional<Signup> findByIdAndShiftIdAndVolunteerId(long id, long shiftId, long volunteerId);

    @EntityGraph(attributePaths = {"shift.event.organizer", "volunteer"})
    List<Signup> findByVolunteerIdOrderBySignedUpAtDescIdDesc(long volunteerId);

    @EntityGraph(attributePaths = {"shift.event.organizer", "volunteer"})
    List<Signup> findByShiftIdOrderBySignedUpAtAscIdAsc(long shiftId);

    @EntityGraph(attributePaths = {"shift.event.organizer", "volunteer"})
    List<Signup> findByShiftIdAndStatus(long shiftId, Signup.Status status);
}
