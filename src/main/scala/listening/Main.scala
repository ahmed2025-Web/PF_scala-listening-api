package listening

import cats.effect.{IO, IOApp}
import com.comcast.ip4s.*
import listening.api.{Routes, StatsEndpoints}
import listening.repo.EcouteRepository
import org.http4s.ember.server.EmberServerBuilder
import sttp.tapir.server.http4s.Http4sServerInterpreter
import sttp.tapir.swagger.SwaggerUIOptions
import sttp.tapir.swagger.bundle.SwaggerInterpreter

object Main extends IOApp.Simple:

  def run: IO[Unit] =
    EcouteRepository.inMemory.flatMap { repo =>
      val port = Port.fromString(sys.env.getOrElse("PORT", "8080"))
        .getOrElse(throw new IllegalArgumentException("PORT doit être un port valide"))
      val api = Routes.serverEndpoints(repo) ++ StatsEndpoints.serverEndpoints(repo)
      val swagger = SwaggerInterpreter(
        swaggerUIOptions = SwaggerUIOptions.default.pathPrefix(List("docs"))
      ).fromServerEndpoints[IO](api, "Scala Listening API", "0.1.0")
      val routes = Http4sServerInterpreter[IO]().toRoutes(api ++ swagger)

      EmberServerBuilder.default[IO]
        .withHost(ipv4"0.0.0.0")
        .withPort(port)
        .withHttpApp(routes.orNotFound)
        .build
        .useForever
    }
