-- Sujet, suivi et fil des signalements servis tels quels, puis tenus à jour par leurs événements ; compteurs portés
-- par des agrégats (popularité, modération) au lieu de colonnes recalculées.

-- La popularité d'un sujet (TopicPopularityAggregate) : ressource topic-popularity et tris du catalogue. Sans clé
-- étrangère : une partie peut être comptée avant que son sujet soit connu.
CREATE TABLE public.topic_popularity (
    topic_id character varying(255) NOT NULL,
    followers integer NOT NULL,
    games integer NOT NULL,
    approved_questions integer NOT NULL,
    fresh_at timestamp without time zone,
    version bigint NOT NULL,
    CONSTRAINT topic_popularity_pkey PRIMARY KEY (topic_id)
);

COMMENT ON TABLE public.topic_popularity IS 'Popularité d''un sujet (TopicPopularityAggregate) : abonnés, parties, questions approuvées';
COMMENT ON COLUMN public.topic_popularity.fresh_at IS 'Dernière publication ou dernier changement du nombre de questions approuvées (tri RECENT)';
COMMENT ON COLUMN public.topic_popularity.version IS 'Séquence du dernier événement de la popularité appliqué';

-- Ce qui attend l'équipe d'un sujet (TopicModerationAggregate) : ressource topic-moderation.
CREATE TABLE public.topic_moderation (
    topic_id character varying(255) NOT NULL,
    pending_questions integer NOT NULL,
    reported_questions integer NOT NULL,
    suspended_questions integer NOT NULL,
    version bigint NOT NULL,
    CONSTRAINT topic_moderation_pkey PRIMARY KEY (topic_id)
);

COMMENT ON TABLE public.topic_moderation IS 'Ce qui attend l''équipe d''un sujet (TopicModerationAggregate) : questions à valider, signalées, suspendues';

-- Les compteurs du sujet passent dans topic_popularity.
DROP TABLE public.topic_questions_counter;

ALTER TABLE public.topic_entry
    DROP COLUMN followers_counter,
    DROP COLUMN games_counter,
    DROP COLUMN questions_changed_at;

COMMENT ON COLUMN public.topic_entry.version IS 'Séquence du dernier événement de TopicAggregate appliqué';

-- Le suivi reste après « ne plus suivre » : ressource topic-follow.
ALTER TABLE public.topic_follower_ref
    ADD COLUMN followed boolean NOT NULL DEFAULT true,
    ADD COLUMN version bigint NOT NULL DEFAULT 0;

COMMENT ON TABLE public.topic_follower_ref IS 'Suivis de sujets (TopicFollowAggregate) : ressource topic-follow, sujets suivis, filtre suivis du catalogue';
COMMENT ON COLUMN public.topic_follower_ref.followed_at IS 'Dernier suivi ou dernier abandon';

-- Un signalement porte la séquence du fil de sa question (un fil par question).
ALTER TABLE public.question_report
    ADD COLUMN version bigint NOT NULL DEFAULT 0;

COMMENT ON COLUMN public.question_report.thread_id IS 'Fil des signalements de la question (QuestionReportThreadAggregate)';

-- Plus de liste vivante : les listes se lisent une fois.
DROP TABLE public.list_version;
