# Gestion des stages et du suivi des étudiants

Mini-projet Spring Boot, IIT 2026-2027. L'application gère les étudiants en stage, les entreprises d'accueil, les enseignants encadrants et le suivi des stages.

## État du projet

| Partie | Responsable | État |
|---|---|---|
| SSR : contrôleurs MVC et pages Thymeleaf | Mokhtar Kotti | Fait |
| CSR : contrôleurs REST, DTO et client web | Taher Fetoui | Fait |
| Métier, persistance, tests et Docker | Saif Eddine Ayedi | Fait |

Une fois l'application lancée :

- interface SSR : <http://localhost:8080/>
- interface CSR : <http://localhost:8080/csr>
- API REST : <http://localhost:8080/api/stages>

## Lancer l'application

**Avec Docker** (application et MySQL) :

```bash
cp .env.example .env      # puis choisir un mot de passe dans .env
docker compose up --build
```

Options à activer dans `.env` :

- `APP_PORT=8090` : change le port de l'application si 8080 est déjà utilisé ;
- `COMPOSE_PROFILES=outils` : lance aussi Adminer pour consulter MySQL sur <http://localhost:8091> (serveur `db`, utilisateur `stages`, base `gestion_stages`, mot de passe de `.env`).

**Sans Docker ni MySQL** (Java 17, base H2 en mémoire et données de démo) :

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=h2,demo
```

**Avec un MySQL local** (XAMPP par exemple, utilisateur `root` sans mot de passe) :

```bash
./mvnw spring-boot:run
```

Sous Windows, remplacer `./mvnw` par `mvnw.cmd`. Dans PowerShell, mettre l'option `-D...` entre guillemets.

Vérification : <http://localhost:8080/actuator/health> doit répondre `{"status":"UP"}`.

## Tests

```bash
./mvnw test
```

Les tests utilisent H2 : aucun serveur n'est nécessaire. GitHub Actions lance aussi les tests et Docker à chaque push sur `main` et à chaque Pull Request.

## Organisation du code

```
src/main/java/tn/iit/stages
├── model        entités JPA et énumérations
├── repository   accès aux données (Spring Data JPA)
├── service      règles de gestion et transactions
├── exception    erreurs métier
├── config       données de démo
├── controller
│   ├── mvc      pages Thymeleaf (SSR)
│   └── api      API REST et gestion des erreurs JSON
└── dto          objets échangés en JSON
src/main/resources
├── templates    pages Thymeleaf
└── static/csr   client web CSR
rapport/         rapport LaTeX, à importer dans Overleaf
```

## Règles de développement

- Appeler les **services**, jamais les repositories.
- Valider la saisie avec `@Valid` : les contraintes sont sur les entités et les DTO.
- Déclarer les champs autorisés de chaque formulaire SSR avec `@InitBinder`.
- Traduire `RessourceIntrouvableException` en 404 et `RegleMetierException` en 409, ou en message dans le formulaire.
- Ne pas renvoyer les entités en JSON : passer par des DTO.
- Lire les étapes, réunions, observations, avancements et livrables avec les méthodes `lister...` des services de suivi, pas avec `stage.getEtapes()`.

| Besoin | Service |
|---|---|
| Gérer étudiants, enseignants, entreprises | `EtudiantService`, `EnseignantService`, `EntrepriseService` |
| Créer un stage, affecter un encadrant, statistiques | `StageService` |
| Étapes, réunions, observations | `SuiviEncadrantService` |
| Avancement, livrables | `SuiviEtudiantService` |

### Méthode de travail

```bash
git switch -c feature/ma-fonctionnalite
git push -u origin feature/ma-fonctionnalite
```

Ouvrir ensuite une Pull Request vers `main` et la faire relire par un autre membre.

## Limite connue

L'application n'a pas encore d'authentification. Les services vérifient qu'un enseignant ou un étudiant est rattaché au stage, mais pas l'identité de la personne connectée.
