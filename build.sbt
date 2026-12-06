val scala3Version = "3.10.0"

val http4sV     = "0.23.30"
val circeV      = "0.14.10"
val tapirV      = "1.11.10"
val catsEffectV = "3.5.7"

lazy val root = project
  .in(file("."))
  .settings(
    name := "scala-listening-api",
    version := "0.1.0-SNAPSHOT",
    scalaVersion := scala3Version,
    scalacOptions ++= Seq("-deprecation", "-feature"),
    libraryDependencies ++= Seq(
      "org.typelevel"               %% "cats-effect"             % catsEffectV,
      "org.http4s"                  %% "http4s-ember-server"     % http4sV,
      "org.http4s"                  %% "http4s-circe"            % http4sV,
      "org.http4s"                  %% "http4s-dsl"              % http4sV,
      "io.circe"                    %% "circe-generic"           % circeV,
      "com.softwaremill.sttp.tapir" %% "tapir-http4s-server"     % tapirV,
      "com.softwaremill.sttp.tapir" %% "tapir-json-circe"        % tapirV,
      "com.softwaremill.sttp.tapir" %% "tapir-swagger-ui-bundle" % tapirV,
      // tests
      "org.scalameta" %% "munit"             % "1.3.6" % Test,
      "org.typelevel" %% "munit-cats-effect" % "2.0.0" % Test
    )
  )
