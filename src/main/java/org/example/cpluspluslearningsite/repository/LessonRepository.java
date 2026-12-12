package org.example.cpluspluslearningsite.repository;

import org.example.cpluspluslearningsite.entity.Lesson;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface LessonRepository extends JpaRepository<Lesson, Long> {

    @EntityGraph(attributePaths = {"topic", "contents"})
    Optional<Lesson> findWithContentsById(Long id);

    List<Lesson> findByTopicIdOrderByOrderIndexAscIdAsc(Long topicId);
}