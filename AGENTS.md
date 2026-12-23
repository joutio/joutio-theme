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

- **Commandes** : l'intention du joueur seule, sans instant ; le handler date le fait
  (`GenericEventMessage.clock`). Seule donnée métier datée : `triggerReportedAt` de `SuspendQuestionCommand` (le
  signalement qui a déclenché la suspension automatique).
- **Droits** : chaque commande porte seulement `requesterId` (`PlayerIdentifier`) ; ni Premium ni rôle
  d'administrateur n'y figurent. Chaque handler qui juge des droits reçoit `RequesterRightsPort` (`@AggregatePort`),
  qui rend `RequesterRights(playerId, plan, staff)`, deux faits d'identity recopiés
  ([mini-projection](#mini-projection-côté-commande)). `RequesterRights.permissions(role)` → `TopicPermissions` :
  gestionnaire = créateur, ou admin Premium ; ajouter un membre demande en plus le Premium du gestionnaire, et un
  `ADMIN` doit être Premium (`TopicTeamRole.requiresPremium`, droits du membre lus côté commande). Un staff a tous les
  droits ; le compte système (`PlayerIdentifier.system()` : seed, politiques, suppression de compte) aussi, par règle
  du domaine (`RequesterRights.of`), sans attendre la copie de son fait staff.
  - `TopicAggregate` connaît son équipe : value object `TopicTeam` (un seul `CREATOR`, `roleOf`, `assignable`).
  - Les handlers de `QuestionAggregate` et `QuestionReportThreadAggregate` reçoivent `TopicTeamPort`
    (`@AggregatePort`), qui lit le rôle du demandeur dans `cmd_topic_member`.
  - **Actions permises**, règles pures partagées par les agrégats et les lectures (un bouton servi est une commande
    acceptée) : `QuestionActionRules.allowed(permissions, lecteur, auteur, statut, gelé)` → `Set<QuestionAction>`
    (`EDIT`, `APPROVE`, `REJECT`, `RESUBMIT`, `REINSTATE`, `ARCHIVE`, `RESTORE`, `DELETE` ; `TopicPermissions.canEdit` :
    gestionnaire, ou auteur d'une question `PENDING`/`REJECTED`) ; `TopicActionRules.allowed(lecteur, permissions,
    équipe, statut, fermé, quota)` → `Set<TopicAction>` (`EDIT`, `PUBLISH`, `UNPUBLISH`, `DELETE`, `ADD_QUESTION`,
    `MANAGE_TEAM`, `ADD_MEMBERS`, `MODERATE`) ; gel : `TopicQuota.frozen()`, jamais pour le staff.
  - Les lectures de l'atelier jugent les droits du lecteur (`viewerId`) sur le read model `player_rights`
    (`PlayerRightsProjection`, groupe `theme-projection`), jamais sur les tables `cmd_*` (`WorkshopViews`).
- **`TopicAggregate`** : noms et descriptions par langue, univers parmi 17 `TopicCategory`, bannière (la seule
  image du sujet : grandes cartes, écran du sujet, vignettes), pictogramme, titres par langue et par palier, badge Officiel, `DRAFT|PUBLISHED`, fermeture, équipe.
  - Commandes : `CreateTopicCommand`, `UpdateTopic{Name,Description,Titles}Command` (une langue),
    `UpdateTopic{Category,Banner,Pictogram,Official}Command`, `Publish`/`Unpublish`/`Close`/`Reopen`/`DeleteTopicCommand`,
    `AddTopicMemberCommand`, `UpdateTopicMemberRoleCommand`, `RemoveTopicMemberCommand`. Une description ou une URL
    nulle l'efface. Le badge est réservé au staff.
  - Faits : `TopicCreatedEvent`, `Topic*UpdatedEvent` (avec `updatedBy`, `updatedAt`), `TopicPublishedEvent`,
    `TopicUnpublishedEvent(creatorId, reason, playableQuestions)` (`TopicUnpublishReason` : `AUTHOR_REQUEST`,
    `NOT_ENOUGH_QUESTIONS`, `ACCOUNT_DELETION` ; notification en tire l'avis au créateur), `TopicClosedEvent`,
    `TopicReopenedEvent`, `TopicDeletedEvent`, `TopicMember{Added,RoleUpdated,Removed}Event`.
  - Équipe : `CREATOR` (protégé), `ADMIN`, `WRITER`.
  - **Publication** : créateur ou admin, **7 questions approuvées dans une même langue**. Les handlers de publication
    et de dépublication reçoivent `PlayableQuestionsPort` (`@AggregatePort`, implémenté par
    `QuestionRepositoryAdapter`), qui les compte → value object `PlayableQuestions` (`MINIMUM` = 7). Un total toutes
    langues publierait un sujet injouable.
  - `TopicAvailabilityPolicy` dépublie sous ce seuil (`NOT_ENOUGH_QUESTIONS`). Un brouillon bloque les nouveaux
    départs (bot, défi, salon, appariement) ; les parties créées continuent.
  - Un sujet fermé reste brouillon jusqu'à sa réouverture (`urn:joutio:topic:closed`).
- **Plafonds du plan et gel** ([sujets](../../docs/api/sujets.md#atelier-écriture)) : `PlayerPlan` (`FREE` : 1 sujet
  publié par créateur, 30 questions par sujet ; `PREMIUM` : 10 / 150), selon le plan du **créateur** du sujet. Le
  plan ne vit pas dans l'agrégat : il est recopié côté commande ([mini-projection](#mini-projection-côté-commande)).
  - `TopicQuota` (value object, avec `CreatorQuota` : plan et sujets publiés du créateur) juge : publication (place
    parmi les autres sujets publiés, sujet dans le plafond de questions) → `urn:joutio:topic:quotaExceeded`,
    `urn:joutio:question:quotaExceeded` ; création, `Resubmit` et `Restore` d'une question (place libre, questions
    `PENDING`, `APPROVED`, `SUSPENDED`) → `urn:joutio:question:quotaExceeded` (plafonds en `BUSINESS_QUOTA_EXCEEDED`, 429,
    contexte `limit` du plan et `premiumLimit` de `PREMIUM`) ;
    **gel** : un créateur `FREE` au-delà
    du plafond gratuit ne modifie plus ses sujets publiés ni leurs questions (`UpdateTopic*`,
    `UpdateQuestion{Content,CorrectAnswer,Image}`) → `urn:joutio:topic:overQuota`. Rien n'est dépublié d'office.
  - Les faits viennent de `CreationQuotaPort` (`@AggregatePort`, `CreationQuotaAdapter`) : le sujet donne son créateur
    et son statut, une question lit ceux de son sujet ; un sujet absent des faits (supprimé, pas encore projeté) n'a
    pas de plafond. Un comptage peut avoir le léger retard de la projection, accepté : une unité de trop sur deux
    commandes simultanées. Staff et sujets du compte système ne sont pas plafonnés.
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
  signalements en `QuestionReportEntity` ; un seul `OPEN` par joueur. La commande ne porte que l'intention du joueur
  (question, partie, motifs) : le fil lit par `QuestionReportFactsPort` (`@AggregatePort`) la question avec son sujet
  et son créateur (`ReportedQuestion`, sinon `urn:joutio:question:notFound`) et la partie recopiée de game
  (`ReportedGame`) ; `ReportedGame.requirePlayedBy` refuse une partie inconnue ou non terminée, un signalant absent de
  la partie, une question non jouée (`urn:joutio:question:reportNotAllowed`) et rend la question telle que le joueur
  l'a jouée, que le signalement fige. Faits :
  `QuestionReportedEvent`, `QuestionReportResolvedEvent`, `QuestionReportDismissedEvent`. Clore : tout le fil
  (`CloseOpenQuestionReportsCommand(outcome: RESOLVED|DISMISSED)`, gestionnaire du sujet ou staff, un fait par
  signalement ouvert, aucun s'il n'y en a pas) ; un seul signalement (`ResolveQuestionReportCommand`) à la
  suppression de sa question (`TopicAvailabilityPolicy`, demandeur système).
  `QuestionReportSnapshot.differsFrom` dit si la question a changé depuis le signalement (bonne réponse, image, texte
  et réponses dans la langue du signalement, repli français).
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
    `QuestionReportReasons` (au moins une), `QuestionReportSnapshot` ;
  - un problème de validation ne porte pas d'identifiant d'agrégat (`urn:joutio:topic:nameEmpty`,
    `urn:joutio:media:urlTooLong`, `urn:joutio:moderation:noteTooLong`…).
- Constantes : `TopicRules.TRENDING_WINDOW`, `QuestionRules` (difficulté), `QuestionReportRules` (fenêtre).
- **Difficulté** : `QuestionDifficultyProjection` compte les réponses **humaines** (`QuestionAnsweredEvent` de game ;
  un timeout compte comme une erreur), une fois par partie, manche et joueur. Seuils 80/60/40 %, à partir de
  10 réponses (`QuestionRules.difficultyFor`), puis `UpdateQuestionDifficultyCommand`.

## Lectures fournies (`joutio-theme-domain`)

Records `@QueryModel` du paquet `query`. Le `@QueryHandler` renvoie le record tel qu'il est stocké (`version` =
séquence de son agrégat, ou version de la ligne pour un compteur), `null` s'il n'existe pas. Ces lectures sont
ponctuelles ; seule la veille de l'atelier (`SearchWorkshopTopicsQuery`, ci-dessous) reçoit des mises à jour.

- **Ressources** :
  - `GetTopicQuery` → `Topic` (détails, statut, fermeture et motif, équipe `team: TopicTeam`, sérialisée en `{ joueur: rôle }`) ;
  - `GetTopicPopularityQuery` → `TopicPopularity { followers, games, approvedQuestions, freshAt }` ;
  - `FindPublishedTopicByNameQuery(name)` → `TopicCard` publiée dont un nom égale `name` (normalisés par
    `TextQuery.normalize`, toute langue), `null` sinon.
- **Tirage** : `GetRandomApprovedQuestionsQuery(topicId, count, languages, difficulties, excludedQuestionIds)`
  (matchmaking). Une question doit avoir un contenu dans **toutes** les langues demandées ; difficulté et exclusions ne
  règlent que l'ordre (jamais jouée, puis difficulté cible, puis inconnue, puis le reste, au hasard à chaque rang).
  Pas de dédoublonnage par contenu.
- **Catalogue** (`SearchRequest` → `SearchResponse` du SDK, filtres en ET sur les colonnes de la vue
  `topic_card`) :
  - `SearchTopicCardsQuery` → `SearchResponse<TopicCard>`. Saisie libre (`SearchRequest.query`) dans les noms de
    toutes les langues (`search_text`). Filtres : `status`, `category` (`EQUALS` ou `IN`), `topicId` (`IN` : sujets
    suivis, préparés par le BFF depuis player), `official`, `creatorId`. Tris : `followers` (populaires), `games` (plus joués), `freshAt` (récents), `nameFr` ;
  - `GetTopicFacetsQuery(SearchRequest)` → `List<TopicFacetCount>` par univers ;
  - `GetTrendingTopicCardsQuery(limit)` : « En ce moment », parties créées sur `TopicRules.TRENDING_WINDOW`, puis
    toutes les parties, puis le nom ;
  - `CountImageReferencesQuery` (console médias).
- **Atelier**, lectures vues par un lecteur (`WorkshopViews` : droits, gel, questions jouables, plafonds), refusées
  hors de l'équipe (`urn:joutio:topic:notOwner`) :
  - `SearchWorkshopTopicsQuery(viewerId, SearchRequest)` → `SearchResponse<WorkshopTopic>` : sujets dont il est
    membre, brouillons compris (vue `workshop_topic`, une ligne par sujet et membre ; tri par défaut `updatedAt`
    décroissant). `WorkshopTopic { topic, role, actions, frozen, playableQuestions, countedQuestions, maxQuestions,
    moderation }`, modération à zéro pour qui ne modère pas, `todo()` = à valider + signalées. Requête d'abonnement du
    fil du BFF : les projections émettent le `TopicIdentifier` changé (sujet, équipe, questions, signalements) aux
    abonnements des membres (`WorkshopChanges`, membres d'avant et d'après) ;
  - `GetWorkshopTodoQuery(viewerId)` → `List<WorkshopTopic>` qui attendent le lecteur ;
  - `GetTopicWorkshopQuery(topicId, viewerId)` → `WorkshopTopic` ;
  - `GetCreationQuotaQuery(playerId)` → `CreationQuota { plan, publishedTopics, maxPublishedTopics,
    maxQuestionsPerTopic, frozen }` ;
  - `GetEditorQuestionsQuery(topicId, viewerId, SearchRequest)` → `SearchResponse<WorkshopQuestion { question,
    actions }>` : toutes pour un gestionnaire, les siennes pour un rédacteur (filtre `creatorId` forcé) ; saisie libre,
    filtres `status`, `translated`, tris `createdAt` (défaut, décroissant), `openReports`, `textFr` ;
  - `GetEditorQuestionQuery(questionId, viewerId)` → `WorkshopQuestion` ;
  - `GetReportedQuestionsQuery(viewerId, topicId)` → `List<ReportedQuestion>` (100 au plus, signalée le plus
    récemment d'abord) et `GetQuestionReportThreadQuery(viewerId, questionId)` → `QuestionReportThread`
    (signalements `TeamQuestionReport`, sans signalant), réservées à qui gère le sujet (`canManage`, staff compris).
- **Console** : `SearchEditorQuestionsQuery(SearchRequest)` → `SearchResponse<EditorQuestion>` (vue
  `question_editor` : question et compteurs de signalements ; filtres `topicId`, `status`, `difficulty`, `text`,
  `openReports`… ; tris `createdAt`, `lastReportedAt`, `openReports`…), `GetStaffQuestionDetailQuery` →
  `StaffQuestionDetail` (signalements avec signalant et relecteur), `GetStaffTopicOptionsQuery` →
  `List<StaffTopicOption>`, `GetQuestionReportStatsQuery`, `GetQuestionReportQuery`.

## Projections et persistance

- Groupe `theme-projection`, ordonné : `TopicProjection`, `QuestionProjection`, `QuestionReportProjection`
  (`@Order(0)`, read models et `question_report_count`), puis `TopicCountsProjection` (`@Order(10)`), puis
  `TopicAvailabilityPolicy` (`@Order(100)`). Aussi
  `QuestionDifficultyProjection`, `TopicSeedPolicyProjection`, `TopicDeletionPolicy`, `QuestionReportSuspensionPolicy`,
  `PlayerRightsProjection` (`player_rights`, migration `V5`). Migration `V6` : la bannière, seule image du sujet
  (`image_url` retirée, recopiée dans `banner_url` vide).
- **Compteurs recomptés depuis leurs sources** (`TopicCounts`) : abonnés (`topic_follower`, recopiés des
  `PlayerTopicFollowEvent` de player), parties (`topic_played_game`, depuis `GameCreatedEvent`, bots compris, datées
  pour « En ce moment »), questions par statut, signalements ouverts. `freshAt` avance à la publication et quand le
  nombre de questions approuvées change. Une ligne inchangée n'est ni écrite ni émise.
- Tables `*JpaEntity` à requêtes dérivées seulement (`DerivedQueriesTest`) ; valeurs par langue, contenus,
  raisons et snapshot en `jsonb`, par des records de stockage (`QuestionContentJson`, `QuestionReportSnapshotJson`)
  et les conversions `*Mapping` des adaptateurs, jamais les value objects tels quels ; `search_text` (noms d'un sujet, énoncés d'une question) stocké normalisé par `TextQuery.normalize` du SDK, champ texte de la saisie libre, index trigramme (migration `V7`). Vues `topic_card` et `question_editor`
  (migration `V3`), lues par `JpaSearchAdapter`. Migration `V8` : `question.text_fr` (énoncé français normalisé, tri
  alphabétique) et `question.translated` (contenu anglais), reportés dans `question_editor` ; vue `workshop_topic`
  (sujet × membre : rôle, statut, nom français, `updated_at`). Tirage, couverture et questions jouables comptés en mémoire.
- **Suppression de compte** (`AccountDeletionHandler`, groupe `account-deletion-theme`, par les ports) : ses sujets et
  leurs questions, ses questions ailleurs, ses signalements et ses suivis sont effacés, puis leurs agrégats dans
  l'event store ; il quitte les autres équipes ; un sujet publié qui passe sous le seuil est dépublié (`ACCOUNT_DELETION`).

### Mini-projection côté commande

Les faits des règles vivent dans des tables `cmd_*` (migration `V4`), réservées aux agrégats : aucune requête servie
ne les lit (règle ArchUnit de `ArchitectureTest`). Une ligne par fait, enregistrée par son identifiant, aucun
compteur incrémenté, donc rejouable sans dérive ; chaque table n'a qu'une source, un projecteur seul dans son groupe
(tracking, rejouable, son propre token). À la suppression d'un compte (agrégats effacés sans événement), chaque
projecteur efface ce qui le concerne.

- Groupe `theme-command-rights` (`TopicRightsProjector`, `TopicRightsRepositoryPort`), lu par
  `RequesterRightsPort`, `TopicTeamPort` et `CreationQuotaPort` :
  - `cmd_player_rights(player_id, plan, staff)` : recopiés d'identity (`UserPremiumGrantedEvent` → `PREMIUM`,
    `UserPremiumRevokedEvent` et `UserPremiumExpiredEvent` → `FREE` ; `UserStaffGrantedEvent`,
    `UserStaffRevokedEvent`), chaque fait ne changeant que sa part ; sans ligne, `FREE` et sans rôle ;
  - `cmd_topic_member(topic_id, player_id, role)`, index `player_id` : équipes des sujets (créateur à la création,
    membre ajouté, rôle changé, membre retiré, sujet supprimé).
- Groupe `theme-command-quota` (`CreationQuotaProjector`, `CreationQuotaRepositoryPort`), lu par
  `CreationQuotaPort` et `QuestionReportFactsPort` :
  - `cmd_creator_topic(topic_id, creator_id, status)`, index `(creator_id, status)` : sujets de theme (créé, publié,
    dépublié, fermé → brouillon, supprimé) ;
  - `cmd_topic_question(question_id, topic_id, author_id, status)`, index `(topic_id, status)` et `author_id` :
    questions de theme et leur statut ; `TopicQuota.COUNTED_QUESTIONS` choisit celles qui comptent.
- Groupe `theme-command-report` (`ReportedGameProjector`, `ReportedGameRepositoryPort`), lu par
  `QuestionReportFactsPort` :
  - `cmd_game(game_id, finished)` : `GameCreatedEvent`, terminée au `GameEndedEvent` (qui suit aussi un abandon),
    retirée au `GameCancelledEvent` ;
  - `cmd_game_seat(game_id, player_id)` : joueurs humains de la partie ;
  - `cmd_game_question(game_id, question_id, snapshot jsonb)` : les sept questions figées de `GameCreatedEvent`.

Contrats consommés : `joutio-game-domain`, `joutio-player-domain` (suivis), `joutio-identity-domain` (suppression
de compte, droits Premium et leur échéance, rôle d'administrateur). Aucune requête sortante.

## Seed du catalogue

- Un YAML par sujet : `src/main/resources/seed/topics/<univers>/<sujet>.yml` (~100 questions).
  `app.seed-data.enabled`, `.location`, `.image-base-url`.
  - `topic` : `id` stable, `name`, `description`, `category`, `bannerUrl?`, `pictogramUrl?`,
    `titles?` ;
  - `questions[]` : `text` (le français), `answers` A–D, `correctAnswer`, `imageUrl?`,
    `difficulty?`, `translations.en`.
  - Images en chemin relatif `wikipedia/<univers>/<fichier>`.
- `SeedDataLoader` valide chaque fichier ; un fichier invalide est ignoré sans bloquer les autres.
- `DataSeeder` est **auto-réparateur** et idempotent ; il envoie ses commandes granulaires par le `CommandGateway`
  au nom du compte système (`PlayerIdentifier.system()`) et lit les read models (un sujet fermé est laissé tel quel) :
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
  - bannière unique par sujet (`SeedTopicCoverUniquenessTest`) ;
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
