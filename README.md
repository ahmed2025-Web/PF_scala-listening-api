# PF_scala-listening-api

Projet de Programmation Fonctionnelle en Scala.

API REST pour gérer des écoutes de musique. Une écoute a cette forme :

```scala
Ecoute(user: String, artiste: String, titre: String, genre: String, secondes: Int)
```

Les écoutes sont stockées en mémoire dans une `Map[UUID, Ecoute]`.

## Groupe

- Ahmed Amine El Amri
- Salma El Annaby
- Justin Chapon
- Lyna Slifi
- Nabil Bennacer

## Prérequis

- JDK 17 ou plus
- sbt

## Lancer le projet

```bash
git clone https://github.com/ahmed2025-Web/PF_scala-listening-api.git
cd PF_scala-listening-api
sbt run
```

L'API tourne sur http://localhost:8080 et le Swagger sur http://localhost:8080/docs.
Si le port 8080 est occupé, lance `PORT=18080 sbt run`.

## Endpoints

| Méthode | Route                  | Description                                   |
|---------|------------------------|-----------------------------------------------|
| POST    | `/ecoutes`             | Ajoute une écoute, renvoie son UUID           |
| PUT     | `/ecoutes/{id}`        | Modifie une écoute                            |
| DELETE  | `/ecoutes/{id}`        | Supprime une écoute                           |
| GET     | `/ecoutes`             | Liste les écoutes                             |
| GET     | `/ecoutes/export.csv`  | Exporte les écoutes en CSV                    |
| GET     | `/artistes/top?n=N`    | Top N des artistes par durée moyenne d'écoute |

Pour `/artistes/top`, la durée moyenne d'un artiste est calculée sur **toutes**
ses écoutes : une même chanson écoutée plusieurs fois compte à chaque écoute
(pas de regroupement par titre).

Exemple :

```bash
curl -X POST http://localhost:8080/ecoutes \
  -H "Content-Type: application/json" \
  -d '{"user":"alice","artiste":"Daft Punk","titre":"One More Time","genre":"electro","secondes":320}'

curl http://localhost:8080/artistes/top?n=3
```

## Tests

```bash
sbt test
```
