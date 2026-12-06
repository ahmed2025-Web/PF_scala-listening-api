package listening

import cats.effect.IO
import io.circe.Decoder
import io.circe.parser.decode
import io.circe.syntax.*
import listening.api.{EcouteEntry, EcouteId, Routes}
import listening.domain.Ecoute
import listening.repo.EcouteRepository
import org.http4s.*
import org.http4s.circe.*
import org.http4s.implicits.*

import java.util.UUID

class ApiSpec extends munit.CatsEffectSuite:

  val exemple = Ecoute("alice", "Daft Punk", "One More Time", "electro", 320)

  def app: IO[HttpApp[IO]] =
    EcouteRepository.inMemory.map(repo => Routes.httpRoutes(repo).orNotFound)

  def ecouteUri(id: UUID): Uri = Uri.unsafeFromString(s"/ecoutes/$id")

  def post(http: HttpApp[IO], ecoute: Ecoute): IO[Response[IO]] =
    http.run(Request[IO](Method.POST, uri"/ecoutes").withEntity(ecoute.asJson))

  def body[A: Decoder](resp: Response[IO]): IO[A] =
    resp.as[String].map(s => decode[A](s).fold(e => fail(e.getMessage), identity))

  def created(http: HttpApp[IO], ecoute: Ecoute): IO[UUID] =
    post(http, ecoute).flatMap(body[EcouteId]).map(_.id)

  test("GET /ecoutes sur un stockage vide renvoie une liste vide"):
    for
      http    <- app
      resp    <- http.run(Request[IO](Method.GET, uri"/ecoutes"))
      entries <- body[List[EcouteEntry]](resp)
    yield
      assertEquals(resp.status, Status.Ok)
      assertEquals(entries, Nil)

  test("POST /ecoutes valide renvoie 201 et l'id, visible dans GET /ecoutes"):
    for
      http    <- app
      resp    <- post(http, exemple)
      id      <- body[EcouteId](resp)
      list    <- http.run(Request[IO](Method.GET, uri"/ecoutes"))
      entries <- body[List[EcouteEntry]](list)
    yield
      assertEquals(resp.status, Status.Created)
      assertEquals(entries, List(EcouteEntry(id.id, exemple)))

  test("POST /ecoutes invalide renvoie 400"):
    for
      http <- app
      resp <- post(http, exemple.copy(secondes = 0))
    yield assertEquals(resp.status, Status.BadRequest)

  test("POST /ecoutes avec un JSON mal formé renvoie 400"):
    for
      http <- app
      resp <- http.run(
                Request[IO](Method.POST, uri"/ecoutes")
                  .withEntity("{pas du json")
                  .withContentType(headers.`Content-Type`(MediaType.application.json))
              )
    yield assertEquals(resp.status, Status.BadRequest)

  test("PUT /ecoutes/{id} modifie l'écoute et renvoie 200"):
    val modifiee = exemple.copy(secondes = 400)
    for
      http    <- app
      id      <- created(http, exemple)
      resp    <- http.run(Request[IO](Method.PUT, ecouteUri(id)).withEntity(modifiee.asJson))
      ecoute  <- body[Ecoute](resp)
      list    <- http.run(Request[IO](Method.GET, uri"/ecoutes"))
      entries <- body[List[EcouteEntry]](list)
    yield
      assertEquals(resp.status, Status.Ok)
      assertEquals(ecoute, modifiee)
      assertEquals(entries, List(EcouteEntry(id, modifiee)))

  test("PUT /ecoutes/{id} sur un id inconnu renvoie 404"):
    for
      http <- app
      resp <- http.run(Request[IO](Method.PUT, ecouteUri(UUID.randomUUID())).withEntity(exemple.asJson))
    yield assertEquals(resp.status, Status.NotFound)

  test("PUT /ecoutes/{id} avec une écoute invalide renvoie 400 et ne modifie rien"):
    for
      http    <- app
      id      <- created(http, exemple)
      resp    <- http.run(Request[IO](Method.PUT, ecouteUri(id)).withEntity(exemple.copy(user = "").asJson))
      list    <- http.run(Request[IO](Method.GET, uri"/ecoutes"))
      entries <- body[List[EcouteEntry]](list)
    yield
      assertEquals(resp.status, Status.BadRequest)
      assertEquals(entries, List(EcouteEntry(id, exemple)))

  test("DELETE /ecoutes/{id} renvoie 204 puis 404 au second appel"):
    for
      http    <- app
      id      <- created(http, exemple)
      first   <- http.run(Request[IO](Method.DELETE, ecouteUri(id)))
      second  <- http.run(Request[IO](Method.DELETE, ecouteUri(id)))
      list    <- http.run(Request[IO](Method.GET, uri"/ecoutes"))
      entries <- body[List[EcouteEntry]](list)
    yield
      assertEquals(first.status, Status.NoContent)
      assertEquals(second.status, Status.NotFound)
      assertEquals(entries, Nil)
