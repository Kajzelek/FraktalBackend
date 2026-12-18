package org.example.fraktalbackend.service;

import org.example.fraktalbackend.model.QuizOption;
import org.example.fraktalbackend.model.QuizQuestion;
import org.example.fraktalbackend.model.QuizQuestionType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class QuizGraderTest {

    @Test
    void parsesNumbersTheWayStudentsWriteThem() {
        assertThat(QuizGrader.parseNumber("2,5")).contains(new BigDecimal("2.5"));
        assertThat(QuizGrader.parseNumber(" −3 ")).contains(new BigDecimal("-3"));
        assertThat(QuizGrader.parseNumber("1 000")).contains(new BigDecimal("1000"));
        assertThat(QuizGrader.parseNumber("3/4").orElseThrow()).isEqualByComparingTo("0.75");
        assertThat(QuizGrader.parseNumber("-\\frac{1}{2}").orElseThrow()).isEqualByComparingTo("-0.5");
        assertThat(QuizGrader.parseNumber("$\\dfrac{3}{4}$").orElseThrow()).isEqualByComparingTo("0.75");
        assertThat(QuizGrader.parseNumber("1/0")).isEmpty();
        assertThat(QuizGrader.parseNumber("abc")).isEmpty();
        assertThat(QuizGrader.parseNumber("")).isEmpty();
    }

    @Test
    void numericAnswerAcceptsEquivalentFormsAndTolerance() {
        QuizQuestion third = numeric("1/3", null);
        assertThat(QuizGrader.isCorrect(third, null, "1/3")).isTrue();
        assertThat(QuizGrader.isCorrect(third, null, "2/6")).isTrue();
        assertThat(QuizGrader.isCorrect(third, null, "0,33")).isFalse();

        QuizQuestion approx = numeric("0,35", new BigDecimal("0.01"));
        assertThat(QuizGrader.isCorrect(approx, null, "0,354")).isTrue();
        assertThat(QuizGrader.isCorrect(approx, null, "0.36")).isTrue();
        assertThat(QuizGrader.isCorrect(approx, null, "0,37")).isFalse();
        assertThat(QuizGrader.isCorrect(approx, null, null)).isFalse();
    }

    @Test
    void choiceQuestionNeedsExactlyTheCorrectOptions() {
        QuizQuestion question = QuizQuestion.builder().type(QuizQuestionType.MULTIPLE_CHOICE).build();
        QuizOption a = option(question, "1", true);
        QuizOption b = option(question, "5", true);
        QuizOption c = option(question, "-1", false);
        question.getOptions().addAll(List.of(a, b, c));

        assertThat(QuizGrader.isCorrect(question, List.of(b.getId(), a.getId()), null)).isTrue();
        assertThat(QuizGrader.isCorrect(question, List.of(a.getId()), null)).isFalse();
        assertThat(QuizGrader.isCorrect(question, List.of(a.getId(), b.getId(), c.getId()), null)).isFalse();
        assertThat(QuizGrader.isCorrect(question, List.of(), null)).isFalse();
    }

    @Test
    void shortTextIgnoresCaseSpacesAndDollarSigns() {
        QuizQuestion question = QuizQuestion.builder().type(QuizQuestionType.SHORT_TEXT).build();
        question.getOptions().add(option(question, "sqrt(3)+1", true));
        question.getOptions().add(option(question, "a^(2/5)", true));

        assertThat(QuizGrader.isCorrect(question, null, " SQRT(3) + 1 ")).isTrue();
        assertThat(QuizGrader.isCorrect(question, null, "$a^(2/5)$")).isTrue();
        assertThat(QuizGrader.isCorrect(question, null, "sqrt(3)-1")).isFalse();
        assertThat(QuizGrader.isCorrect(question, null, "  ")).isFalse();
    }

    private static QuizQuestion numeric(String answer, BigDecimal tolerance) {
        return QuizQuestion.builder()
                .type(QuizQuestionType.NUMERIC)
                .numericAnswer(answer)
                .numericTolerance(tolerance)
                .build();
    }

    private static QuizOption option(QuizQuestion question, String content, boolean correct) {
        return QuizOption.builder().id(UUID.randomUUID()).question(question).content(content).correct(correct).build();
    }
}
