import xerial.sbt.Sonatype.autoImport.*
import xerial.sbt.Sonatype.{sonatypeCentralHost, sonatypeSettings}
enablePlugins(SbtPgp)
import sbtcrossproject.CrossPlugin.autoImport.{crossProject, CrossType}
import _root_.mdoc.MdocPlugin

// ===== Build‑wide Settings =====
ThisBuild / organization := "net.ghoula"
ThisBuild / versionScheme := Some("early-semver")
ThisBuild / scalaVersion := "3.9.0"
ThisBuild / semanticdbEnabled := true
ThisBuild / semanticdbVersion := scalafixSemanticdb.revision
ThisBuild / excludeDependencies += ExclusionRule("org.scala-lang", "scala-reflect")

// ===== Publishing Settings =====
ThisBuild / sonatypeRepository := sonatypeCentralHost
ThisBuild / sonatypeProfileName := "net.ghoula"
ThisBuild / sonatypeCredentialHost := sonatypeCentralHost
ThisBuild / publishTo := sonatypePublishToBundle.value
ThisBuild / licenses := Seq("MIT" -> url("https://opensource.org/licenses/MIT"))
ThisBuild / homepage := Some(url("https://github.com/hakimjonas/valar"))
ThisBuild / developers := List(
  Developer("hakimjonas", "Hakim Jonas Ghoula", "hakim@ghoula.net", url("https://github.com/hakimjonas"))
)
ThisBuild / scmInfo := Some(
  ScmInfo(url("https://github.com/hakimjonas/valar"), "scm:git@github.com:hakimjonas/valar.git")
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
ThisBuild / coverageMinimumStmtTotal := 80
ThisBuild / coverageFailOnMinimum := false
ThisBuild / coverageHighlighting := true

// ===== Project Definitions =====
lazy val root = (project in file("."))
  .aggregate(
    valarCoreJVM,
    valarMunitJVM,
    valarTranslatorJVM,
    valarBenchmarks
  )
  .settings(
    name := "valar-root",
    publish / skip := true
  )

lazy val valarCore = crossProject(JVMPlatform)
  .crossType(CrossType.Pure)
  .in(file("valar-core"))
  .settings(sonatypeSettings *)
  .settings(
    name := "valar-core",
    usePgpKeyHex("9614A0CE1CE76975"),
    useGpgAgent := true,
    // --- MiMa & TASTy-MiMa Configuration ---
    mimaPreviousArtifacts := Set.empty, // Will start enforcing binary compatibility after the 0.6.0 release
    tastyMiMaPreviousArtifacts := Set.empty, // Will start enforcing binary compatibility after the 0.6.0 release
    mimaFailOnNoPrevious := false, // Prevents MiMa from failing when no previous artifacts are set
    // --- Library Dependencies ---
    libraryDependencies ++= Seq(
      "io.github.cquiroz" %%% "scala-java-time" % "2.6.0",
      "io.github.cquiroz" %%% "scala-java-time-tzdb" % "2.6.0",
      "org.scalameta" %%% "munit" % "1.1.1" % Test
    )
  )
  .jvmSettings(
    mdocIn := file("docs-src"),
    mdocOut := file("."),
    addCommandAlias("prepare", "scalafixAll; scalafmtAll; scalafmtSbt"),
    addCommandAlias(
      "check",
      "scalafixAll --check; scalafmtCheckAll; scalafmtSbtCheck"
    )
  )
  .jvmConfigure(_.enablePlugins(MdocPlugin))

lazy val valarMunit = crossProject(JVMPlatform)
  .crossType(CrossType.Pure)
  .in(file("valar-munit"))
  .dependsOn(valarCore)
  .settings(sonatypeSettings *)
  .settings(
    name := "valar-munit",
    usePgpKeyHex("9614A0CE1CE76975"),
    useGpgAgent := true,
    mimaPreviousArtifacts := Set.empty, // Will start enforcing binary compatibility after the 0.6.0 release
    tastyMiMaPreviousArtifacts := Set.empty, // Will start enforcing binary compatibility after the 0.6.0 release
    mimaFailOnNoPrevious := false, // Prevents MiMa from failing when no previous artifacts are set
    libraryDependencies += "org.scalameta" %%% "munit" % "1.1.1"
  )
  .jvmSettings(
    mdocIn := file("docs-src/munit"),
    mdocOut := file("valar-munit"),
    mdocVariables := Map(
      "VERSION" -> version.value,
      "SCALA_VERSION" -> scalaVersion.value
    )
  )
  .jvmConfigure(_.enablePlugins(MdocPlugin))

lazy val valarTranslator = crossProject(JVMPlatform)
  .crossType(CrossType.Pure)
  .in(file("valar-translator"))
  .dependsOn(valarCore, valarMunit % Test)
  .settings(sonatypeSettings *)
  .settings(
    name := "valar-translator",
    usePgpKeyHex("9614A0CE1CE76975"),
    useGpgAgent := true,
    mimaPreviousArtifacts := Set.empty,
    tastyMiMaPreviousArtifacts := Set.empty,
    mimaFailOnNoPrevious := false, // Prevents MiMa from failing when no previous artifacts are set,
    libraryDependencies += "org.scalameta" %%% "munit" % "1.1.1" % Test
  )
  .jvmSettings(
    mdocIn := file("docs-src/translator"),
    mdocOut := file("valar-translator"),
    mdocVariables := Map(
      "VERSION" -> version.value,
      "SCALA_VERSION" -> scalaVersion.value
    )
  )
  .jvmConfigure(_.enablePlugins(MdocPlugin))

// ===== Benchmarks Module =====
lazy val valarBenchmarks = project
  .in(file("valar-benchmarks"))
  .dependsOn(valarCoreJVM)
  .enablePlugins(JmhPlugin)
  .settings(
    name := "valar-benchmarks",
    publish / skip := true,
    libraryDependencies ++= Seq(
      "org.openjdk.jmh" % "jmh-core" % "1.37",
      "org.openjdk.jmh" % "jmh-generator-annprocess" % "1.37"
    )
  )

// ===== Convenience Aliases =====
lazy val valarCoreJVM = valarCore.jvm
lazy val valarMunitJVM = valarMunit.jvm
lazy val valarTranslatorJVM = valarTranslator.jvm
