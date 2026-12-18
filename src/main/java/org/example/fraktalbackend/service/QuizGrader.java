package org.example.fraktalbackend.service;

import org.example.fraktalbackend.model.QuizOption;
import org.example.fraktalbackend.model.QuizQuestion;

import java.math.BigDecimal;
import java.math.MathContext;
import java.text.Normalizer;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Sprawdzanie odpowiedzi (zawsze po stronie serwera). Zadanie jest zaliczone w całości albo wcale,
 * tak jak zadania zamknięte na maturze.
 */
public final class QuizGrader {
    /** Margines na błędy zaokrągleń, np. gdy poprawna odpowiedź to 1/3, a uczeń wpisze 1/3. */
    private static final BigDecimal EPSILON = new BigDecimal("0.000000001");
    private static final Pattern LATEX_FRACTION = Pattern.compile("^(-?)\\\\[dt]?frac\\{([^{}]+)}\\{([^{}]+)}$");
    private static final Locale POLISH = Locale.forLanguageTag("pl");

    private QuizGrader() {
    }

    public static boolean isCorrect(QuizQuestion question, Collection<UUID> selectedOptionIds, String value) {
        return switch (question.getType()) {
            case SINGLE_CHOICE, MULTIPLE_CHOICE -> {
                Set<UUID> selected = selectedOptionIds == null ? Set.of() : new HashSet<>(selectedOptionIds);
                yield !selected.isEmpty() && selected.equals(new HashSet<>(correctOptionIds(question)));
            }
            case NUMERIC -> {
                Optional<BigDecimal> expected = parseNumber(question.getNumericAnswer());
                Optional<BigDecimal> given = parseNumber(value);
                if (expected.isEmpty() || given.isEmpty()) {
                    yield false;
                }
                BigDecimal tolerance = question.getNumericTolerance() == null
                        ? BigDecimal.ZERO
                        : question.getNumericTolerance().abs();
                yield expected.get().subtract(given.get()).abs().compareTo(tolerance.add(EPSILON)) <= 0;
            }
            case SHORT_TEXT -> {
                String normalized = normalizeText(value);
                yield !normalized.isEmpty() && question.getOptions().stream()
                        .map(option -> normalizeText(option.getContent()))
                        .anyMatch(normalized::equals);
            }
        };
    }

    public static List<UUID> correctOptionIds(QuizQuestion question) {
        return question.getOptions().stream()
                .filter(QuizOption::isCorrect)
                .map(QuizOption::getId)
                .toList();
    }

    /**
     * Liczba wpisana przez ucznia albo admina: "2,5", "-3", "3/4", "−1,25", "\frac{1}{3}", "1 000".
     */
    public static Optional<BigDecimal> parseNumber(String raw) {
        if (raw == null) {
            return Optional.empty();
        }
        String text = Normalizer.normalize(raw, Normalizer.Form.NFKC)
                .replaceAll("[\\s$]", "")
                .replace('−', '-')
                .replace('–', '-')
                .replace(',', '.');
        if (text.isEmpty()) {
            return Optional.empty();
        }
        Matcher latex = LATEX_FRACTION.matcher(text);
        if (latex.matches()) {
            text = latex.group(1) + latex.group(2) + "/" + latex.group(3);
        }
        try {
            String[] parts = text.split("/", -1);
            if (parts.length == 1) {
                return Optional.of(new BigDecimal(parts[0]));
            }
            if (parts.length == 2) {
                BigDecimal denominator = new BigDecimal(parts[1]);
                if (denominator.signum() == 0) {
                    return Optional.empty();
                }
                return Optional.of(new BigDecimal(parts[0]).divide(denominator, MathContext.DECIMAL128));
            }
        } catch (NumberFormatException ignored) {
            // Niepoprawny zapis liczby traktujemy jak brak odpowiedzi.
        }
        return Optional.empty();
    }

    /** Krótka odpowiedź tekstowa bez znaczenia wielkości liter, spacji i znaków $ wokół wzoru. */
    public static String normalizeText(String raw) {
        if (raw == null) {
            return "";
        }
        return Normalizer.normalize(raw, Normalizer.Form.NFKC)
                .toLowerCase(POLISH)
                .replaceAll("[\\s$]", "")
                .replace('−', '-')
                .replace('–', '-')
                .replace(',', '.');
    }
}
