package listening

import io.circe.parser.decode
import io.circe.syntax.*
import listening.domain.{Ecoute, EcouteError}

class EcouteSpec extends munit.FunSuite:

  val valide = Ecoute("alice", "Daft Punk", "One More Time", "electro", 320)

  test("une écoute correcte passe la validation"):
    assertEquals(Ecoute.validate(valide), Right(valide))

  test("secondes à 0 est refusé"):
    assertEquals(
      Ecoute.validate(valide.copy(secondes = 0)),
      Left(EcouteError.InvalidEcoute(List("secondes doit être > 0")))
    )

  test("toutes les erreurs sont renvoyées"):
    val result = Ecoute.validate(Ecoute(" ", "", "x", "y", -5))
    assertEquals(
      result,
      Left(EcouteError.InvalidEcoute(List("user est vide", "artiste est vide", "secondes doit être > 0")))
    )

  test("aller-retour JSON"):
    assertEquals(decode[Ecoute](valide.asJson.noSpaces), Right(valide))
