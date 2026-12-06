package listening.api

import io.circe.Codec
import listening.domain.{Ecoute, EcouteError}
import sttp.model.StatusCode
import sttp.tapir.*
import sttp.tapir.json.circe.*

import java.util.UUID

/** Réponse de `POST /ecoutes` : l'identifiant de l'écoute créée. */
final case class EcouteId(id: UUID) derives Codec.AsObject, Schema

/** Une écoute accompagnée de son identifiant, telle que renvoyée par `GET /ecoutes`. */
final case class EcouteEntry(id: UUID, ecoute: Ecoute) derives Codec.AsObject, Schema

/** Erreurs renvoyées par l'API, chacune associée à un code HTTP. */
sealed trait ApiError

object ApiError:

  /** 404 : la ressource demandée n'existe pas. */
  final case class NotFound(message: String) extends ApiError derives Codec.AsObject, Schema

  /** 400 : la requête est invalide. */
  final case class BadRequest(message: String) extends ApiError derives Codec.AsObject, Schema

  /** Traduit une erreur métier en erreur HTTP. */
  def from(error: EcouteError): ApiError =
    error match
      case EcouteError.EcouteNotFound(_) => NotFound(error.message)
      case EcouteError.InvalidEcoute(_)  => BadRequest(error.message)

/** Contrat des endpoints CRUD, décrit une seule fois avec Tapir.
  *
  * Ces descriptions servent à la fois à générer les routes http4s (voir
  * `Routes`) et la documentation Swagger.
  */
object Endpoints:

  /** Sortie d'erreur commune : 404 ou 400, avec un message JSON. */
  private val errors: EndpointOutput.OneOf[ApiError, ApiError] =
    oneOf[ApiError](
      oneOfVariant(StatusCode.NotFound, jsonBody[ApiError.NotFound].description("Écoute introuvable")),
      oneOfVariant(StatusCode.BadRequest, jsonBody[ApiError.BadRequest].description("Écoute invalide"))
    )

  /** Base commune : toutes les routes CRUD commencent par `/ecoutes`. */
  private val base = endpoint.in("ecoutes").tag("Écoutes")

  /** `POST /ecoutes` : ajoute une écoute et renvoie son UUID (201). */
  val createEcoute: PublicEndpoint[Ecoute, ApiError, EcouteId, Any] =
    base.post
      .in(jsonBody[Ecoute])
      .out(statusCode(StatusCode.Created))
      .out(jsonBody[EcouteId])
      .errorOut(errors)
      .summary("Ajouter une écoute")

  /** `PUT /ecoutes/{id}` : remplace une écoute existante et la renvoie (200). */
  val updateEcoute: PublicEndpoint[(UUID, Ecoute), ApiError, Ecoute, Any] =
    base.put
      .in(path[UUID]("id"))
      .in(jsonBody[Ecoute])
      .out(jsonBody[Ecoute])
      .errorOut(errors)
      .summary("Modifier une écoute")

  /** `DELETE /ecoutes/{id}` : supprime une écoute (204). */
  val deleteEcoute: PublicEndpoint[UUID, ApiError, Unit, Any] =
    base.delete
      .in(path[UUID]("id"))
      .out(statusCode(StatusCode.NoContent))
      .errorOut(errors)
      .summary("Supprimer une écoute")

  /** `GET /ecoutes` : liste toutes les écoutes avec leur id (200). */
  val listEcoutes: PublicEndpoint[Unit, Unit, List[EcouteEntry], Any] =
    base.get
      .out(jsonBody[List[EcouteEntry]])
      .summary("Lister les écoutes")

  /** Tous les endpoints CRUD, pour la génération du Swagger. */
  val all: List[AnyEndpoint] =
    List(createEcoute, updateEcoute, deleteEcoute, listEcoutes)
