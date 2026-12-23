-- Schéma de joutio-theme : migrations compressées à la remise à zéro de la prod (2026-12-23).
-- Tables Axon (V0) fournies par le SDK. Une évolution ajoute une migration V2, V3…

CREATE EXTENSION IF NOT EXISTS pg_trgm WITH SCHEMA public;

CREATE TABLE cmd_creator_topic (
    topic_id character varying(255) NOT NULL,
    creator_id character varying(255) NOT NULL,
    status character varying(32) NOT NULL
);

CREATE TABLE cmd_game (
    game_id character varying(255) NOT NULL,
    finished boolean NOT NULL
);

CREATE TABLE cmd_game_question (
    game_id character varying(255) NOT NULL,
    question_id character varying(255) NOT NULL,
    snapshot jsonb NOT NULL
);

CREATE TABLE cmd_game_seat (
    game_id character varying(255) NOT NULL,
    player_id character varying(255) NOT NULL
);

CREATE TABLE cmd_player_rights (
    player_id character varying(255) NOT NULL,
    plan character varying(32) NOT NULL,
    staff boolean NOT NULL
);

CREATE TABLE cmd_topic_member (
    topic_id character varying(255) NOT NULL,
    player_id character varying(255) NOT NULL,
    role character varying(32) NOT NULL
);

CREATE TABLE cmd_topic_question (
    question_id character varying(255) NOT NULL,
    topic_id character varying(255) NOT NULL,
    author_id character varying(255) NOT NULL,
    status character varying(32) NOT NULL
);

CREATE TABLE player_rights (
    player_id character varying(255) NOT NULL,
    plan character varying(32) NOT NULL,
    staff boolean NOT NULL
);

CREATE TABLE question (
    question_id character varying(255) NOT NULL,
    topic_id character varying(255) NOT NULL,
    contents jsonb NOT NULL,
    search_text text NOT NULL,
    image_url character varying(1024),
    correct_answer character varying(1) NOT NULL,
    status character varying(16) NOT NULL,
    difficulty character varying(16),
    creator_id character varying(255) NOT NULL,
    updated_by character varying(255) NOT NULL,
    created_at timestamp without time zone NOT NULL,
    updated_at timestamp without time zone NOT NULL,
    rejection_reason character varying(1000),
    suspension_reason character varying(40),
    suspension_note character varying(500),
    suspended_at timestamp without time zone,
    suspended_by character varying(255),
    reinstated_at timestamp without time zone,
    archive_note character varying(500),
    archived_at timestamp without time zone,
    archived_by character varying(255),
    restored_at timestamp without time zone,
    version bigint NOT NULL,
    text_fr text NOT NULL,
    translated boolean NOT NULL
);

CREATE TABLE question_answer_record (
    game_id character varying(255) NOT NULL,
    round character varying(32) NOT NULL,
    player_id character varying(255) NOT NULL,
    question_id character varying(255) NOT NULL,
    correct boolean NOT NULL,
    answered_at timestamp without time zone NOT NULL
);

CREATE TABLE question_answer_stats (
    question_id character varying(255) NOT NULL,
    answer_count integer DEFAULT 0 NOT NULL,
    correct_count integer DEFAULT 0 NOT NULL,
    CONSTRAINT chk_question_answer_count_non_negative CHECK ((answer_count >= 0)),
    CONSTRAINT chk_question_correct_count_non_negative CHECK ((correct_count >= 0)),
    CONSTRAINT chk_question_correct_lte_answers CHECK ((correct_count <= answer_count))
);

CREATE TABLE question_report_count (
    question_id character varying(255) NOT NULL,
    topic_id character varying(255) NOT NULL,
    open_reports integer NOT NULL,
    total_reports integer NOT NULL,
    last_reported_at timestamp without time zone
);

CREATE VIEW question_editor AS
 SELECT q.question_id,
    q.topic_id,
    q.contents,
    q.search_text,
    q.image_url,
    q.correct_answer,
    q.status,
    q.difficulty,
    q.creator_id,
    q.updated_by,
    q.created_at,
    q.updated_at,
    q.rejection_reason,
    q.suspension_reason,
    q.suspension_note,
    q.suspended_at,
    q.suspended_by,
    q.reinstated_at,
    q.archive_note,
    q.archived_at,
    q.archived_by,
    q.restored_at,
    q.version,
    q.text_fr,
    q.translated,
    COALESCE(c.open_reports, 0) AS open_reports,
    COALESCE(c.total_reports, 0) AS total_reports,
    c.last_reported_at
   FROM (question q
     LEFT JOIN question_report_count c ON (((c.question_id)::text = (q.question_id)::text)));

CREATE TABLE question_report (
    report_id character varying(255) NOT NULL,
    thread_id character varying(255) NOT NULL,
    question_id character varying(255) NOT NULL,
    topic_id character varying(255) NOT NULL,
    reporter_id character varying(255) NOT NULL,
    game_id character varying(255),
    reasons jsonb NOT NULL,
    comment character varying(500),
    language character varying(5) NOT NULL,
    snapshot jsonb NOT NULL,
    status character varying(16) NOT NULL,
    created_at timestamp without time zone NOT NULL,
    reviewed_by character varying(255),
    reviewed_at timestamp without time zone,
    resolution_note character varying(500),
    version bigint NOT NULL
);

CREATE TABLE topic (
    topic_id character varying(255) NOT NULL,
    names jsonb NOT NULL,
    descriptions jsonb NOT NULL,
    name_fr character varying(255) NOT NULL,
    search_text character varying(1024) NOT NULL,
    category character varying(32) NOT NULL,
    status character varying(16) NOT NULL,
    creator_id character varying(255) NOT NULL,
    updated_by character varying(255) NOT NULL,
    banner_url character varying(1024),
    pictogram_url character varying(1024),
    titles jsonb NOT NULL,
    created_at timestamp without time zone NOT NULL,
    updated_at timestamp without time zone NOT NULL,
    official boolean NOT NULL,
    closed boolean NOT NULL,
    closed_reason character varying(500),
    version bigint NOT NULL
);

CREATE TABLE topic_popularity (
    topic_id character varying(255) NOT NULL,
    followers integer NOT NULL,
    games integer NOT NULL,
    approved_questions integer NOT NULL,
    fresh_at timestamp without time zone,
    version bigint NOT NULL
);

CREATE VIEW topic_card AS
 SELECT t.topic_id,
    t.names,
    t.descriptions,
    t.name_fr,
    t.search_text,
    t.category,
    t.status,
    t.creator_id,
    t.banner_url,
    t.pictogram_url,
    t.titles,
    t.official,
    COALESCE(p.followers, 0) AS followers,
    COALESCE(p.games, 0) AS games,
    COALESCE(p.approved_questions, 0) AS approved_questions,
    p.fresh_at
   FROM (topic t
     LEFT JOIN topic_popularity p ON (((p.topic_id)::text = (t.topic_id)::text)));

CREATE TABLE topic_follower (
    topic_id character varying(255) NOT NULL,
    player_id character varying(255) NOT NULL
);

CREATE TABLE topic_member (
    topic_id character varying(255) NOT NULL,
    member_id character varying(255) NOT NULL,
    role character varying(16) NOT NULL,
    CONSTRAINT chk_topic_member_role CHECK (((role)::text = ANY ((ARRAY['CREATOR'::character varying, 'ADMIN'::character varying, 'WRITER'::character varying])::text[])))
);

CREATE TABLE topic_moderation (
    topic_id character varying(255) NOT NULL,
    pending_questions integer NOT NULL,
    reported_questions integer NOT NULL,
    suspended_questions integer NOT NULL,
    version bigint NOT NULL
);

CREATE TABLE topic_played_game (
    game_id character varying(255) NOT NULL,
    topic_id character varying(255) NOT NULL,
    played_at timestamp without time zone NOT NULL
);

CREATE TABLE topic_seed_lock (
    topic_id character varying(255) NOT NULL
);

CREATE VIEW workshop_topic AS
 SELECT t.topic_id,
    m.member_id,
    m.role,
    t.status,
    t.name_fr,
    t.updated_at
   FROM (topic t
     JOIN topic_member m ON (((m.topic_id)::text = (t.topic_id)::text)));

ALTER TABLE cmd_creator_topic
    ADD CONSTRAINT cmd_creator_topic_pkey PRIMARY KEY (topic_id);

ALTER TABLE cmd_game
    ADD CONSTRAINT cmd_game_pkey PRIMARY KEY (game_id);

ALTER TABLE cmd_game_question
    ADD CONSTRAINT cmd_game_question_pkey PRIMARY KEY (game_id, question_id);

ALTER TABLE cmd_game_seat
    ADD CONSTRAINT cmd_game_seat_pkey PRIMARY KEY (game_id, player_id);

ALTER TABLE cmd_player_rights
    ADD CONSTRAINT cmd_player_rights_pkey PRIMARY KEY (player_id);

ALTER TABLE cmd_topic_member
    ADD CONSTRAINT cmd_topic_member_pkey PRIMARY KEY (topic_id, player_id);

ALTER TABLE cmd_topic_question
    ADD CONSTRAINT cmd_topic_question_pkey PRIMARY KEY (question_id);

ALTER TABLE player_rights
    ADD CONSTRAINT player_rights_pkey PRIMARY KEY (player_id);

ALTER TABLE question_answer_record
    ADD CONSTRAINT question_answer_record_pkey PRIMARY KEY (game_id, round, player_id);

ALTER TABLE question_answer_stats
    ADD CONSTRAINT question_answer_stats_pkey PRIMARY KEY (question_id);

ALTER TABLE question
    ADD CONSTRAINT question_pkey PRIMARY KEY (question_id);

ALTER TABLE question_report_count
    ADD CONSTRAINT question_report_count_pkey PRIMARY KEY (question_id);

ALTER TABLE question_report
    ADD CONSTRAINT question_report_pkey PRIMARY KEY (report_id);

ALTER TABLE topic_follower
    ADD CONSTRAINT topic_follower_pkey PRIMARY KEY (topic_id, player_id);

ALTER TABLE topic_member
    ADD CONSTRAINT topic_member_pkey PRIMARY KEY (topic_id, member_id);

ALTER TABLE topic_moderation
    ADD CONSTRAINT topic_moderation_pkey PRIMARY KEY (topic_id);

ALTER TABLE topic
    ADD CONSTRAINT topic_pkey PRIMARY KEY (topic_id);

ALTER TABLE topic_played_game
    ADD CONSTRAINT topic_played_game_pkey PRIMARY KEY (game_id);

ALTER TABLE topic_popularity
    ADD CONSTRAINT topic_popularity_pkey PRIMARY KEY (topic_id);

ALTER TABLE topic_seed_lock
    ADD CONSTRAINT topic_seed_lock_pkey PRIMARY KEY (topic_id);

CREATE INDEX idx_cmd_creator_topic_creator_status ON cmd_creator_topic USING btree (creator_id, status);

CREATE INDEX idx_cmd_game_seat_player ON cmd_game_seat USING btree (player_id);

CREATE INDEX idx_cmd_topic_member_player ON cmd_topic_member USING btree (player_id);

CREATE INDEX idx_cmd_topic_question_author ON cmd_topic_question USING btree (author_id);

CREATE INDEX idx_cmd_topic_question_topic_status ON cmd_topic_question USING btree (topic_id, status);

CREATE INDEX idx_question_answer_record_question ON question_answer_record USING btree (question_id);

CREATE INDEX idx_question_creator ON question USING btree (creator_id);

CREATE INDEX idx_question_report_count_topic ON question_report_count USING btree (topic_id, open_reports);

CREATE INDEX idx_question_report_question ON question_report USING btree (question_id, created_at);

CREATE INDEX idx_question_report_reporter ON question_report USING btree (reporter_id);

CREATE INDEX idx_question_report_status ON question_report USING btree (status);

CREATE INDEX idx_question_status ON question USING btree (status);

CREATE INDEX idx_question_topic_status ON question USING btree (topic_id, status);

CREATE INDEX idx_topic_creator ON topic USING btree (creator_id);

CREATE INDEX idx_topic_follower_player ON topic_follower USING btree (player_id);

CREATE INDEX idx_topic_member_member ON topic_member USING btree (member_id);

CREATE INDEX idx_topic_played_game_played_at ON topic_played_game USING btree (played_at);

CREATE INDEX idx_topic_played_game_topic ON topic_played_game USING btree (topic_id);

CREATE INDEX idx_topic_status_category ON topic USING btree (status, category);

CREATE INDEX question_search_text_trgm ON question USING gin (search_text gin_trgm_ops);

CREATE INDEX topic_search_text_trgm ON topic USING gin (search_text gin_trgm_ops);

ALTER TABLE topic_member
    ADD CONSTRAINT fk_topic_member_topic FOREIGN KEY (topic_id) REFERENCES topic(topic_id) ON DELETE CASCADE;
