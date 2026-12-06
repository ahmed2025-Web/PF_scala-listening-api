package listening.domain

import io.circe.Codec
import sttp.tapir.Schema

/** Une écoute de musique. */
final case class Ecoute(
    user: String,
    artiste: String,
    titre: String,
    genre: String,
    secondes: Int
) derives Codec.AsObject, Schema

object Ecoute:

  /** Vérifie que les champs ne sont pas vides et que secondes > 0. */
  def validate(ecoute: Ecoute): Either[EcouteError, Ecoute] =
    val errors = List(
      Option.when(ecoute.user.trim.isEmpty)("user est vide"),
      Option.when(ecoute.artiste.trim.isEmpty)("artiste est vide"),
      Option.when(ecoute.titre.trim.isEmpty)("titre est vide"),
      Option.when(ecoute.genre.trim.isEmpty)("genre est vide"),
      Option.when(ecoute.secondes <= 0)("secondes doit être > 0")
    ).flatten
    if errors.isEmpty then Right(ecoute)
    else Left(EcouteError.InvalidEcoute(errors))
