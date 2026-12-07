package listening.stats

import listening.domain.Ecoute

/** Statistiques calculées sur les écoutes.
  *
  * Toutes les fonctions sont pures : elles ne dépendent que de leur argument et
  * ne produisent aucun effet de bord.
  */
object Stats:

  /** Renvoie les `n` artistes ayant la plus grande durée moyenne d'écoute.
    *
    * La moyenne d'un artiste est calculée sur **toutes** ses écoutes : une même
    * chanson écoutée dix fois compte dix fois, il n'y a pas de regroupement par
    * titre. Le résultat est trié par moyenne décroissante, puis par nom
    * d'artiste croissant en cas d'égalité. Un `n` négatif ou nul renvoie une
    * liste vide.
    *
    * @param ecoutes les écoutes à analyser
    * @param n       le nombre maximal d'artistes à renvoyer
    * @return une liste de couples `(artiste, moyenne)` triée
    */
  def topArtistes(ecoutes: List[Ecoute], n: Int): List[(String, Double)] =
    if n <= 0 then List.empty
    else
      ecoutes
        .groupMapReduce(_.artiste)(ecoute => (ecoute.secondes.toLong, 1L)) {
          case ((somme1, compte1), (somme2, compte2)) =>
            (somme1 + somme2, compte1 + compte2)
        }
        .toList
        .map { case (artiste, (somme, compte)) =>
          (artiste, somme.toDouble / compte.toDouble)
        }
        .sortBy { case (artiste, moyenne) => (-moyenne, artiste) }
        .take(n)
