-- ADR 0004 : les agrégats émettent des faits (un événement par champ), les compteurs sont recomptés depuis leurs
-- sources. Les read models sont recréés : l'event store change de forme, la base repart de zéro.

DROP TABLE public.question_answer_content CASCADE;
DROP TABLE public.question_content CASCADE;
DROP TABLE public.question_report_reason CASCADE;
DROP TABLE public.question_report CASCADE;
DROP TABLE public.question_entry CASCADE;
DROP TABLE public.topic_team_member CASCADE;
DROP TABLE public.topic_follower_ref CASCADE;
DROP TABLE public.topic_played_game_ref CASCADE;
DROP TABLE public.topic_popularity CASCADE;
DROP TABLE public.topic_moderation CASCADE;
DROP TABLE public.topic_entry CASCADE;

TRUNCATE public.question_answer_record, public.question_answer_stats, public.topic_seed_lock;

-- Le sujet (Topic) ; version = séquence de TopicAggregate.
CREATE TABLE public.topic (
    topic_id character varying(255) NOT NULL,
    names jsonb NOT NULL,
    descriptions jsonb NOT NULL,
    name_fr character varying(255) NOT NULL,
    search_text character varying(1024) NOT NULL,
    category character varying(32) NOT NULL,
    status character varying(16) NOT NULL,
    creator_id character varying(255) NOT NULL,
    updated_by character varying(255) NOT NULL,
    image_url character varying(1024),
    banner_url character varying(1024),
    pictogram_url character varying(1024),
    titles jsonb NOT NULL,
    created_at timestamp without time zone NOT NULL,
    updated_at timestamp without time zone NOT NULL,
    official boolean NOT NULL,
    closed boolean NOT NULL,
    closed_reason character varying(500),
    version bigint NOT NULL,
    CONSTRAINT topic_pkey PRIMARY KEY (topic_id)
);

COMMENT ON TABLE public.topic IS 'Sujet (Topic) : noms, descriptions et titres par code de langue, statut, fermeture';
COMMENT ON COLUMN public.topic.search_text IS 'Noms normalisés (SearchText) : recherche insensible aux accents et à la casse';

CREATE INDEX idx_topic_creator ON public.topic USING btree (creator_id);
CREATE INDEX idx_topic_status_category ON public.topic USING btree (status, category);

-- L'équipe d'un sujet, créateur compris.
CREATE TABLE public.topic_member (
    topic_id character varying(255) NOT NULL,
    member_id character varying(255) NOT NULL,
    role character varying(16) NOT NULL,
    CONSTRAINT topic_member_pkey PRIMARY KEY (topic_id, member_id),
    CONSTRAINT fk_topic_member_topic FOREIGN KEY (topic_id) REFERENCES public.topic (topic_id) ON DELETE CASCADE,
    CONSTRAINT chk_topic_member_role CHECK (role IN ('CREATOR', 'ADMIN', 'WRITER'))
);

CREATE INDEX idx_topic_member_member ON public.topic_member USING btree (member_id);

-- Les sources des compteurs : abonnés (suivis du joueur) et parties créées.
CREATE TABLE public.topic_follower (
    topic_id character varying(255) NOT NULL,
    player_id character varying(255) NOT NULL,
    CONSTRAINT topic_follower_pkey PRIMARY KEY (topic_id, player_id)
);

CREATE INDEX idx_topic_follower_player ON public.topic_follower USING btree (player_id);

CREATE TABLE public.topic_played_game (
    game_id character varying(255) NOT NULL,
    topic_id character varying(255) NOT NULL,
    played_at timestamp without time zone NOT NULL,
    CONSTRAINT topic_played_game_pkey PRIMARY KEY (game_id)
);

CREATE INDEX idx_topic_played_game_topic ON public.topic_played_game USING btree (topic_id);
CREATE INDEX idx_topic_played_game_played_at ON public.topic_played_game USING btree (played_at);

-- Les compteurs, recomptés depuis leurs sources ; version = version de la ligne.
CREATE TABLE public.topic_popularity (
    topic_id character varying(255) NOT NULL,
    followers integer NOT NULL,
    games integer NOT NULL,
    approved_questions integer NOT NULL,
    fresh_at timestamp without time zone,
    version bigint NOT NULL,
    CONSTRAINT topic_popularity_pkey PRIMARY KEY (topic_id)
);

COMMENT ON COLUMN public.topic_popularity.fresh_at IS 'Dernière publication ou dernier changement du nombre de questions approuvées';

CREATE TABLE public.topic_moderation (
    topic_id character varying(255) NOT NULL,
    pending_questions integer NOT NULL,
    reported_questions integer NOT NULL,
    suspended_questions integer NOT NULL,
    version bigint NOT NULL,
    CONSTRAINT topic_moderation_pkey PRIMARY KEY (topic_id)
);

-- La question (Question) ; version = séquence de QuestionAggregate.
CREATE TABLE public.question (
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
    CONSTRAINT question_pkey PRIMARY KEY (question_id)
);

COMMENT ON COLUMN public.question.contents IS 'Un contenu par langue (texte, réponses A à D, description de l''image)';
COMMENT ON COLUMN public.question.search_text IS 'Énoncés normalisés (SearchText)';

CREATE INDEX idx_question_topic_status ON public.question USING btree (topic_id, status);
CREATE INDEX idx_question_creator ON public.question USING btree (creator_id);
CREATE INDEX idx_question_status ON public.question USING btree (status);

-- Les signalements ; version = séquence du fil de la question (QuestionReportThreadAggregate).
CREATE TABLE public.question_report (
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
    version bigint NOT NULL,
    CONSTRAINT question_report_pkey PRIMARY KEY (report_id)
);

COMMENT ON COLUMN public.question_report.snapshot IS 'Contenu de la question tel que joué au moment du signalement';

CREATE INDEX idx_question_report_question ON public.question_report USING btree (question_id, created_at);
CREATE INDEX idx_question_report_reporter ON public.question_report USING btree (reporter_id);
CREATE INDEX idx_question_report_status ON public.question_report USING btree (status);

-- Les signalements d'une question, recomptés à chaque fait du fil.
CREATE TABLE public.question_report_count (
    question_id character varying(255) NOT NULL,
    topic_id character varying(255) NOT NULL,
    open_reports integer NOT NULL,
    total_reports integer NOT NULL,
    last_reported_at timestamp without time zone,
    CONSTRAINT question_report_count_pkey PRIMARY KEY (question_id)
);

CREATE INDEX idx_question_report_count_topic ON public.question_report_count USING btree (topic_id, open_reports);

-- Les vues interrogées par la recherche du SDK : la carte du catalogue et la question de l'atelier.
CREATE VIEW public.topic_card AS
SELECT t.topic_id,
       t.names,
       t.descriptions,
       t.name_fr,
       t.search_text,
       t.category,
       t.status,
       t.creator_id,
       t.image_url,
       t.banner_url,
       t.pictogram_url,
       t.titles,
       t.official,
       COALESCE(p.followers, 0) AS followers,
       COALESCE(p.games, 0) AS games,
       COALESCE(p.approved_questions, 0) AS approved_questions,
       p.fresh_at
FROM public.topic t
         LEFT JOIN public.topic_popularity p ON p.topic_id = t.topic_id;

CREATE VIEW public.question_editor AS
SELECT q.*,
       COALESCE(c.open_reports, 0) AS open_reports,
       COALESCE(c.total_reports, 0) AS total_reports,
       c.last_reported_at
FROM public.question q
         LEFT JOIN public.question_report_count c ON c.question_id = q.question_id;
