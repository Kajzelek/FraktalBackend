package org.example.fraktalbackend.config;

import java.math.BigDecimal;
import java.util.List;

/**
 * Przykładowe kursy do pracy lokalnej (profil dev). Treści są robocze, ale realistyczne,
 * żeby było widać katalog, stronę kursu i widok lekcji ze wzorami.
 * <p>
 * Wzory zapisujemy w LaTeX-u: $...$ w tekście, $$...$$ w osobnej linii (frontend renderuje je KaTeX-em).
 * W Javie każdy backslash trzeba podwoić, czyli \\frac w kodzie to \frac w bazie.
 */
final class DevSampleCourses {

    /** Wspólne, publiczne wideo testowe (CC0, MDN), żeby odtwarzacz miał co pokazać. */
    static final String SAMPLE_VIDEO_URL = "https://interactive-examples.mdn.mozilla.net/media/cc0-videos/flower.mp4";

    record LessonSeed(String title, int durationMinutes, boolean free, String description) {
    }

    record ChapterSeed(String title, List<LessonSeed> lessons) {
    }

    record CourseSeed(String title, String category, BigDecimal price, String description, List<ChapterSeed> chapters) {
    }

    private DevSampleCourses() {
    }

    static List<CourseSeed> all() {
        return List.of(basic(), extended());
    }

    private static LessonSeed free(String title, int minutes, String description) {
        return new LessonSeed(title, minutes, true, description.strip());
    }

    private static LessonSeed paid(String title, int minutes, String description) {
        return new LessonSeed(title, minutes, false, description.strip());
    }

    private static CourseSeed basic() {
        return new CourseSeed(
                "Matura podstawowa",
                "Matura podstawowa",
                new BigDecimal("349.00"),
                """
                Kompletne przygotowanie do matury z matematyki na poziomie podstawowym (formuła 2023). \
                Przechodzimy przez wszystkie działy z wymagań egzaminacyjnych: od potęg i logarytmów, przez funkcje \
                i ciągi, aż po geometrię i prawdopodobieństwo. Każda lekcja to krótkie wideo z teorią, \
                rozwiązane zadania maturalne i najważniejsze wzory zebrane w jednym miejscu. \
                Dostęp do kursu jest dożywotni.""",
                List.of(
                        new ChapterSeed("Liczby rzeczywiste", List.of(
                                free("Potęgi i pierwiastki", 22, """
                                        Zaczynamy od praw działań na potęgach. Dla $a > 0$ oraz dowolnych wykładników $m, n$:
                                        $$a^m \\cdot a^n = a^{m+n}, \\qquad \\frac{a^m}{a^n} = a^{m-n}, \\qquad (a^m)^n = a^{m \\cdot n}$$
                                        Pierwiastek to potęga o wykładniku wymiernym: $\\sqrt[n]{a^m} = a^{\\frac{m}{n}}$.
                                        Przykład z matury: $\\dfrac{2^{10} \\cdot 4^{3}}{8^{5}} = \\dfrac{2^{10} \\cdot 2^{6}}{2^{15}} = 2$.
                                        """),
                                paid("Logarytmy", 28, """
                                        Logarytm odpowiada na pytanie, do jakiej potęgi podnieść podstawę, żeby otrzymać liczbę:
                                        $$\\log_a b = c \\iff a^c = b, \\qquad a > 0,\\ a \\neq 1,\\ b > 0$$
                                        Najważniejsze wzory: $\\log_a (xy) = \\log_a x + \\log_a y$ oraz $\\log_a x^k = k \\log_a x$.
                                        Na koniec liczymy typowe zadanie: $\\log_3 54 - \\log_3 2 = \\log_3 27 = 3$.
                                        """),
                                paid("Procenty i błąd przybliżenia", 19, """
                                        Procent składany i podwyżki o kilka procent pod rząd to klasyk matury:
                                        $$K_n = K_0 \\left(1 + \\frac{p}{100}\\right)^n$$
                                        Uczymy się też liczyć błąd bezwzględny $|x - x_0|$ i względny $\\dfrac{|x - x_0|}{|x|} \\cdot 100\\%$.
                                        """)
                        )),
                        new ChapterSeed("Wyrażenia algebraiczne i równania", List.of(
                                free("Wzory skróconego mnożenia", 17, """
                                        Trzy wzory, które przydają się w niemal każdym zadaniu:
                                        $$(a+b)^2 = a^2 + 2ab + b^2, \\qquad (a-b)^2 = a^2 - 2ab + b^2, \\qquad a^2 - b^2 = (a-b)(a+b)$$
                                        Pokazujemy, jak dzięki nim usuwać niewymierność z mianownika, np. $\\dfrac{1}{\\sqrt{3} - 1} = \\dfrac{\\sqrt{3} + 1}{2}$.
                                        """),
                                paid("Równania i nierówności liniowe", 24, """
                                        Rozwiązujemy równania postaci $ax + b = 0$ i nierówności, pamiętając o zmianie znaku przy mnożeniu przez liczbę ujemną.
                                        Przykład: $-2x + 5 \\geq 11 \\iff x \\leq -3$, czyli $x \\in (-\\infty, -3]$.
                                        """),
                                paid("Układy równań", 26, """
                                        Metoda podstawiania i przeciwnych współczynników na przykładzie układu
                                        $$\\begin{cases} 2x + y = 7 \\\\ x - y = 2 \\end{cases}$$
                                        którego rozwiązaniem jest para $x = 3$, $y = 1$. Omawiamy też interpretację geometryczną: punkt przecięcia dwóch prostych.
                                        """)
                        )),
                        new ChapterSeed("Funkcje", List.of(
                                paid("Funkcja liniowa", 31, """
                                        Funkcja liniowa ma wzór $f(x) = ax + b$, gdzie $a$ to współczynnik kierunkowy, a $b$ to punkt przecięcia z osią $OY$.
                                        Współczynnik kierunkowy prostej przez punkty $A = (x_1, y_1)$ i $B = (x_2, y_2)$:
                                        $$a = \\frac{y_2 - y_1}{x_2 - x_1}$$
                                        Proste są równoległe, gdy $a_1 = a_2$, i prostopadłe, gdy $a_1 \\cdot a_2 = -1$.
                                        """),
                                paid("Funkcja kwadratowa", 42, """
                                        Postać ogólna $f(x) = ax^2 + bx + c$, gdzie $a \\neq 0$. Miejsca zerowe liczymy z wyróżnika:
                                        $$\\Delta = b^2 - 4ac, \\qquad x_{1,2} = \\frac{-b \\pm \\sqrt{\\Delta}}{2a}$$
                                        Wierzchołek paraboli to $W = (p, q)$, gdzie $p = -\\dfrac{b}{2a}$ i $q = -\\dfrac{\\Delta}{4a}$.
                                        Postać kanoniczna: $f(x) = a(x - p)^2 + q$.
                                        """)
                        )),
                        new ChapterSeed("Ciągi", List.of(
                                paid("Ciąg arytmetyczny", 23, """
                                        Każdy kolejny wyraz powstaje przez dodanie tej samej różnicy $r$:
                                        $$a_n = a_1 + (n-1)r, \\qquad S_n = \\frac{a_1 + a_n}{2} \\cdot n$$
                                        Przykład: suma liczb od $1$ do $100$ to $S_{100} = \\dfrac{1 + 100}{2} \\cdot 100 = 5050$.
                                        """),
                                paid("Ciąg geometryczny", 25, """
                                        Kolejne wyrazy mnożymy przez iloraz $q$:
                                        $$a_n = a_1 \\cdot q^{n-1}, \\qquad S_n = a_1 \\cdot \\frac{1 - q^n}{1 - q} \\quad (q \\neq 1)$$
                                        Trzy liczby $a, b, c$ tworzą ciąg geometryczny, gdy $b^2 = a \\cdot c$.
                                        """)
                        )),
                        new ChapterSeed("Geometria", List.of(
                                paid("Trygonometria w trójkącie prostokątnym", 27, """
                                        W trójkącie prostokątnym o przyprostokątnych $a, b$ i przeciwprostokątnej $c$:
                                        $$\\sin\\alpha = \\frac{a}{c}, \\qquad \\cos\\alpha = \\frac{b}{c}, \\qquad \\operatorname{tg}\\alpha = \\frac{a}{b}$$
                                        Jedynka trygonometryczna $\\sin^2\\alpha + \\cos^2\\alpha = 1$ pozwala z jednej funkcji wyliczyć pozostałe.
                                        """),
                                paid("Pola figur płaskich", 29, """
                                        Zbieramy wzory na pola: trójkąt $P = \\dfrac{1}{2} a h$, trapez $P = \\dfrac{a + b}{2} \\cdot h$, koło $P = \\pi r^2$.
                                        Pole trójkąta z dwóch boków i kąta między nimi:
                                        $$P = \\frac{1}{2} ab \\sin\\gamma$$
                                        """)
                        )),
                        new ChapterSeed("Statystyka i prawdopodobieństwo", List.of(
                                paid("Średnia, mediana i dominanta", 18, """
                                        Średnia arytmetyczna $\\bar{x} = \\dfrac{x_1 + x_2 + \\ldots + x_n}{n}$, mediana to wartość środkowa uporządkowanych danych,
                                        a dominanta to wartość występująca najczęściej. Liczymy też średnią ważoną z tabeli częstości.
                                        """),
                                paid("Prawdopodobieństwo klasyczne", 30, """
                                        Gdy wszystkie wyniki są jednakowo prawdopodobne:
                                        $$P(A) = \\frac{|A|}{|\\Omega|}$$
                                        Przykład: rzucamy dwa razy kostką. Szansa, że suma oczek wynosi $7$, to $\\dfrac{6}{36} = \\dfrac{1}{6}$.
                                        """)
                        ))
                )
        );
    }

    private static CourseSeed extended() {
        return new CourseSeed(
                "Matura rozszerzona",
                "Matura rozszerzona",
                new BigDecimal("499.00"),
                """
                Kurs dla osób, które zdają matematykę na poziomie rozszerzonym i celują w wysoki wynik. \
                Omawiamy wartość bezwzględną, wielomiany, trygonometrię, granice, pochodne z zadaniami \
                optymalizacyjnymi, geometrię analityczną oraz kombinatorykę i prawdopodobieństwo warunkowe. \
                Do każdej lekcji dołączone są pełne rozwiązania zadań z arkuszy CKE. Dostęp do kursu jest dożywotni.""",
                List.of(
                        new ChapterSeed("Wartość bezwzględna i wielomiany", List.of(
                                free("Równania i nierówności z wartością bezwzględną", 34, """
                                        Wartość bezwzględna to odległość od zera na osi liczbowej:
                                        $$|x| = \\begin{cases} x, & x \\geq 0 \\\\ -x, & x < 0 \\end{cases}$$
                                        Rozwiązujemy metodą przedziałów, np. $|x - 2| + |x + 1| = 5 \\iff x \\in \\{-2, 3\\}$.
                                        """),
                                paid("Twierdzenie Bézouta i dzielenie wielomianów", 36, """
                                        Liczba $a$ jest pierwiastkiem wielomianu $W(x)$ wtedy i tylko wtedy, gdy $W(x)$ dzieli się przez $(x - a)$.
                                        Reszta z dzielenia $W(x)$ przez $(x - a)$ jest równa $W(a)$.
                                        Przykład: $W(x) = x^3 - 6x^2 + 11x - 6 = (x - 1)(x - 2)(x - 3)$.
                                        """)
                        )),
                        new ChapterSeed("Trygonometria", List.of(
                                paid("Wzory na sumę i różnicę kątów", 33, """
                                        Kluczowe tożsamości poziomu rozszerzonego:
                                        $$\\sin(\\alpha \\pm \\beta) = \\sin\\alpha\\cos\\beta \\pm \\cos\\alpha\\sin\\beta$$
                                        $$\\cos 2\\alpha = \\cos^2\\alpha - \\sin^2\\alpha = 1 - 2\\sin^2\\alpha$$
                                        Wykorzystujemy je do dowodzenia tożsamości i upraszczania wyrażeń.
                                        """),
                                paid("Równania trygonometryczne", 38, """
                                        Rozwiązujemy równania z okresowością, np.
                                        $$\\sin x = \\frac{1}{2} \\iff x = \\frac{\\pi}{6} + 2k\\pi \\ \\lor\\ x = \\frac{5\\pi}{6} + 2k\\pi, \\quad k \\in \\mathbb{Z}$$
                                        Uczymy się też wybierać rozwiązania z zadanego przedziału, np. $x \\in [0, 2\\pi]$.
                                        """)
                        )),
                        new ChapterSeed("Ciągi i granice", List.of(
                                paid("Granica ciągu", 29, """
                                        Liczymy granice ilorazów wielomianów, dzieląc licznik i mianownik przez najwyższą potęgę $n$:
                                        $$\\lim_{n \\to \\infty} \\frac{3n^2 + 1}{2n^2 - n} = \\frac{3}{2}$$
                                        Omawiamy też granice niewłaściwe, np. $\\lim_{n \\to \\infty} (n^2 - n) = +\\infty$.
                                        """),
                                paid("Szereg geometryczny", 24, """
                                        Suma nieskończonego ciągu geometrycznego istnieje, gdy $|q| < 1$:
                                        $$S = \\frac{a_1}{1 - q}$$
                                        Przykład: $0{,}(3) = \\dfrac{3}{10} + \\dfrac{3}{100} + \\ldots = \\dfrac{\\frac{3}{10}}{1 - \\frac{1}{10}} = \\dfrac{1}{3}$.
                                        """)
                        )),
                        new ChapterSeed("Rachunek różniczkowy", List.of(
                                free("Pochodna funkcji", 40, """
                                        Pochodna mówi, jak szybko zmienia się funkcja. Definicja:
                                        $$f'(x_0) = \\lim_{h \\to 0} \\frac{f(x_0 + h) - f(x_0)}{h}$$
                                        Najważniejsze wzory: $(x^n)' = n x^{n-1}$, $(f \\cdot g)' = f'g + fg'$ oraz $\\left(\\dfrac{f}{g}\\right)' = \\dfrac{f'g - fg'}{g^2}$.
                                        Styczna do wykresu w punkcie $x_0$: $y = f'(x_0)(x - x_0) + f(x_0)$.
                                        """),
                                paid("Zadania optymalizacyjne", 45, """
                                        Szukamy największej lub najmniejszej wartości, badając znak pochodnej.
                                        Przykład: z kartonu $30 \\times 30$ cm wycinamy w rogach kwadraty o boku $x$ i składamy pudełko. Objętość:
                                        $$V(x) = x(30 - 2x)^2, \\qquad x \\in (0, 15)$$
                                        Z warunku $V'(x) = 0$ dostajemy $x = 5$, a największa objętość to $V(5) = 2000\\ \\text{cm}^3$.
                                        """)
                        )),
                        new ChapterSeed("Geometria analityczna", List.of(
                                paid("Okrąg i prosta w układzie współrzędnych", 32, """
                                        Równanie okręgu o środku $S = (a, b)$ i promieniu $r$:
                                        $$(x - a)^2 + (y - b)^2 = r^2$$
                                        Badamy położenie prostej względem okręgu, porównując odległość środka od prostej z promieniem.
                                        """),
                                paid("Odległość punktu od prostej", 21, """
                                        Odległość punktu $P = (x_0, y_0)$ od prostej $Ax + By + C = 0$:
                                        $$d = \\frac{|Ax_0 + By_0 + C|}{\\sqrt{A^2 + B^2}}$$
                                        Przykład: odległość punktu $(1, 2)$ od prostej $3x + 4y - 1 = 0$ wynosi $d = \\dfrac{|3 + 8 - 1|}{5} = 2$.
                                        """)
                        )),
                        new ChapterSeed("Kombinatoryka i prawdopodobieństwo", List.of(
                                paid("Permutacje, wariacje i kombinacje", 35, """
                                        Liczba sposobów wyboru $k$ elementów z $n$ bez uwzględniania kolejności:
                                        $$\\binom{n}{k} = \\frac{n!}{k!\\,(n - k)!}$$
                                        Przykład: z klasy liczącej $25$ osób delegację trzyosobową można wybrać na $\\binom{25}{3} = 2300$ sposobów.
                                        """),
                                paid("Schemat Bernoulliego i prawdopodobieństwo warunkowe", 39, """
                                        Prawdopodobieństwo dokładnie $k$ sukcesów w $n$ próbach, gdy sukces ma prawdopodobieństwo $p$:
                                        $$P(S_n = k) = \\binom{n}{k} p^k (1 - p)^{n - k}$$
                                        Prawdopodobieństwo warunkowe: $P(A \\mid B) = \\dfrac{P(A \\cap B)}{P(B)}$, a do zadań wieloetapowych używamy wzoru na prawdopodobieństwo całkowite.
                                        """)
                        ))
                )
        );
    }
}
