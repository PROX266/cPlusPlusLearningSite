package org.example.cpluspluslearningsite.repository;

import org.example.cpluspluslearningsite.entity.UserProgress;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

public interface UserProgressRepository extends JpaRepository<UserProgress, Long> {
    List<UserProgress> findByUserId(Long userId);
    boolean existsByUserIdAndLessonId(Long userId, Long lessonId);

    @Query("select progress.lesson.id from UserProgress progress where progress.user.username = :username")
    List<Long> findCompletedLessonIds(@Param("username") String username);

    @Modifying
    @Transactional
    @Query(value = """
            INSERT INTO user_progress (user_id, lesson_id)
            SELECT id, :lessonId FROM users WHERE username = :username
            ON CONFLICT (user_id, lesson_id) DO NOTHING
            """, nativeQuery = true)
    void markCompleted(@Param("username") String username, @Param("lessonId") Long lessonId);
}