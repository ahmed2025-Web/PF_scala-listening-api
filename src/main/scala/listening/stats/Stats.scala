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

  /** Exporte les écoutes au format CSV.
    *
    * La première ligne est l'en-tête `user;artiste;titre;genre;secondes`, puis
    * vient une ligne par écoute, avec `;` comme séparateur. Un champ contenant
    * un `;`, un `"` ou un saut de ligne est entouré de guillemets, et ses
    * guillemets internes sont doublés. Les lignes sont triées de façon
    * déterministe (artiste, titre, user, genre, secondes) car l'ordre d'une
    * `Map` n'est pas garanti. Une liste vide ne produit que l'en-tête. Les
    * lignes sont séparées par `\n`, avec un seul saut de ligne final.
    *
    * @param ecoutes les écoutes à exporter
    * @return le contenu CSV complet
    */
  def toCsv(ecoutes: List[Ecoute]): String =
    val entete = List("user", "artiste", "titre", "genre", "secondes")

    def echapper(champ: String): String =
      val aEchapper = champ.exists(c => c == ';' || c == '"' || c == '\n' || c == '\r')
      if aEchapper then s""""${champ.replace("\"", "\"\"")}""""
      else champ

    def ligne(ecoute: Ecoute): String =
      List(
        ecoute.user,
        ecoute.artiste,
        ecoute.titre,
        ecoute.genre,
        ecoute.secondes.toString
      ).map(echapper).mkString(";")

    val lignes =
      entete.mkString(";") ::
        ecoutes
          .sortBy(ecoute => (ecoute.artiste, ecoute.titre, ecoute.user, ecoute.genre, ecoute.secondes))
          .map(ligne)

    lignes.mkString("\n") + "\n"
