# AGENTS.md — joutio-theme

Sujets (topics) et questions : création, atelier collaboratif, modération, signalements,
publication, tirage des questions, difficulté calculée, seed du catalogue. Package
`com.joutio.theme`, base `joutio_theme`, port local 8086. Service headless.

Lire : `../../AGENTS.md`, [`docs/backend/`](../../docs/backend/hexagonal.md), exposition dans
[`docs/api/sujets.md`](../../docs/api/sujets.md) et [`docs/api/admin.md`](../../docs/api/admin.md).

## Agrégats et règles

- **Droits** : chaque commande porte un `Requester(userId, premium, staff)`. Le BFF prépare le Premium ;
  l'agrégat déduit les droits du rôle dans l'équipe (`Requester.permissions` → `TopicPermissions`) :
  gestionnaire = créateur, ou admin Premium ; ajouter un membre demande en plus le Premium du gestionnaire, et un
  `ADMIN` doit être Premium (`memberPremium`). `Requester.staff` (console) et `Requester.system()` (seed, politiques,
  suppression de compte) ont tous les droits. `QuestionAggregate` et `QuestionReportThreadAggregate` lisent le rôle
  dans le read model de l'équipe (`TopicTeamRepositoryPort` injecté dans le handler).
- **`TopicAggregate`** : `TopicDetails` (noms, descriptions par langue, univers parmi 17 `TopicCategory`, vignette,
  bannière, pictogramme, titres par palier, badge Officiel), état `DRAFT|PUBLISHED` et fermeture, équipe.
  - Événements : `TopicCreatedEvent`, `TopicEditedEvent` (détails dans leur nouvel état), `TopicStatusChangedEvent`
    (publication, brouillon avec motif, fermeture, réouverture), `TopicMemberSetEvent`, `TopicMemberRemovedEvent`,
    `TopicDeletedEvent`. `TopicUnpublishedAfterAccountDeletionEvent` n'est publié que pour notification.
  - `EditTopicCommand(TopicPatch)` : un champ `null` reste inchangé, une URL vide l'efface, une description vide
    l'efface ; aucun événement sans changement. Le badge passe par `SetTopicOfficialCommand` (staff).
  - Équipe : `CREATOR` (protégé), `ADMIN`, `WRITER`.
  - **Publication** : créateur ou admin, **7 questions approuvées dans une même langue**
    (`countPlayableByTopicId`). Un total toutes langues publierait un sujet injouable.
  - `TopicAvailabilityPolicy` repasse le sujet en brouillon sous ce seuil. Un brouillon bloque les
    nouveaux départs (bot, défi, salon, appariement) ; les parties créées continuent.
  - Un sujet fermé reste brouillon jusqu'à sa réouverture (`urn:joutio:topic:closed`).
  - Suppression d'un brouillon seulement, par le créateur (`TopicDeletionPolicy` supprime ses
    questions).
- **`QuestionAggregate`** : `QuestionCreatedEvent`, `QuestionEditedEvent` (contenus, bonne réponse et image dans
  leur nouvel état, depuis `EditQuestionCommand(QuestionPatch)`), `QuestionStatusChangedEvent` (statut, précédent,
  motif, note), `QuestionDifficultyUpdatedEvent`, `QuestionDeletedEvent`. Contenus localisés (texte ≤ 255, 4 réponses, bonne réponse présente
  dans chaque langue, description de l'image ≤ 125 pour les lecteurs d'écran), image, difficulté, auteur.
  - Statut unique `PENDING|APPROVED|REJECTED|SUSPENDED|ARCHIVED`. Seules les `APPROVED` sont
    jouables. Motifs, notes et dates servent à l'audit.
  - Archiver est réversible, restaurer revient à `PENDING`. Une question suspendue reste suspendue
    après correction jusqu'à une approbation explicite.
  - La suppression émet `QuestionDeletedEvent` et `markDeleted()` ; les snapshots des parties
    gardent leur contenu.
- **`QuestionReportThreadAggregate`** : un fil par question (`QuestionReportRules.threadId`), tous ses
  signalements ; un seul `OPEN` par joueur. Il fige un snapshot de la version jouée (`PLAYED`, sinon `CURRENT`).
  `QuestionReportReviewedEvent` porte `openReports`, les signalements encore ouverts sur la question.
- **Agrégats compteurs** (commandes envoyées par des politiques `@DisallowReplay`, chaque commande nomme sa source :
  la rejouer ne compte rien deux fois) :
  - `TopicPopularityAggregate` (`popularity:topicId`, `TopicPopularityPolicy`) : abonnés, parties (bots compris),
    questions approuvées et `freshAt` (publication ou changement du nombre de questions approuvées). Séparé de
    `TopicAggregate` pour ne pas grossir son historique d'un événement par partie ; peut exister avant son sujet ;
  - `TopicModerationAggregate` (`moderation:topicId`, `TopicModerationPolicy`) : questions à valider, signalées
    (au moins un signalement ouvert), suspendues.
  - Un événement porte l'état entier après le changement (`TopicPopularityChangedEvent`,
    `TopicModerationChangedEvent`).
- **Suspension automatique** (`QuestionReportSuspensionPolicy`, `@DisallowReplay`) :
  - **3** signaleurs distincts, ouverts ou clos sans modification, sur `P7D` ;
  - fenêtre comptée depuis `max(reportedAt - window, reinstatedAt, restoredAt)` ;
  - réglages `joutio.question-report.auto-suspension.*`.
- Éditions **par correctif** et idempotentes (aucun événement sans changement). Constantes dans
  `TopicRules` (nom ≤ 255, description ≤ 500, URL ≤ 1024, titre ≤ 40) et `QuestionRules`.
- **Difficulté** : `QuestionDifficultyProjection` compte les réponses **humaines**
  (`QuestionAnsweredEvent` de game ; un timeout compte comme une erreur). Seuils 80/60/40 %, à
  partir de 10 réponses (`QuestionRules.difficultyFor`), puis `UpdateQuestionDifficultyCommand`.

## Lectures fournies (`joutio-theme-domain`)

- **Tirage** : `GetRandomApprovedQuestionsQuery(topicId, count, languages, difficulties, excludeQuestionIds)`
  (consommée par matchmaking).
  - Une question doit avoir un contenu dans **toutes** les langues demandées.
  - Difficulté et exclusions ne sont que des préférences d'ordre : jamais jouée, puis difficulté
    cible, puis inconnue, puis le reste.
  - Pas de dédoublonnage par contenu : deux questions au même énoncé restent distinctes.
- **Couverture linguistique** : `GetTopicLanguageCoverageQuery` (portée par le ticket
  d'appariement).
- **Catalogue** :
  - `GetTopicCardsPageQuery` (cartes, relayée en page REST), tris `POPULAR|MOST_PLAYED|ALPHA|RECENT|TRENDING`.
    Tris portés par `topic_popularity` : `POPULAR` (abonnés), `MOST_PLAYED` (parties), `RECENT` (`freshAt`). `TRENDING`
    (« En ce moment » de l'accueil) compte les parties créées sur 24 h (`TopicRules.TRENDING_WINDOW`, colonne
    `played_at` de `topic_played_game_ref`), puis toutes les parties, puis le nom ;
  - `GetRecommendedTopicsQuery(categories, excludedTopicIds, perCategory)` : pour chaque univers, dans l'ordre, ses
    sujets publiés les plus suivis hors exclus, en cartes (« Pour toi » de l'accueil, premier sujet de
    l'onboarding) ;
  - `TopicFacetsQuery`, `GetTopicsByCreatorQuery` (limites de publication) ;
  - `GetTopicMembersQuery` (équipe, pour vérifier une commande) ;
  - `CountImageReferencesQuery` (console médias) ;
- **Questions et signalements** : `QuestionQuery.*`, `QuestionReportQuery.*`.
- **Console** (`QuestionAdminQueryHandler`, une requête par lecture, jointe par theme) : `GetQuestionAdminPageQuery` et
  `GetReportedQuestionPageQuery` → `QuestionEditorPage` (lignes `QuestionEditorResponse` avec `topicId` et compteurs de
  signalements), `GetQuestionAdminDetailQuery` → `AdminQuestionDetailResponse` (signalements avec signalant et
  relecteur, `StaffQuestionReportResponse`), `GetAdminTopicOptionsQuery` → `AdminTopicOptionResponse`,
  `GetQuestionReportStatsQuery`.
- **Ressources** ([ADR 0002](../../docs/backend/decisions/0002-vues-servies-bff-passerelle.md) et son avenant du
  2026-12-03) : le `@QueryHandler` renvoie le record du domaine tel qu'il est stocké (`version` = séquence de son
  agrégat), `null` s'il n'existe pas ; la projection émet ensuite chaque événement du domaine en `EventEnvelope`.
  - `GetTopicQuery(topicId)` → `Topic` (détails, statut, fermeture et motif, équipe `members`), puis
    `TopicEvent` (suppression comprise) ;
  - `GetTopicPopularityQuery(topicId)` → `TopicPopularity { followers, games, approvedQuestions, freshAt }`, puis
    `TopicPopularityEvent` ;
  - `GetTopicModerationQuery(topicId)` → `TopicModeration { pendingQuestions, reportedQuestions,
    suspendedQuestions }`, puis `TopicModerationEvent` ;
  - `GetTopicFollowQuery("joueur:sujet")` → `TopicFollow { followed, changedAt }` (la ligne reste après « ne plus
    suivre »), puis `TopicFollowEvent` ;
  - `GetQuestionReportThreadQuery("lecteur:question")` → `QuestionReportThread` (tous les signalements, sans
    l'identité des signalants), puis `QuestionReportEvent`. Réservée au créateur et aux administrateurs du sujet ;
  - listes lues une fois, chaque élément suivi ensuite par sa requête unitaire : `GetTopicsByMemberQuery` →
    `List<Topic>`, `GetFollowedTopicsQuery` → `List<TopicFollow>` (1 000 au plus, les plus récents),
    `GetReportedQuestionsQuery(viewerId, topicId)` → `List<ReportedQuestion>` (la question telle qu'elle est, et
    son fil).
  - Fuites connues, laissées pour l'ouverture publique : les événements de signalement émis à l'équipe portent le
    signalant.
- **Projections** (groupe `theme-projection`) : une par read model. `QuestionProjection` (`@Order(0)`, passe en
  premier), `TopicProjection` (sujet et équipe, parties datées pour `TRENDING`), `TopicPopularityProjection`,
  `TopicModerationProjection`, `TopicFollowProjection`, `QuestionReportProjection`, `QuestionDifficultyProjection`
  (statistiques de réponses), `TopicSeedPolicyProjection` (verrou du seed).
- **Recherche** insensible aux accents et à la casse (`name_normalized`, `SearchText.normalize`).
- **`topic_played_game_ref`** : parties créées sur le sujet, datées de leur création (`TopicProjection` sur
  `GameCreatedEvent`, sans clé étrangère, rejouable) : la fenêtre du tri `TRENDING`.

Contrat consommé : `joutio-game-domain`. Aucune requête sortante.

## Seed du catalogue

- Un YAML par sujet : `src/main/resources/seed/topics/<univers>/<sujet>.yml` (~100 questions).
  `app.seed-data.enabled`, `.location`, `.image-base-url`.
  - `topic` : `id` stable, `name`, `description`, `category`, `imageUrl?`, `pictogramUrl?`,
    `titles?` ;
  - `questions[]` : `text` (le français), `answers` A–D, `correctAnswer`, `imageUrl?`,
    `difficulty?`, `translations.en`.
  - Images en chemin relatif `wikipedia/<univers>/<fichier>`.
- `SeedDataLoader` valide chaque fichier ; un fichier invalide est ignoré sans bloquer les autres.
- `DataSeeder` est **auto-réparateur** et idempotent ; il envoie ses commandes par le `CommandGateway` en
  `Requester.system()` et lit les read models :
  - il complète les questions, traductions et difficultés manquantes ;
  - il approuve et publie ;
  - clé de réparation : `(text, QuestionIdentity.imageKey)`, la fin du chemin de l'image sans la
    base d'URL ;
  - une décision éditoriale (brouillon, suspension, archivage, suppression) verrouille la
    complétion automatique du sujet (`topic_seed_lock`) ;
  - échec transitoire : jusqu'à 4 tentatives par sujet ; métriques
    `joutio_theme_seed_topics_total{outcome}` et `…_retries_total`.
- **Cadence** (`app.seed-data.pacing.*`, `SeedPacer`) : un seed complet est étalé (attente
  initiale, pause proportionnelle au temps des commandes, pause entre sujets).
- **Modifier** un contenu déjà publié (texte, réponses, couverture, base d'images) exige une
  remise à zéro coordonnée avec la release ([exploitation](../../docs/ops/exploitation.md#remise-à-zéro-des-bases)).
- **Règles de contenu**, vérifiées par des tests :
  - une licence ou une fiction par sujet ;
  - bonnes réponses réparties à ~25 % sur A–D ±1 (`SeedAnswerBalanceTest`,
    `rebalance-seed.py`) ;
  - vignette unique par sujet (`SeedTopicCoverUniquenessTest`) ;
  - traduction EN partout sauf `orthographe-grammaire` (`SeedEnTranslationCoverageTest`) ;
  - question imagée en ≤ 60 caractères, qui ne décrit pas l'image ;
  - répartition des difficultés (`SeedDifficultyBalanceTest`, cible 10/20/35/35).
- **Images** : libres seulement (Wikimedia Commons), versionnées dans `minio/joutio-media/wikipedia/` du workspace
  (crédits dans `minio/CREDITS.md`), publiées par `make seed-images`.
  - Jamais de logo, d'affiche ni de capture officielle.
  - **Exception actée** : les écussons de clubs (`sports/blasons-de-clubs.yml`), non libres,
    ajoutés à la main et marqués dans `CREDITS.md`.
- **Outillage** (`joutio-theme-infrastructure/src/main/resources/seed/`, API DeepSeek) : `generate-seed.py` → `translate-seed.py` →
  `rebalance-seed.py` ; `annotate-difficulty.py --check`.

## Commandes

```bash
mvn -q -pl joutio-theme-domain test
mvn -pl joutio-theme-infrastructure test
cd joutio-theme-infrastructure/src/main/resources/seed && python3 rebalance-seed.py --check topics/*/*.yml
```

## Pièges

- Les champs JSON `suspended` et `archived` des vues sont dérivés du statut. Ce n'est pas un second
  état.
