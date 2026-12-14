// CI only (copied to ~/.gradle/init.d by the workflow). GitHub-hosted runners get HTTP 429 from
// repo.maven.apache.org now and then, which fails whole jobs. Google's Maven Central mirror is
// tried first; the repositories in the settings files stay behind it as the fallback.
val mirror = "https://maven-central.storage-download.googleapis.com/maven2/"

beforeSettings {
    pluginManagement.repositories { maven(mirror) { name = "MavenCentralGoogleMirror" } }
    dependencyResolutionManagement.repositories { maven(mirror) { name = "MavenCentralGoogleMirror" } }
}
