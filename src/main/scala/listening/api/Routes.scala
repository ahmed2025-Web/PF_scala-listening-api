package listening.api

import cats.effect.IO
import cats.syntax.all.*
import listening.domain.Ecoute
import listening.repo.EcouteRepository
import org.http4s.HttpRoutes
import sttp.tapir.server.ServerEndpoint
import sttp.tapir.server.http4s.Http4sServerInterpreter

import java.util.UUID

/** Branchement des endpoints CRUD sur le repository.
  *
  * La logique reste purement fonctionnelle : la validation renvoie un `Either`,
  * les erreurs métier sont traduites en erreurs HTTP, et la concurrence est
  * gérée par le `Ref` du repository.
  */
object Routes:

  /** Valide l'écoute puis l'ajoute ; renvoie son id, ou 400 si elle est invalide. */
  def create(repo: EcouteRepository)(ecoute: Ecoute): IO[Either[ApiError, EcouteId]] =
    Ecoute
      .validate(ecoute)
      .traverse(repo.add)
      .map(_.bimap(ApiError.from, EcouteId(_)))

  /** Valide l'écoute puis remplace celle d'id donné ; 400 si invalide, 404 si inconnue. */
  def update(repo: EcouteRepository)(id: UUID, ecoute: Ecoute): IO[Either[ApiError, Ecoute]] =
    Ecoute
      .validate(ecoute)
      .flatTraverse(repo.update(id, _))
      .map(_.leftMap(ApiError.from))

  /** Supprime l'écoute d'id donné ; 404 si elle n'existe pas. */
  def delete(repo: EcouteRepository)(id: UUID): IO[Either[ApiError, Unit]] =
    repo.delete(id).map(_.leftMap(ApiError.from))

  /** Liste toutes les écoutes avec leur id. */
  def list(repo: EcouteRepository): IO[List[EcouteEntry]] =
    repo.entries.map(_.map(EcouteEntry.apply))

  /** Associe chaque endpoint CRUD à sa logique serveur. */
  def serverEndpoints(repo: EcouteRepository): List[ServerEndpoint[Any, IO]] =
    List(
      Endpoints.createEcoute.serverLogic(create(repo)),
      Endpoints.updateEcoute.serverLogic((id, ecoute) => update(repo)(id, ecoute)),
      Endpoints.deleteEcoute.serverLogic(delete(repo)),
      Endpoints.listEcoutes.serverLogicSuccess(_ => list(repo))
    )

  /** Routes http4s générées par Tapir à partir des endpoints CRUD. */
  def httpRoutes(repo: EcouteRepository): HttpRoutes[IO] =
    Http4sServerInterpreter[IO]().toRoutes(serverEndpoints(repo))
