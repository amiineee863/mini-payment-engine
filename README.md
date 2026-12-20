# Mini payment engine

Un petit moteur de paiement en Java 21 / Spring Boot : créer un paiement, l'autoriser, le capturer, l'annuler, le rembourser.
Pas de front et pas de vraie banque. Le but c'est de pratiquer la conception (SOLID, design patterns, architecture hexagonale, TDD)
sur un sujet où on en a vraiment besoin, parce qu'avec de l'argent une erreur se voit tout de suite.

## Lancer

Il faut Java 21 et Docker (PostgreSQL démarre tout seul).

```bash
./mvnw spring-boot:run     # http://localhost:8080/swagger-ui.html
./mvnw verify              # tous les tests
```

Les requêtes prêtes à lancer sont dans `requests.http`. Comme dans un vrai environnement de test bancaire, certains montants
déclenchent une erreur : `x.51` = pas assez d'argent, `x.91` = banque en panne.

## Les états d'un paiement

![états](docs/states.png)

## Les patterns, et pourquoi

**State** (`PaymentState`) : la première version avait un `if (status != ...)` dans chaque méthode. Avec les remboursements
partiels ça devenait illisible. Maintenant tout est interdit par défaut et chaque état redéfinit seulement ce qu'il autorise.
L'avant / après est dans l'historique git, commit *"refactor: replace the status ifs with the State pattern"* : les tests n'ont pas bougé.

**Strategy** (`FeePolicy`) : carte, virement et wallet n'ont pas les mêmes frais. Une classe par règle. Si on oublie d'en
écrire une pour un nouveau moyen de paiement, l'application refuse de démarrer.

**Chain of Responsibility** (`FraudCheck`) : les contrôles de fraude passent l'un après l'autre et on s'arrête au premier problème.
J'utilise une liste au lieu du `next` classique : les contrôles ne se connaissent pas, et l'ordre se lit à un seul endroit
(le moins cher d'abord, celui qui interroge la base en dernier).

**Adapter** (`AlphaBankAdapter`, `BetaBankAdapter`) : une banque parle en centimes avec des codes `"00"`, `"51"`, l'autre en texte `"12,50"`
avec des exceptions. Les adapters traduisent, le reste du code ne voit que `BankGateway`.

**Observer** (`PaymentEvent`) : le paiement dit ce qui s'est passé, il ne sait pas qui écoute. L'audit est écrit *dans* la transaction
(jamais de changement sans trace), le reçu part *après* le commit (pas de reçu pour une capture annulée).

**Pas utilisé : Decorator** pour empiler les frais. C'est élégant mais il n'y a qu'un seul frais par paiement, donc ça compliquait pour rien.

![classes](docs/classes.png)

## SOLID dans le code

- **S** : une classe par cas d'utilisation (`CapturePayment`, `RefundPayment`...) au lieu d'un gros `PaymentService`
- **O** : nouveau contrôle de fraude = une nouvelle classe et une ligne dans `DomainConfig`
- **L** : les deux banques passent exactement les mêmes tests (`BankAdaptersTest`)
- **I** : le contrôle de fraude dépend de `PaymentCounter` (une méthode), pas de tout le repository
- **D** : le domaine et les cas d'utilisation définissent les interfaces, PostgreSQL et les banques les implémentent

## Architecture hexagonale

```
domain        les règles, en Java pur (ni Spring ni JPA)
application   les cas d'utilisation + les ports (interfaces)
adapter       web, postgres, banques, événements
config        crée les objets du domaine
```

Ce n'est pas juste une convention : `ArchitectureTest` (ArchUnit) casse le build si le domaine importe Spring.
J'ai accepté un compromis : la couche application utilise `@Service` et `@Transactional`.

## Les problèmes intéressants

**Le client envoie deux fois la même requête.** Après un timeout il ne sait pas si ça a marché. Avec le même `Idempotency-Key`
on lui rend le premier paiement. Un « select puis insert » laisse passer deux requêtes simultanées, donc c'est
`insert ... on conflict do nothing` qui décide.

**Deux captures en même temps.** `select ... for update` : la deuxième attend, puis reçoit un 409. `ConcurrencyTest` envoie
8 requêtes à la fois. Sans le verrou, il échoue.

**L'argent.** `0.1 + 0.2` avec des `double` donne `0.30000000000000004`. `Money` utilise `BigDecimal`, refuse de mélanger deux devises
et refuse `10.005` au lieu d'arrondir en silence.

![capture](docs/capture.png)

## TDD

Pour le domaine, les cas d'utilisation et les banques : un commit `test: ... (failing)`, puis le code, puis le refactor si besoin.
La plupart des tests tournent sans Spring ni base. Ceux de l'API utilisent un vrai PostgreSQL avec Testcontainers.

## Limites

- Si la banque accepte mais que notre commit échoue juste après, les deux ne sont plus d'accord. Il faudrait une réconciliation ou un outbox.
- Le verrou est gardé pendant l'appel à la banque. Avec une vraie banque lente ça bloquerait des connexions.
- Si l'application s'arrête juste après le commit, le reçu est perdu.
- Pas d'authentification, et seulement l'euro.

Les diagrammes sont faits avec PlantUML (sources dans `docs/`).
