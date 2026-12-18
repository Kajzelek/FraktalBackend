package org.example.fraktalbackend.config;

import org.example.fraktalbackend.dto.quiz.AdminQuizOptionRequest;
import org.example.fraktalbackend.dto.quiz.AdminQuizQuestionRequest;
import org.example.fraktalbackend.dto.quiz.AdminQuizRequest;
import org.example.fraktalbackend.model.QuizQuestionType;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

/**
 * Przykładowe quizy do lekcji z {@link DevSampleCourses} (profil dev). Są w obu kursach, w lekcjach
 * darmowych i płatnych, i pokazują wszystkie cztery typy zadań.
 * <p>
 * Jak w lekcjach: wzory w LaTeX-u, a w Javie każdy backslash podwajamy (\\frac w kodzie to \frac w bazie).
 */
final class DevSampleQuizzes {

    record QuizSeed(String courseTitle, String lessonTitle, AdminQuizRequest quiz) {
    }

    private DevSampleQuizzes() {
    }

    static List<QuizSeed> all() {
        return List.of(
                // ---------- Matura podstawowa ----------
                new QuizSeed("Matura podstawowa", "Potęgi i pierwiastki", quiz(
                        single("Liczba $\\dfrac{2^{10} \\cdot 4^{3}}{8^{5}}$ jest równa",
                                "Sprowadzamy wszystko do podstawy $2$: $4^3 = 2^6$ i $8^5 = 2^{15}$, więc $\\dfrac{2^{10} \\cdot 2^{6}}{2^{15}} = 2^{10 + 6 - 15} = 2^1 = 2$.",
                                1, "+$2$", "$4$", "$\\frac{1}{2}$", "$8$"),
                        numeric("Oblicz $\\sqrt[3]{27} \\cdot 9^{\\frac{1}{2}}$.",
                                "$\\sqrt[3]{27} = 3$ oraz $9^{\\frac{1}{2}} = \\sqrt{9} = 3$, więc wynik to $3 \\cdot 3 = 9$.",
                                1, "9", null),
                        multiple("Które równości są prawdziwe dla każdej liczby $a > 0$? Zaznacz wszystkie poprawne.",
                                "$a^2 \\cdot a^3 = a^{2+3} = a^5$, $\\dfrac{a^6}{a^2} = a^{6-2} = a^4$ oraz $\\sqrt{a^6} = a^{\\frac{6}{2}} = a^3$. "
                                        + "Natomiast $(a^2)^3 = a^{2 \\cdot 3} = a^6$, a nie $a^5$.",
                                2, "+$a^2 \\cdot a^3 = a^5$", "$(a^2)^3 = a^5$", "+$\\dfrac{a^6}{a^2} = a^4$", "+$\\sqrt{a^6} = a^3$"),
                        text("Zapisz $\\sqrt[5]{a^2}$ (dla $a > 0$) jako potęgę liczby $a$. Wpisz wynik w postaci a^(m/n).",
                                "Pierwiastek stopnia $n$ to potęga o wykładniku $\\frac{1}{n}$: $\\sqrt[5]{a^2} = a^{\\frac{2}{5}}$.",
                                1, "a^(2/5)", "a^{2/5}", "a^{\\frac{2}{5}}", "a^0,4", "a^(0,4)", "a^{0,4}")
                )),
                new QuizSeed("Matura podstawowa", "Logarytmy", quiz(
                        numeric("Oblicz $\\log_3 54 - \\log_3 2$.",
                                "Różnica logarytmów to logarytm ilorazu: $\\log_3 \\dfrac{54}{2} = \\log_3 27 = 3$, bo $3^3 = 27$.",
                                1, "3", null),
                        single("Liczba $\\log_2 \\dfrac{1}{8}$ jest równa",
                                "$\\dfrac{1}{8} = 2^{-3}$, więc $\\log_2 \\dfrac{1}{8} = -3$.",
                                1, "+$-3$", "$3$", "$\\frac{1}{3}$", "$-\\frac{1}{3}$"),
                        numeric("Oblicz $2\\log_5 10 - \\log_5 4$.",
                                "$2\\log_5 10 = \\log_5 100$, więc $\\log_5 100 - \\log_5 4 = \\log_5 25 = 2$.",
                                1, "2", null)
                )),
                new QuizSeed("Matura podstawowa", "Wzory skróconego mnożenia", quiz(
                        single("Wyrażenie $(2x - 3)^2$ jest równe",
                                "Ze wzoru $(a-b)^2 = a^2 - 2ab + b^2$: $(2x)^2 - 2 \\cdot 2x \\cdot 3 + 3^2 = 4x^2 - 12x + 9$.",
                                1, "+$4x^2 - 12x + 9$", "$4x^2 - 9$", "$4x^2 + 12x + 9$", "$2x^2 - 12x + 9$"),
                        numeric("Oblicz bez kalkulatora $101^2 - 99^2$.",
                                "Różnica kwadratów: $101^2 - 99^2 = (101 - 99)(101 + 99) = 2 \\cdot 200 = 400$.",
                                1, "400", null),
                        text("Usuń niewymierność z mianownika: $\\dfrac{2}{\\sqrt{3} - 1}$. Pierwiastek wpisz jako sqrt(...), np. sqrt(2)+5.",
                                "Mnożymy licznik i mianownik przez $\\sqrt{3} + 1$: $\\dfrac{2(\\sqrt{3} + 1)}{3 - 1} = \\sqrt{3} + 1$.",
                                2, "sqrt(3)+1", "1+sqrt(3)", "\\sqrt{3}+1", "1+\\sqrt{3}", "√3+1", "1+√3")
                )),
                new QuizSeed("Matura podstawowa", "Funkcja kwadratowa", quiz(
                        numeric("Podaj pierwszą współrzędną wierzchołka paraboli $f(x) = x^2 - 6x + 5$.",
                                "$p = -\\dfrac{b}{2a} = -\\dfrac{-6}{2} = 3$.",
                                1, "3", null),
                        multiple("Które liczby są miejscami zerowymi funkcji $f(x) = x^2 - 6x + 5$?",
                                "$\\Delta = 36 - 20 = 16$, $\\sqrt{\\Delta} = 4$, więc $x_1 = \\dfrac{6 - 4}{2} = 1$ i $x_2 = \\dfrac{6 + 4}{2} = 5$.",
                                1, "+$1$", "+$5$", "$-1$", "$-5$"),
                        single("Zbiorem wartości funkcji $f(x) = -2(x - 1)^2 + 3$ jest",
                                "Postać kanoniczna daje wierzchołek $W = (1, 3)$. Współczynnik $a = -2 < 0$, więc ramiona są skierowane w dół i $f(x) \\le 3$.",
                                1, "+$(-\\infty, 3]$", "$[3, +\\infty)$", "$(-\\infty, 1]$", "$\\mathbb{R}$")
                )),

                // ---------- Matura rozszerzona ----------
                new QuizSeed("Matura rozszerzona", "Równania i nierówności z wartością bezwzględną", quiz(
                        multiple("Zaznacz wszystkie rozwiązania równania $|x - 2| = 5$.",
                                "$x - 2 = 5$ albo $x - 2 = -5$, czyli $x = 7$ lub $x = -3$.",
                                1, "+$7$", "+$-3$", "$3$", "$-7$"),
                        single("Zbiorem rozwiązań nierówności $|2x + 1| < 3$ jest",
                                "$-3 < 2x + 1 < 3 \\iff -4 < 2x < 2 \\iff -2 < x < 1$.",
                                1, "+$(-2, 1)$", "$(-1, 2)$", "$(-\\infty, -2) \\cup (1, +\\infty)$", "$[-2, 1]$"),
                        numeric("Ile liczb całkowitych spełnia nierówność $|x - 1| \\le 3$?",
                                "$-3 \\le x - 1 \\le 3 \\iff -2 \\le x \\le 4$. Liczby całkowite od $-2$ do $4$ to $7$ liczb.",
                                1, "7", null)
                )),
                new QuizSeed("Matura rozszerzona", "Pochodna funkcji", quiz(
                        single("Pochodną funkcji $f(x) = x^3 - 2x$ jest",
                                "$(x^n)' = n x^{n-1}$, więc $f'(x) = 3x^2 - 2$.",
                                1, "+$f'(x) = 3x^2 - 2$", "$f'(x) = 3x^2 - 2x$", "$f'(x) = x^2 - 2$", "$f'(x) = 3x - 2$"),
                        numeric("Dla $f(x) = x^3 - 3x^2$ oblicz $f'(2)$.",
                                "$f'(x) = 3x^2 - 6x$, więc $f'(2) = 12 - 12 = 0$. W $x = 2$ funkcja ma minimum lokalne.",
                                1, "0", null),
                        numeric("Oblicz współczynnik kierunkowy stycznej do wykresu $f(x) = \\sqrt{x}$ w punkcie $x_0 = 2$. "
                                        + "Wynik podaj w zaokrągleniu do $0{,}01$.",
                                "$f'(x) = \\dfrac{1}{2\\sqrt{x}}$, więc $f'(2) = \\dfrac{1}{2\\sqrt{2}} = \\dfrac{\\sqrt{2}}{4} \\approx 0{,}35$.",
                                2, "0,35", new BigDecimal("0.01"))
                )),
                new QuizSeed("Matura rozszerzona", "Granica ciągu", quiz(
                        numeric("Oblicz $\\displaystyle\\lim_{n \\to \\infty} \\frac{3n^2 + 1}{n^2 - 5}$.",
                                "Dzielimy licznik i mianownik przez $n^2$: $\\dfrac{3 + \\frac{1}{n^2}}{1 - \\frac{5}{n^2}} \\to \\dfrac{3}{1} = 3$.",
                                1, "3", null),
                        single("Granica $\\displaystyle\\lim_{n \\to \\infty} \\left(\\sqrt{n^2 + n} - n\\right)$ jest równa",
                                "Mnożymy przez sprzężenie: $\\dfrac{n}{\\sqrt{n^2 + n} + n} = \\dfrac{1}{\\sqrt{1 + \\frac{1}{n}} + 1} \\to \\dfrac{1}{2}$.",
                                2, "+$\\frac{1}{2}$", "$0$", "$1$", "$+\\infty$")
                ))
        );
    }

    private static AdminQuizRequest quiz(Question... questions) {
        return new AdminQuizRequest(null, Arrays.stream(questions).map(Question::request).toList());
    }

    /** Odpowiedzi z „+” na początku są poprawne. */
    private static Question single(String prompt, String explanation, int points, String... options) {
        return choice(QuizQuestionType.SINGLE_CHOICE, prompt, explanation, points, options);
    }

    private static Question multiple(String prompt, String explanation, int points, String... options) {
        return choice(QuizQuestionType.MULTIPLE_CHOICE, prompt, explanation, points, options);
    }

    private static Question choice(QuizQuestionType type, String prompt, String explanation, int points, String... options) {
        List<AdminQuizOptionRequest> parsed = Arrays.stream(options)
                .map(option -> option.startsWith("+")
                        ? new AdminQuizOptionRequest(null, option.substring(1), true)
                        : new AdminQuizOptionRequest(null, option, false))
                .toList();
        return new Question(new AdminQuizQuestionRequest(null, type, prompt, explanation, points, parsed, null, null, null));
    }

    private static Question numeric(String prompt, String explanation, int points, String answer, BigDecimal tolerance) {
        return new Question(new AdminQuizQuestionRequest(
                null, QuizQuestionType.NUMERIC, prompt, explanation, points, null, answer, tolerance, null));
    }

    private static Question text(String prompt, String explanation, int points, String... acceptedAnswers) {
        return new Question(new AdminQuizQuestionRequest(
                null, QuizQuestionType.SHORT_TEXT, prompt, explanation, points, null, null, null, List.of(acceptedAnswers)));
    }

    private record Question(AdminQuizQuestionRequest request) {
    }
}
