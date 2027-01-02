// AVBox's source fork of the Media3 ExoPlayer 1.11.1 renderer (Apache-2.0).
// Remove when the upstream renderer builder exposes replayable frames (b/391109644).
// Only MediaCodecVideoRenderer and its nested classes are rebuilt. Keep the original
// Android resources, annotations, shrinker rules, manifest and all other classes.
import java.security.MessageDigest
import java.util.zip.ZipFile
import org.gradle.api.artifacts.type.ArtifactTypeDefinition

val catalog = extensions.getByType<VersionCatalogsExtension>().named("libs")
val mediaVersion = catalog.findVersion("media3").get().requiredVersion
check(mediaVersion == "1.11.1") { "Revalidate the Media3 replay extension before changing Media3 versions" }
val upstream = "androidx.media3:media3-exoplayer:$mediaVersion"
val upstreamAar = configurations.create("replayOriginalAar") { isTransitive = false }
val upstreamSrc = configurations.create("replayOriginalSources") { isTransitive = false }
val compilerDeps = configurations.create("replayCompilerDeps") {
    attributes {
        attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage.JAVA_API))
        attribute(Category.CATEGORY_ATTRIBUTE, objects.named(Category.LIBRARY))
    }
}
val androidBoot = extra["replayBootClasspath"] as FileCollection
val compilerJars = compilerDeps.incoming.artifactView {
    attributes.attribute(ArtifactTypeDefinition.ARTIFACT_TYPE_ATTRIBUTE, "android-classes-jar")
}.files
val work = layout.buildDirectory.dir("media3-replay")
val mediaPath = "androidx/media3/exoplayer/video/MediaCodecVideoRenderer"

abstract class PrepareReplayRenderer : DefaultTask() {
    @get:InputFile @get:PathSensitive(PathSensitivity.NONE)
    abstract val original: RegularFileProperty
    @get:InputFile @get:PathSensitive(PathSensitivity.NONE)
    abstract val sources: RegularFileProperty
    @get:OutputDirectory abstract val output: DirectoryProperty

    private fun checked(file: File, hash: String): ZipFile {
        val actual = MessageDigest.getInstance("SHA-256").digest(file.readBytes())
        check(java.util.HexFormat.of().formatHex(actual) == hash) { "Unexpected Media3 input: ${file.name}" }
        return ZipFile(file)
    }

    @TaskAction fun prepare() {
        val dir = output.get().asFile.apply { mkdirs() }
        checked(original.get().asFile, "588592baec110837c33ce0c82bb76464203e6b0621177bbe5d88779001a6f1ed").use { aar ->
            aar.getInputStream(aar.getEntry("classes.jar")).use { input ->
                dir.resolve("original.jar").outputStream().use { input.copyTo(it) }
            }
        }
        val source = checked(sources.get().asFile, "a13b3e52cf278f147020d9b98f29ebd5a19e1dc0798f02595c6849291eb33233").use { jar ->
            val entry = jar.getEntry("androidx/media3/exoplayer/video/MediaCodecVideoRenderer.java")
            jar.getInputStream(entry).bufferedReader().use { it.readText() }
        }
        fun String.insertAfter(anchor: String, addition: String): String {
            check(contains(anchor) && indexOf(anchor) == lastIndexOf(anchor)) { "Media3 source changed: $anchor" }
            return replace(anchor, anchor + "\n" + addition)
        }
        val patched = source
            .insertAfter("private final boolean ownsVideoSink;", "  private final boolean enableReplayableCache;")
            .insertAfter("private boolean buildCalled;", """
    private boolean enableReplayableCache;

    /** Enables precise effect updates for paused frames. Disabled by default. */
    @CanIgnoreReturnValue
    public Builder setEnableReplayableCache(boolean enable) {
      this.enableReplayableCache = enable;
      return this;
    }""".trimStart('\n'))
            .insertAfter("ownsVideoSink = videoSink == null;", "    enableReplayableCache = builder.enableReplayableCache;")
            .insertAfter(".setEnablePlaylistMode(true)", "        .setEnableReplayableCache(enableReplayableCache)")
        dir.resolve("MediaCodecVideoRenderer.java").writeText(
            "// Modified by AVBox: expose opt-in replayable frames on the renderer builder.\n" + patched
        )
    }
}

val prepareReplay = tasks.register<PrepareReplayRenderer>("prepareReplayRenderer") {
    original.set(layout.file(upstreamAar.elements.map { it.single().asFile }))
    sources.set(layout.file(upstreamSrc.elements.map { it.single().asFile }))
    output.set(work.map { it.dir("upstream") })
}
val compileReplay = tasks.register<JavaCompile>("compileReplayRenderer") {
    source(prepareReplay.flatMap { it.output.file("MediaCodecVideoRenderer.java") })
    classpath = androidBoot + files(prepareReplay.flatMap { it.output.file("original.jar") }) + compilerJars
    destinationDirectory.set(work.map { it.dir("compiled") })
    sourceCompatibility = "1.8"
    targetCompatibility = "1.8"
    options.encoding = "UTF-8"
    options.compilerArgs.addAll(listOf("-proc:none", "-Xlint:-options"))
}
val replayJar = tasks.register<Zip>("jarReplayRenderer") {
    from(zipTree(prepareReplay.flatMap { it.output.file("original.jar") })) {
        exclude("$mediaPath.class", "$mediaPath\$*.class")
    }
    from(compileReplay.flatMap { it.destinationDirectory })
    duplicatesStrategy = DuplicatesStrategy.FAIL
    archiveFileName.set("classes.jar")
    destinationDirectory.set(work.map { it.dir("jar") })
}
val replayAar = tasks.register<Zip>("assembleReplayExoplayer") {
    from(zipTree(prepareReplay.flatMap { it.original })) { exclude("classes.jar") }
    from(replayJar.flatMap { it.archiveFile })
    duplicatesStrategy = DuplicatesStrategy.FAIL
    archiveFileName.set("media3-exoplayer-$mediaVersion-avbox.aar")
    destinationDirectory.set(work.map { it.dir("aar") })
}

// Local AARs carry no POM. Preserve the pinned release's API/runtime dependency edges.
configurations.named("implementation") { exclude(group = "androidx.media3", module = "media3-exoplayer") }
dependencies {
    add(upstreamAar.name, "$upstream@aar")
    add(upstreamSrc.name, "$upstream:sources@jar")
    add(compilerDeps.name, upstream)
    add(compilerDeps.name, "org.checkerframework:checker-qual:3.43.0")
    add(compilerDeps.name, "com.google.errorprone:error_prone_annotations:2.50.0")
    add(compilerDeps.name, catalog.findLibrary("androidx-annotation").get())
    for (part in listOf("common", "container", "datasource", "decoder", "extractor", "database")) {
        add("implementation", "androidx.media3:media3-$part:$mediaVersion")
    }
    add("runtimeOnly", "androidx.annotation:annotation:1.6.0")
    add("runtimeOnly", "androidx.exifinterface:exifinterface:1.3.6")
    add("implementation", files(replayAar.flatMap { it.archiveFile }))
}
