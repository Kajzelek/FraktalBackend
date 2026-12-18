package org.example.fraktalbackend.model;

public enum QuizQuestionType {
    /** Jedna poprawna odpowiedź spośród kilku. */
    SINGLE_CHOICE,
    /** Dowolna liczba poprawnych odpowiedzi; zaliczone tylko przy dokładnie tych zaznaczonych. */
    MULTIPLE_CHOICE,
    /** Uczeń wpisuje liczbę (np. 2,5 albo 3/4); porównujemy wartości z tolerancją. */
    NUMERIC,
    /** Uczeń wpisuje krótki tekst; porównujemy z listą akceptowanych odpowiedzi (bez wielkości liter i spacji). */
    SHORT_TEXT;

    public boolean isChoice() {
        return this == SINGLE_CHOICE || this == MULTIPLE_CHOICE;
    }
}
