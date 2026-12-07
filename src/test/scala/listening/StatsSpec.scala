package listening

import listening.domain.Ecoute
import listening.stats.Stats

class StatsSpec extends munit.FunSuite:

  def ecoute(artiste: String, secondes: Int, titre: String = "titre"): Ecoute =
    Ecoute("alice", artiste, titre, "genre", secondes)

  test("calcule la durée moyenne par artiste"):
    val ecoutes = List(
      ecoute("Daft Punk", 100),
      ecoute("Daft Punk", 200),
      ecoute("Justice", 300)
    )
    assertEquals(
      Stats.topArtistes(ecoutes, 10),
      List("Justice" -> 300.0, "Daft Punk" -> 150.0)
    )

  test("trie par moyenne décroissante"):
    val ecoutes = List(
      ecoute("A", 10),
      ecoute("B", 30),
      ecoute("C", 20)
    )
    assertEquals(
      Stats.topArtistes(ecoutes, 3).map(_._1),
      List("B", "C", "A")
    )

  test("départage les égalités par nom croissant"):
    val ecoutes = List(
      ecoute("Zoe", 50),
      ecoute("Alice", 50),
      ecoute("Bob", 50)
    )
    assertEquals(
      Stats.topArtistes(ecoutes, 3).map(_._1),
      List("Alice", "Bob", "Zoe")
    )

  test("renvoie une liste vide si n est nul ou négatif"):
    val ecoutes = List(ecoute("A", 10))
    assertEquals(Stats.topArtistes(ecoutes, 0), List.empty)
    assertEquals(Stats.topArtistes(ecoutes, -3), List.empty)

  test("renvoie une liste vide pour une liste d'écoutes vide"):
    assertEquals(Stats.topArtistes(List.empty, 5), List.empty)

  test("une même chanson écoutée plusieurs fois compte à chaque écoute"):
    val ecoutes = List(
      ecoute("A", 10, "X"),
      ecoute("A", 10, "X"),
      ecoute("A", 10, "X"),
      ecoute("A", 90, "Y")
    )
    assertEquals(
      Stats.topArtistes(ecoutes, 1),
      List("A" -> 30.0)
    )

  test("limite le résultat aux n premiers artistes"):
    val ecoutes = List(
      ecoute("A", 10),
      ecoute("B", 20),
      ecoute("C", 30)
    )
    assertEquals(
      Stats.topArtistes(ecoutes, 2),
      List("C" -> 30.0, "B" -> 20.0)
    )
