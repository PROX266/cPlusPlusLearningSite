package org.example.cpluspluslearningsite.repository;

import org.example.cpluspluslearningsite.entity.Topic;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface TopicRepository extends JpaRepository<Topic, Long> {

    @EntityGraph(attributePaths = {"lessons"})
    List<Topic> findAllByOrderByOrderIndexAsc();

    @EntityGraph(attributePaths = {"course", "lessons"})
    List<Topic> findAllByOrderByCourseIdAscOrderIndexAscIdAsc();

    @EntityGraph(attributePaths = {"lessons"})
    Optional<Topic> findWithLessonsById(Long id);
}