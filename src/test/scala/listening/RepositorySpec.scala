package listening

import cats.effect.IO
import cats.syntax.parallel.*
import listening.domain.Ecoute
import listening.repo.EcouteRepository

import java.util.UUID

class RepositorySpec extends munit.CatsEffectSuite:

  val exemple = Ecoute("alice", "Daft Punk", "One More Time", "electro", 320)

  test("add puis get retrouve l'écoute") {
    for
      repo  <- EcouteRepository.inMemory
      id    <- repo.add(exemple)
      found <- repo.get(id)
    yield assertEquals(found, Some(exemple))
  }

  test("list renvoie toutes les écoutes ajoutées") {
    for
      repo <- EcouteRepository.inMemory
      _    <- repo.add(exemple)
      _    <- repo.add(exemple.copy(titre = "Harder Better Faster Stronger"))
      all  <- repo.list
    yield assertEquals(all.size, 2)
  }

  test("entries renvoie les écoutes avec leur id") {
    for
      repo    <- EcouteRepository.inMemory
      id      <- repo.add(exemple)
      entries <- repo.entries
    yield assertEquals(entries, List(id -> exemple))
  }

  test("update modifie une écoute existante") {
    for
      repo  <- EcouteRepository.inMemory
      id    <- repo.add(exemple)
      res   <- repo.update(id, exemple.copy(secondes = 400))
      found <- repo.get(id)
    yield
      assert(res.isRight)
      assertEquals(found.map(_.secondes), Some(400))
  }

  test("update sur un id inconnu renvoie une erreur") {
    for
      repo <- EcouteRepository.inMemory
      res  <- repo.update(UUID.randomUUID(), exemple)
    yield assert(res.isLeft)
  }

  test("delete supprime l'écoute") {
    for
      repo  <- EcouteRepository.inMemory
      id    <- repo.add(exemple)
      _     <- repo.delete(id)
      found <- repo.get(id)
    yield assertEquals(found, None)
  }

  test("delete sur un id inconnu renvoie une erreur") {
    for
      repo <- EcouteRepository.inMemory
      res  <- repo.delete(UUID.randomUUID())
    yield assert(res.isLeft)
  }

  test("1000 ajouts concurrents : aucune écoute perdue") {
    for
      repo <- EcouteRepository.inMemory
      _    <- (1 to 1000).toList.parTraverse(_ => repo.add(exemple))
      all  <- repo.list
    yield assertEquals(all.size, 1000)
  }
