// Formatting & linting
addSbtPlugin("org.scalameta" % "sbt-scalafmt" % "2.5.4")
addSbtPlugin("ch.epfl.scala" % "sbt-scalafix" % "0.14.7")

// Documentation
addSbtPlugin("org.scalameta" % "sbt-mdoc" % "2.9.1")

// Publishing & release
addSbtPlugin("com.github.sbt" % "sbt-pgp" % "2.3.2")
addSbtPlugin("org.xerial.sbt" % "sbt-sonatype" % "3.12.2")
addSbtPlugin("com.github.sbt" % "sbt-dynver" % "5.1.1")

// Cross-platform builds
addSbtPlugin("org.portable-scala" % "sbt-crossproject" % "1.3.2")

// --- Compatibility Tools ---
// For binary compatibility checking
addSbtPlugin("com.typesafe" % "sbt-mima-plugin" % "1.1.4")
// For TASTy compatibility checking (for Scala 3 inlines/macros)
addSbtPlugin("ch.epfl.scala" % "sbt-tasty-mima" % "1.3.0")

// Benchmarking
addSbtPlugin("pl.project13.scala" % "sbt-jmh" % "0.4.8")

// Code coverage
addSbtPlugin("org.scoverage" % "sbt-scoverage" % "2.4.4")
