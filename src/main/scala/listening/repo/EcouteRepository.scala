package listening.repo

import cats.effect.{IO, Ref}
import listening.domain.{Ecoute, EcouteError}

import java.util.UUID

/** Stockage des écoutes.
  *
  * Le stockage est partagé entre toutes les requêtes, donc les accès doivent
  * rester corrects même en concurrence. L'implémentation s'appuie sur un `Ref`
  * de Cats Effect : les lectures et écritures sont atomiques, sans verrou ni
  * mutation visible.
  */
trait EcouteRepository:

  /** Ajoute une écoute et renvoie l'identifiant généré. */
  def add(ecoute: Ecoute): IO[UUID]

  /** Renvoie l'écoute associée à l'id, ou `None` si elle n'existe pas. */
  def get(id: UUID): IO[Option[Ecoute]]

  /** Renvoie toutes les écoutes stockées. */
  def list: IO[List[Ecoute]]

  /** Renvoie toutes les écoutes stockées avec leur identifiant.
    *
    * Utile pour l'API : le client a besoin de l'id pour modifier ou supprimer
    * une écoute.
    */
  def entries: IO[List[(UUID, Ecoute)]]

  /** Remplace une écoute existante.
    *
    * Renvoie l'écoute modifiée, ou `EcouteNotFound` si l'id est inconnu.
    */
  def update(id: UUID, ecoute: Ecoute): IO[Either[EcouteError, Ecoute]]

  /** Supprime une écoute.
    *
    * Renvoie `Unit` si la suppression a eu lieu, ou `EcouteNotFound` si l'id
    * est inconnu.
    */
  def delete(id: UUID): IO[Either[EcouteError, Unit]]

object EcouteRepository:

  /** Crée un repository en mémoire, sûr en concurrence.
    *
    * L'état est un `Map[UUID, Ecoute]` encapsulé dans un `Ref` : chaque
    * opération se fait via `update` ou `modify`, qui sont atomiques. Plusieurs
    * requêtes simultanées ne peuvent donc ni se perdre ni se corrompre.
    */
  def inMemory: IO[EcouteRepository] =
    Ref.of[IO, Map[UUID, Ecoute]](Map.empty).map { ref =>
      new EcouteRepository:

        def add(ecoute: Ecoute): IO[UUID] =
          IO.randomUUID.flatMap(id => ref.update(_ + (id -> ecoute)).as(id))

        def get(id: UUID): IO[Option[Ecoute]] =
          ref.get.map(_.get(id))

        def list: IO[List[Ecoute]] =
          ref.get.map(_.values.toList)

        def entries: IO[List[(UUID, Ecoute)]] =
          ref.get.map(_.toList)

        def update(id: UUID, ecoute: Ecoute): IO[Either[EcouteError, Ecoute]] =
          ref.modify { ecoutes =>
            if ecoutes.contains(id) then (ecoutes + (id -> ecoute), Right(ecoute))
            else (ecoutes, Left(EcouteError.EcouteNotFound(id)))
          }

        def delete(id: UUID): IO[Either[EcouteError, Unit]] =
          ref.modify { ecoutes =>
            if ecoutes.contains(id) then (ecoutes - id, Right(()))
            else (ecoutes, Left(EcouteError.EcouteNotFound(id)))
          }
    }
