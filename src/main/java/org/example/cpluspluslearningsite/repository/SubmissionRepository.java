package org.example.cpluspluslearningsite.repository;

import org.example.cpluspluslearningsite.entity.Submission;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface SubmissionRepository extends JpaRepository<Submission, Long> {

    @EntityGraph(attributePaths = {"user", "exercise"})
    List<Submission> findTop15ByOrderBySubmittedAtDesc();

    @Query(value = """
            SELECT count(DISTINCT exercise.id) AS total, count(DISTINCT accepted.exercise_id) AS solved
            FROM exercises exercise
            LEFT JOIN submissions accepted
                ON accepted.exercise_id = exercise.id
                AND accepted.status = 'SUCCESS'
                AND accepted.user_id = (SELECT id FROM users WHERE username = :username)
            """, nativeQuery = true)
    ExerciseProgress findExerciseProgress(@Param("username") String username);

    boolean existsByUserIdAndExerciseId(Long userId, Long exerciseId);
    List<Submission> findTop30ByUserIdOrderBySubmittedAtDesc(Long userId);

    interface ExerciseProgress {
        long getTotal();
        long getSolved();
    }
}