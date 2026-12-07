package listening

import cats.effect.IO
import cats.syntax.all.*
import io.circe.Decoder
import io.circe.parser.decode
import listening.api.{ArtisteStat, StatsEndpoints}
import listening.domain.Ecoute
import listening.repo.EcouteRepository
import listening.stats.Stats
import org.http4s.*
import org.http4s.circe.*
import org.http4s.implicits.*
import sttp.tapir.server.http4s.Http4sServerInterpreter

class StatsApiSpec extends munit.CatsEffectSuite:

  def ecoute(artiste: String, secondes: Int, titre: String = "titre"): Ecoute =
    Ecoute("alice", artiste, titre, "genre", secondes)

  def app(ecoutes: List[Ecoute]): IO[HttpApp[IO]] =
    EcouteRepository.inMemory
      .flatMap(repo => ecoutes.traverse_(repo.add).as(repo))
      .map(repo =>
        Http4sServerInterpreter[IO]()
          .toRoutes(StatsEndpoints.serverEndpoints(repo))
          .orNotFound
      )

  def body[A: Decoder](resp: Response[IO]): IO[A] =
    resp.as[String].map(s => decode[A](s).fold(e => fail(e.getMessage), identity))

  test("GET /artistes/top?n=N renvoie le top N"):
    val ecoutes = List(
      ecoute("Daft Punk", 100),
      ecoute("Daft Punk", 200),
      ecoute("Justice", 300),
      ecoute("Air", 50)
    )
    for
      http <- app(ecoutes)
      resp <- http.run(Request[IO](Method.GET, uri"/artistes/top?n=2"))
      top  <- body[List[ArtisteStat]](resp)
    yield
      assertEquals(resp.status, Status.Ok)
      assertEquals(top, List(ArtisteStat("Justice", 300.0), ArtisteStat("Daft Punk", 150.0)))

  test("GET /artistes/top sans n utilise la valeur par défaut 10"):
    val ecoutes = (1 to 11).toList.map(i => ecoute(s"Artiste $i", i))
    for
      http <- app(ecoutes)
      resp <- http.run(Request[IO](Method.GET, uri"/artistes/top"))
      top  <- body[List[ArtisteStat]](resp)
    yield
      assertEquals(resp.status, Status.Ok)
      assertEquals(top.size, 10)
      assertEquals(top.head, ArtisteStat("Artiste 11", 11.0))
      assertEquals(top.last, ArtisteStat("Artiste 2", 2.0))

  test("GET /ecoutes/export.csv renvoie du text/csv avec le bon contenu"):
    val ecoutes = List(
      Ecoute("bob", "Justice", "D.A.N.C.E", "electro", 240),
      Ecoute("alice", "Daft Punk", "One More Time", "electro", 320)
    )
    for
      http <- app(ecoutes)
      resp <- http.run(Request[IO](Method.GET, uri"/ecoutes/export.csv"))
      csv  <- resp.as[String]
    yield
      assertEquals(resp.status, Status.Ok)
      assert(
        resp.headers
          .get[headers.`Content-Type`]
          .exists(ct => ct.mediaType.mainType == "text" && ct.mediaType.subType == "csv")
      )
      assertEquals(csv, Stats.toCsv(ecoutes))
      assert(csv.startsWith("user;artiste;titre;genre;secondes\n"))
