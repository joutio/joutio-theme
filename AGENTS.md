# AGENTS.md — joutio-theme

Sujets (topics) et questions : création, atelier collaboratif, modération, signalements,
publication, tirage des questions, difficulté calculée, seed du catalogue. Package
`com.joutio.theme`, base `joutio_theme`, port local 8086. Service headless.

Lire : `../../AGENTS.md`, [`docs/backend/`](../../docs/backend/hexagonal.md), exposition dans
[`docs/api/sujets.md`](../../docs/api/sujets.md) et [`docs/api/admin.md`](../../docs/api/admin.md).

## Agrégats et règles

[ADR 0004](../../docs/backend/decisions/0004-modelisation-ddd.md) : trois racines, des faits (un événement par champ ou
par transition), des ids typés (`TopicIdentifier`, `QuestionIdentifier`…), une commande par champ et par langue ;
aucun événement quand rien ne change. Les compteurs sont des projections.

- **Droits** : chaque commande porte un `Requester(playerId, premium, staff)` ; le BFF prépare le Premium.
  `Requester.permissions(role)` → `TopicPermissions` : gestionnaire = créateur, ou admin Premium ; ajouter un membre
  demande en plus le Premium du gestionnaire, et un `ADMIN` doit être Premium (`memberPremium`).
  `Requester.staff` (console) et `Requester.system()` (seed, politiques, suppression de compte) ont tous les droits.
  - `TopicAggregate` connaît son équipe : value object `TopicTeam` (un seul `CREATOR`, `roleOf`, `assignable`).
  - `QuestionAggregate` et `QuestionReportThreadAggregate` reçoivent le rôle du demandeur en argument :
    `QuestionCommandHandler` (application) charge l'agrégat par le `Repository` Axon, lit le rôle dans le read model
    `Topic` (`team().roleOf`), puis appelle la méthode de l'agrégat. Axon n'accepte qu'un handler par commande : ces
    commandes n'ont pas de `@CommandHandler` dans l'agrégat.
- **`TopicAggregate`** : noms et descriptions par langue, univers parmi 17 `TopicCategory`, vignette, bannière,
  pictogramme, titres par langue et par palier, badge Officiel, `DRAFT|PUBLISHED`, fermeture, équipe.
  - Commandes : `CreateTopicCommand`, `UpdateTopic{Name,Description,Titles}Command` (une langue),
    `UpdateTopic{Category,Image,Banner,Pictogram,Official}Command`, `Publish`/`Unpublish`/`Close`/`Reopen`/`DeleteTopicCommand`,
    `AddTopicMemberCommand`, `UpdateTopicMemberRoleCommand`, `RemoveTopicMemberCommand`. Une description ou une URL
    vide l'efface. Le badge est réservé au staff.
  - Faits : `TopicCreatedEvent`, `Topic*UpdatedEvent` (avec `updatedBy`, `updatedAt`), `TopicPublishedEvent`,
    `TopicUnpublishedEvent(creatorId, reason, playableQuestions)` (`TopicUnpublishReason` : `AUTHOR_REQUEST`,
    `NOT_ENOUGH_QUESTIONS`, `ACCOUNT_DELETION` ; notification en tire l'avis au créateur), `TopicClosedEvent`,
    `TopicReopenedEvent`, `TopicDeletedEvent`, `TopicMember{Added,RoleUpdated,Removed}Event`.
  - Équipe : `CREATOR` (protégé), `ADMIN`, `WRITER`.
  - **Publication** : créateur ou admin, **7 questions approuvées dans une même langue**. `TopicCommandHandler`
    (application) les compte (`PlayableQuestionsCounter` → value object `PlayableQuestions`, `MINIMUM` = 7) et les donne
    à `publish`/`unpublish`. Un total toutes langues
    publierait un sujet injouable.
  - `TopicAvailabilityPolicy` dépublie sous ce seuil (`NOT_ENOUGH_QUESTIONS`). Un brouillon bloque les nouveaux
    départs (bot, défi, salon, appariement) ; les parties créées continuent.
  - Un sujet fermé reste brouillon jusqu'à sa réouverture (`urn:joutio:topic:closed`).
  - Suppression d'un brouillon seulement, par le créateur (`TopicDeletionPolicy` supprime ses questions).
- **`QuestionAggregate`** : contenus par langue (`QuestionContent` : texte ≤ 255, 4 réponses, description de
  l'image ≤ 125 pour les lecteurs d'écran), bonne réponse présente dans chaque langue, image, difficulté, auteur.
  - Commandes : `CreateQuestionCommand`, `UpdateQuestionContentCommand` (une langue, ajoutée si absente),
    `UpdateQuestionCorrectAnswerCommand`, `UpdateQuestionImageCommand`, puis une commande par transition :
    `Approve`, `Reject`, `Resubmit`, `Suspend` (staff, ou système), `Reinstate`, `Archive`, `Restore`,
    `DeleteQuestionCommand` ; `UpdateQuestionDifficultyCommand` (difficulté calculée).
  - Faits : `QuestionCreatedEvent`, `Question{Content,CorrectAnswer,Image,Difficulty}UpdatedEvent`,
    `Question{Approved,Rejected,Resubmitted,Suspended,Reinstated,Archived,Restored,Deleted}Event` ; tous portent
    `questionId` et `topicId`.
  - Statut unique `PENDING|APPROVED|REJECTED|SUSPENDED|ARCHIVED`. Seules les `APPROVED` sont jouables.
  - Archiver est réversible, restaurer revient à `PENDING`. Une question suspendue reste suspendue après correction
    jusqu'à une réactivation explicite.
  - La suppression émet `QuestionDeletedEvent` et `markDeleted()` ; les snapshots des parties gardent leur contenu.
- **`QuestionReportThreadAggregate`** : un fil par question (`QuestionReportThreadIdentifier.of(questionId)`), ses
  signalements en `QuestionReportEntity` ; un seul `OPEN` par joueur. Il fige le contenu de la question tel que le joueur l'a
  joué (snapshot préparé par le BFF depuis la partie). Faits : `QuestionReportedEvent`, `QuestionReportResolvedEvent`,
  `QuestionReportDismissedEvent`.
- **Suspension automatique** (`QuestionReportSuspensionPolicy`, `@DisallowReplay`) :
  - **3** signaleurs distincts, ouverts ou clos sans modification, sur `P7D` ;
  - fenêtre comptée depuis `max(reportedAt - window, reinstatedAt, restoredAt)` ;
  - réglages `joutio.question-report.auto-suspension.*`.
- **Value objects** (`domain/model`), chacun validé à sa construction ; l'agrégat ne vérifie que droits et
  transitions :
  - sujet : `TopicName` ≤ 255 et `TopicNames` (français obligatoire), `TopicDescription` ≤ 500 et
    `TopicDescriptions`, `TopicTitle` ≤ 40, `TopicTierTitles` (par `TopicTitleTier`) et `TopicTitles` (par langue),
    `TopicTeam`, `MediaUrl` ≤ 1024 (vignette, bannière, pictogramme, image de question) ;
  - question : `QuestionText` ≤ 255, `QuestionAnswers` (4, non vides), `ImageAlt` ≤ 125, `QuestionContent`,
    `QuestionContents` (au moins une langue) ;
  - modération et signalements : `ModerationNote` ≤ 500 (motifs, notes), `ReportComment` ≤ 500,
    `QuestionReportReasons` (au moins une), `QuestionReportSnapshot` ; `SearchText` normalise la recherche ;
  - un problème de validation ne porte pas d'identifiant d'agrégat (`urn:joutio:topic:nameEmpty`,
    `urn:joutio:media:urlTooLong`, `urn:joutio:moderation:noteTooLong`…).
- Constantes : `TopicRules.TRENDING_WINDOW`, `QuestionRules` (difficulté), `QuestionReportRules` (fenêtre).
- **Difficulté** : `QuestionDifficultyProjection` compte les réponses **humaines** (`QuestionAnsweredEvent` de game ;
  un timeout compte comme une erreur), une fois par partie, manche et joueur. Seuils 80/60/40 %, à partir de
  10 réponses (`QuestionRules.difficultyFor`), puis `UpdateQuestionDifficultyCommand`.

## Lectures fournies (`joutio-theme-domain`)

Records `@QueryModel` du paquet `query`. Le `@QueryHandler` renvoie le record tel qu'il est stocké (`version` =
séquence de son agrégat, ou version de la ligne pour un compteur), `null` s'il n'existe pas ; la projection émet
ensuite chaque fait en `EventEnvelope`.

- **Ressources** :
  - `GetTopicQuery` → `Topic` (détails, statut, fermeture et motif, équipe `team: TopicTeam`, sérialisée en `{ joueur: rôle }`), puis
    `TopicEvent` (suppression comprise) ;
  - `GetTopicPopularityQuery` → `TopicPopularity { followers, games, approvedQuestions, freshAt }`, puis
    `TopicPopularityUpdatedEvent` ;
  - `GetTopicModerationQuery` → `TopicModeration { pendingQuestions, reportedQuestions, suspendedQuestions }`, puis
    `TopicModerationUpdatedEvent` ;
  - `GetQuestionQuery` → `Question`, puis `QuestionEvent` ;
  - `GetQuestionReportThreadQuery("lecteur:question")` → `QuestionReportThread` (signalements `TeamQuestionReport`,
    sans signalant), puis `QuestionReportEvent`. Réservée au créateur et aux administrateurs du sujet ;
  - listes lues une fois : `GetTopicsByMemberQuery` → `List<Topic>`, `GetReportedQuestionsQuery(viewerId, topicId)`
    → `List<ReportedQuestion>` (100 au plus, signalée le plus récemment d'abord).
  - Fuite connue, laissée pour l'ouverture publique : les faits de signalement émis à l'équipe portent le signalant.
- **Tirage** : `GetRandomApprovedQuestionsQuery(topicId, count, languages, difficulties, excludedQuestionIds)`
  (matchmaking). Une question doit avoir un contenu dans **toutes** les langues demandées ; difficulté et exclusions ne
  règlent que l'ordre (jamais jouée, puis difficulté cible, puis inconnue, puis le reste, au hasard à chaque rang).
  Pas de dédoublonnage par contenu.
- **Couverture linguistique** : `GetTopicLanguageCoverageQuery` (portée par le ticket d'appariement).
- **Catalogue** (`SearchRequest` → `SearchResponse` du SDK, filtres en ET sur les colonnes de la vue
  `topic_card`) :
  - `SearchTopicCardsQuery` → `SearchResponse<TopicCard>`. Filtres : `status`, `category`, `name` (texte normalisé
    par `SearchText`, `CONTAINS`), `topicId` (`IN` : sujets suivis, préparés par le BFF depuis player), `official`,
    `creatorId`. Tris : `followers` (populaires), `games` (plus joués), `freshAt` (récents), `nameFr` ;
  - `GetTopicFacetsQuery(SearchRequest)` → `List<TopicFacetCount>` par univers ;
  - `GetTrendingTopicCardsQuery(limit)` : « En ce moment », parties créées sur `TopicRules.TRENDING_WINDOW`, puis
    toutes les parties, puis le nom ;
  - `GetRecommendedTopicsQuery(categories, excludedTopicIds, perCategory)` : pour chaque univers, dans l'ordre, ses
    sujets publiés les plus suivis hors exclus (« Pour toi », premier sujet de l'onboarding) ;
  - `SearchTopicsQuery` → `SearchResponse<Topic>` (table `topic`, brouillons compris : limites de publication) ;
  - `CountImageReferencesQuery` (console médias).
- **Atelier** : `GetEditorQuestionsQuery(topicId, viewer)` → `List<EditorQuestion>` (toutes pour un gestionnaire,
  les siennes pour un rédacteur), `GetQuestionsByTopicQuery`.
- **Console** : `SearchEditorQuestionsQuery(SearchRequest)` → `SearchResponse<EditorQuestion>` (vue
  `question_editor` : question et compteurs de signalements ; filtres `topicId`, `status`, `difficulty`, `text`,
  `openReports`… ; tris `createdAt`, `lastReportedAt`, `openReports`…), `GetStaffQuestionDetailQuery` →
  `StaffQuestionDetail` (signalements avec signalant et relecteur), `GetStaffTopicOptionsQuery` →
  `List<StaffTopicOption>`, `GetQuestionReportStatsQuery`, `GetQuestionReportQuery`.

## Projections et persistance

- Groupe `theme-projection`, ordonné : `TopicProjection`, `QuestionProjection`, `QuestionReportProjection`
  (`@Order(0)`, read models et `question_report_count`), puis `TopicCountsProjection` (`@Order(10)`), puis
  `TopicAvailabilityPolicy` (`@Order(100)`). Aussi `QuestionDifficultyProjection`, `TopicSeedPolicyProjection`,
  `TopicDeletionPolicy`, `QuestionReportSuspensionPolicy`.
- **Compteurs recomptés depuis leurs sources** (`TopicCounts`) : abonnés (`topic_follower`, recopiés des
  `PlayerTopicFollowEvent` de player), parties (`topic_played_game`, depuis `GameCreatedEvent`, bots compris, datées
  pour « En ce moment »), questions par statut, signalements ouverts. `freshAt` avance à la publication et quand le
  nombre de questions approuvées change. Une ligne inchangée n'est ni écrite ni émise.
- Tables `*JpaEntity` à requêtes dérivées seulement (`DerivedQueriesTest`) ; valeurs par langue, contenus,
  raisons et snapshot en `jsonb`, par des records de stockage (`QuestionContentJson`, `QuestionReportSnapshotJson`)
  et les conversions `*Mapping` des adaptateurs, jamais les value objects tels quels ; `search_text` normalisé pour la recherche. Vues `topic_card` et `question_editor`
  (migration `V3`), lues par `JpaSearchAdapter`. Tirage, couverture et questions jouables comptés en mémoire.
- **Suppression de compte** (`AccountDeletionHandler`, groupe `account-deletion-theme`, par les ports) : ses sujets et
  leurs questions, ses questions ailleurs, ses signalements et ses suivis sont effacés, puis leurs agrégats dans l'event
  store ; il quitte les autres équipes ; un sujet publié qui passe sous le seuil est dépublié (`ACCOUNT_DELETION`).

Contrats consommés : `joutio-game-domain`, `joutio-player-domain` (suivis), `joutio-identity-domain` (suppression
de compte). Aucune requête sortante.

## Seed du catalogue

- Un YAML par sujet : `src/main/resources/seed/topics/<univers>/<sujet>.yml` (~100 questions).
  `app.seed-data.enabled`, `.location`, `.image-base-url`.
  - `topic` : `id` stable, `name`, `description`, `category`, `imageUrl?`, `pictogramUrl?`,
    `titles?` ;
  - `questions[]` : `text` (le français), `answers` A–D, `correctAnswer`, `imageUrl?`,
    `difficulty?`, `translations.en`.
  - Images en chemin relatif `wikipedia/<univers>/<fichier>`.
- `SeedDataLoader` valide chaque fichier ; un fichier invalide est ignoré sans bloquer les autres.
- `DataSeeder` est **auto-réparateur** et idempotent ; il envoie ses commandes granulaires par le `CommandGateway`
  en `Requester.system()` et lit les read models (un sujet fermé est laissé tel quel) :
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

- Les champs `suspended` et `archived` d'`EditorQuestion` sont dérivés du statut. Ce n'est pas un second état.
- La recherche du SDK compare des chaînes : les colonnes filtrables des vues sont des `String` (statut, univers).
- `ddl-auto: validate` lit aussi les vues : une colonne ajoutée à `topic` ou `question` doit l'être à la vue.
