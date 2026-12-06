package listening.domain

import java.util.UUID

/** Erreurs métier. */
enum EcouteError:
  /** Écoute introuvable. */
  case EcouteNotFound(id: UUID)

  /** Écoute invalide, avec la liste des problèmes. */
  case InvalidEcoute(reasons: List[String])

object EcouteError:

  extension (error: EcouteError)
    /** Message d'erreur. */
    def message: String =
      error match
        case EcouteNotFound(id)      => s"Aucune écoute avec l'id $id"
        case InvalidEcoute(reasons) => s"Écoute invalide : ${reasons.mkString(", ")}"
