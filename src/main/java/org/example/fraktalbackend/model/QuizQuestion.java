package org.example.fraktalbackend.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "quiz_questions")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class QuizQuestion {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne
    @JoinColumn(name = "quiz_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Quiz quiz;

    @Column(nullable = false)
    private int position;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private QuizQuestionType type;

    /** Treść zadania; może zawierać wzory LaTeX ($...$, $$...$$). */
    @Column(nullable = false, columnDefinition = "text")
    private String prompt;

    /** Rozwiązanie pokazywane po wysłaniu odpowiedzi. */
    @Column(columnDefinition = "text")
    private String explanation;

    @Column(nullable = false)
    private int points;

    /** Dla NUMERIC: poprawna wartość tak, jak ją wpisał admin, np. "2,5" albo "1/3". */
    @Column(length = 64)
    private String numericAnswer;

    /** Dla NUMERIC: dopuszczalna różnica (puste = dokładnie ta wartość). */
    @Column(precision = 20, scale = 10)
    private BigDecimal numericTolerance;

    /** Odpowiedzi do wyboru albo, dla SHORT_TEXT, akceptowane odpowiedzi tekstowe. */
    @OneToMany(mappedBy = "question", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position ASC")
    @Builder.Default
    private List<QuizOption> options = new ArrayList<>();
}
