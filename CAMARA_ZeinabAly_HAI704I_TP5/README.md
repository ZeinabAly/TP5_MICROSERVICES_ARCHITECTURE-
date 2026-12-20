# HAI704I - TP5 : Microservices

- **Prénoms et Nom :** Zéïnab Aly CAMARA 
- **Parcours :** M1 Informatique, Génie Logiciel, Université de Montpellier
- **Versions requises :** JDK 17 ou plus, Maven 3.9 ou plus, `curl`. Spring Boot 4.1.1 est téléchargé par Maven.
  Le script de tests demande `bash` (sous Windows : Git Bash ou WSL).
  Testé avec Java 25 sous Windows (PowerShell pour les `curl.exe`, Git Bash pour `run-tests.sh`).

## Contenu de l'archive

```
README.md      ce fichier
Report.pdf     une courte section par étape avec captures commentées, les trois réponses, usage de l'IA
source/        les quatre modules Maven (employee, payroll, equipment, onboarding), requests/, scripts/
```


## Compilation

Depuis le dossier `source/` :

    mvn clean package

## Démarrer les quatre services

Quatre terminaux, toujours depuis `source/` :

    java -jar employee/target/employe-rest.jar          (port 8080)
    java -jar payroll/target/payroll.jar                (port 8081)
    java -jar equipment/target/equipment.jar            (port 8082)
    java -jar onboarding/target/onboarding.jar          (port 8083)

Envoyer la requête du TP :

    curl -i -X POST http://localhost:8083/api/v1/onboardings -H "Content-Type: application/json" -d @requests/employee.json

Sous Windows PowerShell, écrire `curl.exe` au lieu de `curl` et mettre le fichier entre guillemets : `-d "@requests/employee.json"`.

## Réinitialiser les données

Redémarrer payroll et equipment (leurs données sont en mémoire). Arrêter employee et supprimer le dossier `donnees/`.
C'est nécessaire entre deux tests : `E-2001` existe déjà après un onboarding réussi.

## Lancer les tests

Chaque test redémarre les services avec une option, puis envoie la requête.

| Étape | Redémarrer avec | Statut attendu | État attendu ensuite |
|-------|-----------------|----------------|----------------------|
| 1. Cas normal | aucune option | **201**, `COMPLETED`, `LAPTOP-1` | employé, compte de paie et ordinateur existent |
| 2. Observer le problème | equipment `--equipment.stock=0` et onboarding `--onboarding.compensation=false` | **409** | l'employé **et** le compte de paie restent |
| 2. Saga (point de contrôle 2) | equipment `--equipment.stock=0` | **409** | ni employé, ni compte de paie, ni ordinateur |
| 3. Panne transitoire | payroll `--payroll.fail-first=2` | **201**, au moins 1,5 s | les trois existent (payroll a répondu 503 deux fois) |
| 3. Panne longue | payroll `--payroll.fail-first=99` | **503**, environ 1,5 s | plus rien |
| 3. Equipment arrêté | arrêter equipment | **202**, `EQUIPMENT_PENDING` | employé et compte de paie conservés |
| 3. Equipment lent | equipment `--equipment.delay-ms=6000` | **202** en moins de 5 s | employé et compte de paie conservés ; l'ordinateur apparaît 6 s plus tard |

Les options se donnent en ligne de commande du service concerné, par exemple
`java -jar payroll/target/payroll.jar --payroll.fail-first=2`.

### Tous les tests en une commande

    ./scripts/run-tests.sh

Il démarre et arrête lui-même les quatre services (les ports 8080 à 8083 doivent être libres), rejoue chaque cas du
tableau, vérifie les codes de statut et l'état des trois services, et écrit les traces dans `../traces/`.
Résultat obtenu sur les vrais services : **30 checks passed, 0 failed**. Il ne laisse rien en cours d'exécution et
supprime `donnees/`.


## Ce qui fonctionne et ce qui ne fonctionne pas

**Fonctionne**
- Étapes 0 à 3 : les trois clients, la Saga avec compensations dans l'ordre inverse, les timeouts, le retry
  (3 tentatives, 500 ms puis 1000 ms, uniquement sur « injoignable » ou 5xx), le repli `EQUIPMENT_PENDING`.
- Une compensation qui échoue est journalisée et n'empêche pas les suivantes.

**Limites (connues et non traitées)**
- `EQUIPMENT_PENDING` n'est qu'un statut : rien n'affecte l'ordinateur plus tard. Une personne ou une tâche devrait
  rejouer `POST /api/v1/assignments`, ce qui est sûr car equipment est idempotent.
- L'état de la Saga vit dans la mémoire de l'orchestrateur. S'il tombe entre deux étapes, aucune compensation ne s'exécute.
- Si la création de l'employé dépasse le timeout, on ignore si l'employé existe ; rien n'est compensé à cette étape.
- Equipment est appelé une seule fois, sans retry : un 5xx ou un timeout mène directement à `EQUIPMENT_PENDING`.
- `onboarding.compensation=false` n'existe que pour observer le problème de l'étape 2. À laisser à `true`.
