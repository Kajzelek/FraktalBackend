-- Quizy z zadaniami pod lekcjami. Quiz jest osobnym bytem (lesson_id może być pusty),
-- żeby później na tych samych tabelach zbudować próbne matury niezależne od lekcji.

CREATE TABLE quizzes (
    id uuid NOT NULL,
    lesson_id uuid,
    title character varying(255),
    created_at timestamp(6) without time zone,
    updated_at timestamp(6) without time zone,
    CONSTRAINT quizzes_pkey PRIMARY KEY (id),
    CONSTRAINT uk_quizzes_lesson_id UNIQUE (lesson_id),
    CONSTRAINT fk_quizzes_lesson FOREIGN KEY (lesson_id) REFERENCES lessons (id) ON DELETE CASCADE
);

CREATE TABLE quiz_questions (
    id uuid NOT NULL,
    quiz_id uuid NOT NULL,
    "position" integer NOT NULL,
    type character varying(32) NOT NULL,
    prompt text NOT NULL,
    explanation text,
    points integer NOT NULL,
    numeric_answer character varying(64),
    numeric_tolerance numeric(20, 10),
    CONSTRAINT quiz_questions_pkey PRIMARY KEY (id),
    CONSTRAINT fk_quiz_questions_quiz FOREIGN KEY (quiz_id) REFERENCES quizzes (id) ON DELETE CASCADE,
    CONSTRAINT quiz_questions_type_check CHECK (type IN ('SINGLE_CHOICE', 'MULTIPLE_CHOICE', 'NUMERIC', 'SHORT_TEXT'))
);
CREATE INDEX idx_quiz_questions_quiz_id ON quiz_questions (quiz_id);

-- Odpowiedzi do wyboru (SINGLE_CHOICE, MULTIPLE_CHOICE) albo akceptowane odpowiedzi tekstowe (SHORT_TEXT).
CREATE TABLE quiz_options (
    id uuid NOT NULL,
    question_id uuid NOT NULL,
    "position" integer NOT NULL,
    content text NOT NULL,
    correct boolean NOT NULL,
    CONSTRAINT quiz_options_pkey PRIMARY KEY (id),
    CONSTRAINT fk_quiz_options_question FOREIGN KEY (question_id) REFERENCES quiz_questions (id) ON DELETE CASCADE
);
CREATE INDEX idx_quiz_options_question_id ON quiz_options (question_id);

-- Każde podejście ucznia: wynik w chwili wysłania i jego odpowiedzi (JSON).
CREATE TABLE quiz_attempts (
    id uuid NOT NULL,
    quiz_id uuid NOT NULL,
    user_id uuid NOT NULL,
    score integer NOT NULL,
    max_score integer NOT NULL,
    answers text NOT NULL,
    submitted_at timestamp(6) without time zone NOT NULL,
    CONSTRAINT quiz_attempts_pkey PRIMARY KEY (id),
    CONSTRAINT fk_quiz_attempts_quiz FOREIGN KEY (quiz_id) REFERENCES quizzes (id) ON DELETE CASCADE,
    CONSTRAINT fk_quiz_attempts_user FOREIGN KEY (user_id) REFERENCES users (id)
);
CREATE INDEX idx_quiz_attempts_quiz_user ON quiz_attempts (quiz_id, user_id);
