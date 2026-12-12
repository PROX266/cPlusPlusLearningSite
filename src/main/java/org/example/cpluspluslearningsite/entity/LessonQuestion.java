package org.example.cpluspluslearningsite.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "lesson_questions")
@Getter
@NoArgsConstructor
public class LessonQuestion {

    @Id
    @Column(name = "lesson_id")
    private Long lessonId;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String prompt;

    @Column(name = "expected_answer", nullable = false, columnDefinition = "TEXT")
    private String expectedAnswer;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String explanation;
}
