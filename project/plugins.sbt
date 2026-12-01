// Formatting & linting
addSbtPlugin("org.scalameta" % "sbt-scalafmt" % "2.6.2")
addSbtPlugin("ch.epfl.scala" % "sbt-scalafix" % "0.14.10")

// Documentation
addSbtPlugin("org.scalameta" % "sbt-mdoc" % "2.10.0")

// Publishing & release
addSbtPlugin("com.github.sbt" % "sbt-pgp" % "2.4.0")
addSbtPlugin("com.github.sbt" % "sbt-dynver" % "5.2.0")

// --- Compatibility Tools ---
// For binary compatibility checking
addSbtPlugin("com.typesafe" % "sbt-mima-plugin" % "1.2.1")

// Benchmarking
addSbtPlugin("pl.project13.scala" % "sbt-jmh" % "0.4.8")

// Code coverage
addSbtPlugin("org.scoverage" % "sbt-scoverage" % "2.4.4")
