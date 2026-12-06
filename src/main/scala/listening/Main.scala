package listening

import cats.effect.{IO, IOApp}

/** Point d'entrée de l'application. */
object Main extends IOApp.Simple:

  /** Lance l'application. */
  def run: IO[Unit] =
    IO.println("scala-listening-api : démarrage")
