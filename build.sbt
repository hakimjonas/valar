import _root_.mdoc.MdocPlugin

// ===== Build‑wide Settings =====
ThisBuild / organization := "net.ghoula"
ThisBuild / versionScheme := Some("early-semver")
ThisBuild / scalaVersion := "3.9.0"
ThisBuild / semanticdbEnabled := true
ThisBuild / semanticdbVersion := scalafixSemanticdb.revision
ThisBuild / excludeDependencies += ExclusionRule("org.scala-lang", "scala-reflect")

// ===== Publishing Settings =====
// Maven Central (Central Portal) is the single publication target. Release bundles are staged
// locally with `publishSigned` and uploaded with `sonaRelease` (built-in sbt 2 support);
// credentials are read from SONATYPE_USERNAME / SONATYPE_PASSWORD.
ThisBuild / publishTo := {
  val centralSnapshots = "https://central.sonatype.com/repository/maven-snapshots/"
  if (isSnapshot.value) Some("central-snapshots" at centralSnapshots)
  else localStaging.value
}
ThisBuild / publishMavenStyle := true
ThisBuild / pomIncludeRepository := { _ => false }
ThisBuild / licenses := Seq("MIT" -> uri("https://opensource.org/licenses/MIT"))
ThisBuild / homepage := Some(uri("https://github.com/hakimjonas/valar"))
ThisBuild / description := "Validation library for Scala 3 with derived validators and structured errors."
ThisBuild / developers := List(
  Developer("hakimjonas", "Hakim Jonas Ghoula", "hakim@ghoula.net", uri("https://github.com/hakimjonas"))
)
ThisBuild / scmInfo := Some(
  ScmInfo(uri("https://github.com/hakimjonas/valar"), "scm:git@github.com:hakimjonas/valar.git")
)

// ===== Compiler Settings =====
ThisBuild / scalacOptions ++= Seq(
  "-deprecation",
  "-feature",
  "-unchecked",
  "-Werror",
  "-Wunused:all",
  "-no-indent"
)
ThisBuild / javacOptions ++= Seq("--release", "25")

// ===== Code Coverage Settings =====
// Measured on 2026-12-01: valar-core 72.40% statement and 76.47% branch; valar-munit and
// valar-translator 100% on both. The floors sit just under the measured values.
ThisBuild / coverageMinimumStmtTotal := 72
ThisBuild / coverageMinimumBranchTotal := 76
ThisBuild / coverageFailOnMinimum := true
ThisBuild / coverageHighlighting := true

// ===== Project Definitions =====
lazy val root = (project in file("."))
  .aggregate(
    valarCore,
    valarMunit,
    valarTranslator,
    valarBenchmarks
  )
  .settings(
    name := "valar-root",
    publish / skip := true
  )

lazy val valarCore = (project in file("valar-core"))
  .settings(
    name := "valar-core",
    usePgpKeyHex("9614A0CE1CE76975"),
    useGpgAgent := true,
    // --- MiMa Configuration ---
    mimaPreviousArtifacts := Set("net.ghoula" %% "valar-core" % "0.6.0"),
    // --- Library Dependencies ---
    libraryDependencies ++= Seq(
      "io.github.cquiroz" %% "scala-java-time" % "2.6.0",
      "io.github.cquiroz" %% "scala-java-time-tzdb" % "2.6.0",
      "org.scalameta" %% "munit" % "1.1.1" % Test
    ),
    mdocIn := file("docs-src"),
    mdocOut := file(".")
  )
  .enablePlugins(MdocPlugin)

lazy val valarMunit = (project in file("valar-munit"))
  .dependsOn(valarCore)
  .settings(
    name := "valar-munit",
    usePgpKeyHex("9614A0CE1CE76975"),
    useGpgAgent := true,
    mimaPreviousArtifacts := Set("net.ghoula" %% "valar-munit" % "0.6.0"),
    libraryDependencies += "org.scalameta" %% "munit" % "1.1.1",
    mdocIn := file("valar-munit/docs"),
    mdocOut := file("valar-munit")
  )
  .enablePlugins(MdocPlugin)

lazy val valarTranslator = (project in file("valar-translator"))
  .dependsOn(valarCore, valarMunit % Test)
  .settings(
    name := "valar-translator",
    usePgpKeyHex("9614A0CE1CE76975"),
    useGpgAgent := true,
    mimaPreviousArtifacts := Set("net.ghoula" %% "valar-translator" % "0.6.0"),
    libraryDependencies += "org.scalameta" %% "munit" % "1.1.1" % Test,
    mdocIn := file("valar-translator/docs"),
    mdocOut := file("valar-translator")
  )
  .enablePlugins(MdocPlugin)

// ===== Benchmarks Module =====
lazy val valarBenchmarks = (project in file("valar-benchmarks"))
  .dependsOn(valarCore)
  .enablePlugins(JmhPlugin)
  .settings(
    name := "valar-benchmarks",
    publish / skip := true,
    libraryDependencies ++= Seq(
      "org.openjdk.jmh" % "jmh-core" % "1.37",
      "org.openjdk.jmh" % "jmh-generator-annprocess" % "1.37"
    )
  )

// ===== Command Aliases =====
addCommandAlias("prepare", "scalafixAll; scalafmtAll; scalafmtSbt")
addCommandAlias("check", "scalafixAll --check; scalafmtCheckAll; scalafmtSbtCheck")
