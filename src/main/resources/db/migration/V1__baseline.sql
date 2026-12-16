-- Schemat bazy w stanie sprzed wprowadzenia Flyway (wygenerowany wcześniej przez Hibernate, ddl-auto=update).
-- Istniejące bazy dostają ten krok oznaczony jako wykonany (spring.flyway.baseline-on-migrate=true),
-- a nowe, puste bazy są tworzone od zera tym skryptem.

CREATE TABLE users (
    id uuid NOT NULL,
    created_at timestamp(6) without time zone,
    email character varying(255),
    first_name character varying(255),
    last_name character varying(255),
    nickname character varying(255),
    password character varying(255),
    role character varying(255),
    username character varying(255),
    CONSTRAINT users_pkey PRIMARY KEY (id),
    CONSTRAINT users_role_check CHECK (role IN ('ROLE_STUDENT', 'ROLE_ADMIN'))
);

CREATE TABLE courses (
    id uuid NOT NULL,
    category character varying(255),
    created_at timestamp(6) without time zone,
    description character varying(255),
    price double precision,
    published boolean NOT NULL,
    thumbnail_url character varying(255),
    title character varying(255),
    author_id uuid NOT NULL,
    CONSTRAINT courses_pkey PRIMARY KEY (id),
    CONSTRAINT fkhbo41uaq9qyi5ora71hq2oyah FOREIGN KEY (author_id) REFERENCES users (id)
);

CREATE TABLE chapters (
    id uuid NOT NULL,
    "position" integer,
    title character varying(255),
    course_id uuid NOT NULL,
    CONSTRAINT chapters_pkey PRIMARY KEY (id),
    CONSTRAINT fk6h1m0nrtdwj37570c0sp2tdcs FOREIGN KEY (course_id) REFERENCES courses (id)
);

CREATE TABLE lessons (
    id uuid NOT NULL,
    description character varying(255),
    duration_minutes integer,
    is_free boolean NOT NULL,
    pdf_url character varying(255),
    "position" integer,
    title character varying(255),
    video_url character varying(255),
    chapter_id uuid NOT NULL,
    CONSTRAINT lessons_pkey PRIMARY KEY (id),
    CONSTRAINT fkmb78vk1f2oljr16oj1hpo45ma FOREIGN KEY (chapter_id) REFERENCES chapters (id)
);

CREATE TABLE lesson_materials (
    id uuid NOT NULL,
    duration_seconds integer,
    "position" integer,
    provider character varying(255),
    provider_asset_id character varying(255),
    status character varying(255),
    thumbnail_url character varying(255),
    title character varying(255),
    type character varying(255),
    url character varying(255),
    lesson_id uuid NOT NULL,
    CONSTRAINT lesson_materials_pkey PRIMARY KEY (id),
    CONSTRAINT fksn49ce56knhroixcjqheaphvb FOREIGN KEY (lesson_id) REFERENCES lessons (id),
    CONSTRAINT lesson_materials_provider_check CHECK (provider IN ('EXTERNAL_URL', 'CLOUDFLARE_STREAM')),
    CONSTRAINT lesson_materials_status_check CHECK (status IN ('READY', 'PROCESSING', 'FAILED')),
    CONSTRAINT lesson_materials_type_check CHECK (type IN ('VIDEO', 'PDF', 'LINK', 'ATTACHMENT'))
);

CREATE TABLE lesson_progress (
    id uuid NOT NULL,
    completed boolean NOT NULL,
    completed_at timestamp(6) without time zone,
    lesson_id uuid NOT NULL,
    user_id uuid NOT NULL,
    CONSTRAINT lesson_progress_pkey PRIMARY KEY (id),
    CONSTRAINT uk7lok1iwll7jsobapv1rmr563 UNIQUE (user_id, lesson_id),
    CONSTRAINT fkqwr70bkn0j6gok1y4op9jns8y FOREIGN KEY (lesson_id) REFERENCES lessons (id),
    CONSTRAINT fkhxwj6gbacmwi2768sceg602uf FOREIGN KEY (user_id) REFERENCES users (id)
);

CREATE TABLE enrollments (
    id uuid NOT NULL,
    enrollment_date timestamp(6) without time zone,
    course_id uuid NOT NULL,
    user_id uuid NOT NULL,
    CONSTRAINT enrollments_pkey PRIMARY KEY (id),
    CONSTRAINT ukg1muiskd02x66lpy6fqcj6b9q UNIQUE (user_id, course_id),
    CONSTRAINT fkho8mcicp4196ebpltdn9wl6co FOREIGN KEY (course_id) REFERENCES courses (id),
    CONSTRAINT fk3hjx6rcnbmfw368sxigrpfpx0 FOREIGN KEY (user_id) REFERENCES users (id)
);

CREATE TABLE orders (
    id uuid NOT NULL,
    amount double precision,
    created_at timestamp(6) without time zone,
    paid_at timestamp(6) without time zone,
    status character varying(255),
    course_id uuid NOT NULL,
    user_id uuid NOT NULL,
    CONSTRAINT orders_pkey PRIMARY KEY (id),
    CONSTRAINT fk68snkj0g5gsjxllhjc3v5lm0r FOREIGN KEY (course_id) REFERENCES courses (id),
    CONSTRAINT fk32ql8ubntj5uh44ph9659tiih FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT orders_status_check CHECK (status IN ('PENDING', 'PAID', 'CANCELLED', 'FAILED'))
);
