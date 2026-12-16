package SIGEC.gt.infrastructure.persistence.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;

@Entity
@Table(name = "course_assignments", uniqueConstraints = @UniqueConstraint(name = "uq_assignments_student_course", columnNames = {"student_id", "course_id"}))
public class CourseAssignmentEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private StudentEntity student;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "course_id", nullable = false)
    private CourseEntity course;

    @Column(name = "assigned_at", nullable = false)
    private Instant assignedAt;

    protected CourseAssignmentEntity() { }

    public CourseAssignmentEntity(StudentEntity student, CourseEntity course, Instant assignedAt) {
        this.student = student;
        this.course = course;
        this.assignedAt = assignedAt;
    }

    public StudentEntity student() { return student; }
    public CourseEntity course() { return course; }
    public Instant assignedAt() { return assignedAt; }
}
