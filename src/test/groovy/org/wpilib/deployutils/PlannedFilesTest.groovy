package org.wpilib.deployutils

import java.util.stream.Stream

import org.gradle.api.Project
import org.gradle.testfixtures.ProjectBuilder
import org.wpilib.deployutils.deploy.CommandDeployResult
import org.wpilib.deployutils.deploy.DeployExtension
import org.wpilib.deployutils.deploy.artifact.Artifact
import org.wpilib.deployutils.deploy.artifact.CommandArtifact
import org.wpilib.deployutils.deploy.artifact.FileArtifact
import org.wpilib.deployutils.deploy.artifact.FileCollectionArtifact
import org.wpilib.deployutils.deploy.artifact.FileTreeArtifact
import org.wpilib.deployutils.deploy.artifact.JavaClasspathArtifact
import org.wpilib.deployutils.deploy.artifact.PlannedFiles
import org.wpilib.deployutils.deploy.cache.CacheMethod
import org.wpilib.deployutils.deploy.context.DeployContext
import org.wpilib.deployutils.deploy.sessions.SessionController
import org.wpilib.deployutils.deploy.target.RemoteTarget
import org.wpilib.deployutils.deploy.target.location.DeployLocation
import org.wpilib.deployutils.log.ETLogger
import spock.lang.Specification
import spock.lang.TempDir

class PlannedFilesTest extends Specification {
  @TempDir File tempDir
  Project project
  RemoteTarget target

  def setup() {
    project = ProjectBuilder.builder().withProjectDir(tempDir).build()
    project.pluginManager.apply(DeployUtils)
    target = project.extensions.getByType(DeployExtension).targets.create('test', RemoteTarget)
    target.directory = '/home/test'
  }

  File file(String path, String content = path) {
    File f = new File(tempDir, path)
    f.parentFile.mkdirs()
    f.text = content
    return f
  }

  // Deploys the artifact the same way ArtifactDeployWorker does, recording every file put
  Map<String, File> deployAndRecord(Artifact artifact) {
    artifact.preWorkerThread.each { it.execute(artifact) }
    Map<String, File> puts = [:]
    DeployContext root = new RecordingDeployContext(target.directory, puts)
    artifact.deploy(root.subContext(artifact.directory.get()))
    return puts
  }

  def "FileArtifact plan matches deploy"() {
    given:
    def artifact = target.artifacts.create('single', FileArtifact) {
      it.directory.set('sub')
      it.file.set(file('a.txt'))
      it.filename.set('renamed.txt')
    }

    when:
    PlannedFiles plan = artifact.plannedFiles

    then:
    plan.files.keySet() == ['/home/test/sub/renamed.txt'] as Set
    plan.cleanedDirectories.isEmpty()
    plan.files == deployAndRecord(artifact)
  }

  def "FileCollectionArtifact plan matches deploy with absolute directory"() {
    given:
    def artifact = target.artifacts.create('collection', FileCollectionArtifact) {
      it.directory.set('/opt/lib')
      it.files.set(project.files(file('x/one.so'), file('y/two.so')))
    }

    when:
    PlannedFiles plan = artifact.plannedFiles

    then:
    plan.files.keySet() == ['/opt/lib/one.so', '/opt/lib/two.so'] as Set
    plan.files == deployAndRecord(artifact)
  }

  def "FileTreeArtifact plan matches deploy and reports deleteOldFiles directory"() {
    given:
    file('tree/top.json')
    file('tree/nested/deep.json')
    def artifact = target.artifacts.create('tree', FileTreeArtifact) {
      it.directory.set('deploy')
      it.files.set(project.fileTree(new File(tempDir, 'tree')))
      it.deleteOldFiles.set(true)
    }

    when:
    PlannedFiles plan = artifact.plannedFiles

    then:
    plan.files.keySet() == ['/home/test/deploy/top.json', '/home/test/deploy/nested/deep.json'] as Set
    plan.cleanedDirectories == ['/home/test/deploy'] as Set
    plan.files == deployAndRecord(artifact)
  }

  def "JavaClasspathArtifact plan matches deploy after preWorkerThread runs"() {
    given:
    project.pluginManager.apply('java')
    def cp = project.configurations.create('cp')
    project.dependencies.add('cp', project.files(file('libs/dep1.jar'), file('libs/dep2.jar')))
    def artifact = target.artifacts.create('classpath', JavaClasspathArtifact) {
      it.directory.set('/home/test/classpath')
      it.configuration = cp
      it.jar = project.tasks.jar
    }

    when:
    artifact.preWorkerThread.each { it.execute(artifact) }
    PlannedFiles plan = artifact.plannedFiles

    then:
    // The jar has not been built, so only the configuration's files exist
    plan.files.keySet() == ['/home/test/classpath/dep1.jar', '/home/test/classpath/dep2.jar'] as Set
    plan.files == deployAndRecord(artifact)
  }

  def "Artifacts without planned files return EMPTY"() {
    given:
    def artifact = target.artifacts.create('cmd', CommandArtifact) {
      it.command = 'echo hi'
    }

    expect:
    artifact.plannedFiles.is(PlannedFiles.EMPTY)
  }

  static class RecordingDeployContext implements DeployContext {
    final String workingDir
    final Map<String, File> puts

    RecordingDeployContext(String workingDir, Map<String, File> puts) {
      this.workingDir = workingDir
      this.puts = puts
    }

    String getWorkingDir() { workingDir }
    SessionController getController() { null }
    ETLogger getLogger() { null }
    DeployLocation getDeployLocation() { null }
    String friendlyString() { 'recording' }

    CommandDeployResult execute(String command) { new CommandDeployResult(command, '', 0) }

    void put(Map<String, File> files, CacheMethod cache) {
      files.each { k, v -> puts[PathUtils.combine(workingDir, k)] = v }
    }

    void put(File source, String dest, CacheMethod cache) { put([(dest): source], cache) }

    void put(Set<File> files, CacheMethod cache) {
      put(files.collectEntries { [(it.name): it] } as Map<String, File>, cache)
    }

    void put(InputStream source, String dest) {}
    void delete(Stream<String> files) {}
    void putStringFiles(Map<String, String> files) {}

    DeployContext subContext(String dir) {
      new RecordingDeployContext(PathUtils.combine(workingDir, dir), puts)
    }
  }
}
