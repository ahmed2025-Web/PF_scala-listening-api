package listening.api

import cats.effect.IO
import io.circe.Codec
import listening.domain.Ecoute
import listening.repo.EcouteRepository
import listening.stats.Stats
import sttp.model.MediaType
import sttp.tapir.*
import sttp.tapir.json.circe.*
import sttp.tapir.server.ServerEndpoint

import java.nio.charset.StandardCharsets

/** Statistique d'un artiste : son nom et sa durée moyenne d'écoute. */
final case class ArtisteStat(artiste: String, moyenne: Double) derives Codec.AsObject, Schema

/** Endpoints de statistiques et d'export CSV, décrits avec Tapir.
  *
  * Comme pour les endpoints CRUD, la description est séparée de la logique :
  * les `PublicEndpoint` servent à générer les routes http4s et la documentation
  * Swagger, tandis que les fonctions `*Logic` branchent les endpoints sur le
  * repository et sur [[Stats]].
  */
object StatsEndpoints:

  /** Format de corps `text/csv`, utilisé pour l'export. */
  private case object TextCsv extends CodecFormat:
    override val mediaType: MediaType = MediaType.TextCsv

  /** Corps de réponse au format `text/csv`, encodé en UTF-8. */
  private val csvBody: EndpointIO.Body[String, String] =
    stringBodyAnyFormat(sttp.tapir.Codec.id(TextCsv, Schema.string), StandardCharsets.UTF_8)

  /** `GET /artistes/top?n=N` : top N des artistes par durée moyenne (200).
    *
    * Le paramètre `n` vaut 10 par défaut lorsqu'il est absent.
    */
  val topArtistes: PublicEndpoint[Int, Unit, List[ArtisteStat], Any] =
    endpoint.get
      .in("artistes" / "top")
      .in(query[Int]("n").default(10).description("Nombre d'artistes à renvoyer (10 par défaut)"))
      .out(jsonBody[List[ArtisteStat]])
      .summary("Top des artistes par durée moyenne d'écoute")
      .tag("Statistiques")

  /** `GET /ecoutes/export.csv` : exporte les écoutes en CSV (200).
    *
    * La réponse est proposée en téléchargement via `Content-Disposition`.
    */
  val exportCsv: PublicEndpoint[Unit, Unit, String, Any] =
    endpoint.get
      .in("ecoutes" / "export.csv")
      .out(csvBody)
      .out(header("Content-Disposition", "attachment; filename=\"ecoutes.csv\""))
      .summary("Exporter les écoutes en CSV")
      .tag("Écoutes")

  /** Calcule le top `n` des artistes à partir des écoutes du repository. */
  def topArtistesLogic(repo: EcouteRepository)(n: Int): IO[List[ArtisteStat]] =
    repo.list.map(ecoutes => Stats.topArtistes(ecoutes, n).map(ArtisteStat.apply))

  /** Exporte en CSV toutes les écoutes du repository. */
  def exportCsvLogic(repo: EcouteRepository): IO[String] =
    repo.list.map(Stats.toCsv)

  /** Associe chaque endpoint de statistiques à sa logique serveur. */
  def serverEndpoints(repo: EcouteRepository): List[ServerEndpoint[Any, IO]] =
    List(
      topArtistes.serverLogicSuccess(topArtistesLogic(repo)),
      exportCsv.serverLogicSuccess(_ => exportCsvLogic(repo))
    )

  /** Tous les endpoints de statistiques, pour la génération du Swagger. */
  val all: List[AnyEndpoint] =
    List(topArtistes, exportCsv)
