// sbt-ghoula is published to GitHub Packages, which requires a read:packages token.
resolvers += "GitHub Packages sbt-ghoula" at "https://maven.pkg.github.com/hakimjonas/sbt-ghoula"

credentials ++= ghoulaCredentials

lazy val ghoulaCredentials: Seq[Credentials] =
  sys.env.get("GITHUB_TOKEN") match {
    case Some(token) =>
      Seq(Credentials("GitHub Package Registry", "maven.pkg.github.com", "hakimjonas", token))
    case None =>
      val file = Path.userHome / ".sbt" / "credentials"
      if (file.isFile) Seq(Credentials(file)) else Seq.empty
  }

// Formatting, linting, documentation, MiMa, JMH, coverage and shared compiler options.
addSbtPlugin("net.ghoula" % "sbt-ghoula" % "0.1.4")

// Publishing & release
addSbtPlugin("com.github.sbt" % "sbt-pgp" % "2.4.0")
addSbtPlugin("com.github.sbt" % "sbt-dynver" % "5.2.0")
