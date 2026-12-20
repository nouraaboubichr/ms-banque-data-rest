# TP — Gestion des comptes bancaires avec Spring Data REST

Projet Maven Java 17, préparé à partir de Spring Initializr et adapté à Spring Boot 3.5.8 (annotations JPA `jakarta.persistence`). Il expose automatiquement les repositories JPA, sans contrôleur REST écrit manuellement.

## Lancement

1. Extraire le ZIP et ouvrir `ms-banque-data-rest` dans IntelliJ IDEA ou Eclipse comme projet Maven. Choisir un JDK 17 ou supérieur compatible.
2. Fermer l'ancien serveur bancaire s'il utilise déjà le port 8082.
3. Exécuter `MsBanqueApplication` ou lancer dans le terminal du projet :

```bash
mvn spring-boot:run
```

Sans Maven installé, utiliser `./mvnw spring-boot:run` (Linux/macOS) ou `mvnw.cmd spring-boot:run` (Windows).

Le démarrage crée deux clients de démonstration (Amal et Ali) et trois comptes avec des soldes aléatoires. La base H2 est en mémoire et perd ses données à l'arrêt. Cette application sans authentification est un TP local, pas un service bancaire de production.

## Console H2

- URL : http://localhost:8082/h2-console
- Driver : `org.h2.Driver`
- JDBC URL : `jdbc:h2:mem:banque`
- Utilisateur : `sa`
- Mot de passe : vide

Requêtes :
```sql
SELECT * FROM CLIENT;
SELECT * FROM COMPTE;
SELECT c.ID, c.SOLDE, c.TYPE, cl.NOM
FROM COMPTE c LEFT JOIN CLIENT cl ON c.CLIENT_ID = cl.ID;
```

## Endpoints automatiques

| Méthode | URL (sur http://localhost:8082) | Fonction |
|---|---|---|
| GET | /api | Racine de l'API |
| GET | /api/comptes | Liste HAL des comptes avec IDs |
| GET | /api/comptes/1 | Compte 1 |
| POST | /api/comptes | Ajouter un compte |
| PUT | /api/comptes/1 | Remplacer les propriétés d'un compte |
| PATCH | /api/comptes/1 | Modifier partiellement un compte |
| DELETE | /api/comptes/1 | Supprimer un compte |
| GET | /api/clients | Liste des clients |
| GET | /api/comptes/1?projection=solde | Solde |
| GET | /api/comptes/1?projection=mobile | Solde et type |
| GET | /api/comptes?page=0&size=2 | Pagination |
| GET | /api/comptes?page=0&size=2&sort=solde,desc | Tri décroissant |
| GET | /api/clients/1/comptes | Comptes d'Amal |
| GET | /api/comptes/1/client | Client du compte 1 |
| GET | /api/comptes/1/client?projection=clientDetails | Projection nom et email |
| GET | /api/comptes/search/byType?t=EPARGNE | Comptes épargne |
| GET | /api/comptes/search/byType?t=COURANT | Comptes courants |

Les réponses Spring Data REST utilisent HAL JSON : `_embedded.comptes`, `_links` et (pour les collections paginées) `page`. Les projections modifient les propriétés métiers mais ne retirent pas nécessairement les liens hypermédia. Ce n'est pas un mécanisme de contrôle d'accès.

L'association `Compte.client` est la partie propriétaire (clé étrangère `client_id`). La relation inverse est `Client.comptes`. Aucun effacement en cascade des comptes n'est configuré lors de la suppression d'un client.

## Tester les écritures

Dans Postman, SoapUI ou le fichier `api-tests.http` d'IntelliJ, envoyer pour POST /api/comptes :

```json
{
  "solde": 1500.0,
  "dateCreation": "2024-11-01",
  "type": "COURANT",
  "client": "http://localhost:8082/api/clients/1"
}
```

Le serveur répond 201 et fournit l'URL de la ressource créée. Pour remplacer les données avec PUT, utiliser cette URL et un corps complet. Pour PATCH, envoyer simplement `{"solde":2000.0}` avec `Content-Type: application/merge-patch+json`. Pour supprimer, appeler DELETE sur l'URL créée.

## Tests JUnit

```bash
mvn test
```

Les tests JUnit démarrent un véritable serveur HTTP sur un port disponible, avec une base H2 séparée `banque_test`. Ils couvrent l'exposition des IDs, les projections, les liens entre ressources, la recherche, la pagination, le tri et le CRUD. Le compte de test est supprimé après les écritures.

<img width="808" height="469" alt="image" src="https://github.com/user-attachments/assets/ba9b36f0-0529-4652-8bb0-c303c83198c5" />
<img width="852" height="449" alt="image" src="https://github.com/user-attachments/assets/6af55394-a8c3-4812-af58-04cc13706e0d" />
<img width="835" height="465" alt="image" src="https://github.com/user-attachments/assets/cb5b4a1f-8044-4525-83fd-0b3f75cb5b6a" />
<img width="831" height="464" alt="image" src="https://github.com/user-attachments/assets/3fc36440-42b7-4c7d-ab50-f3734b18832d" />
<img width="799" height="582" alt="image" src="https://github.com/user-attachments/assets/e79ae029-589e-4c88-a90c-07c1b1e945bf" />





