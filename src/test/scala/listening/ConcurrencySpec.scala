package listening

import cats.effect.IO
import cats.syntax.parallel.*
import listening.domain.Ecoute
import listening.repo.EcouteRepository

class ConcurrencySpec extends munit.CatsEffectSuite:

  val exemple = Ecoute("alice", "Daft Punk", "One More Time", "electro", 320)

  test("100 delete en parallèle sur le même id : un seul réussit") {
    for
      repo    <- EcouteRepository.inMemory
      id      <- repo.add(exemple)
      results <- (1 to 100).toList.parTraverse(_ => repo.delete(id))
      all     <- repo.list
    yield
      assertEquals(results.count(_.isRight), 1)
      assertEquals(all, Nil)
  }

  test("ajouts et suppressions en parallèle : le compte est bon") {
    for
      repo  <- EcouteRepository.inMemory
      ids   <- (1 to 500).toList.parTraverse(_ => repo.add(exemple))
      _     <- (
                 ids.parTraverse(repo.delete),
                 (1 to 500).toList.parTraverse(_ => repo.add(exemple))
               ).parTupled
      all   <- repo.list
    yield assertEquals(all.size, 500)
  }

  test("100 update en parallèle sur le même id : toutes réussissent, une seule valeur reste") {
    for
      repo    <- EcouteRepository.inMemory
      id      <- repo.add(exemple)
      results <- (1 to 100).toList.parTraverse(n => repo.update(id, exemple.copy(secondes = n)))
      found   <- repo.get(id)
      all     <- repo.list
    yield
      assert(results.forall(_.isRight))
      assert(found.exists(e => (1 to 100).contains(e.secondes)))
      assertEquals(all.size, 1)
  }
