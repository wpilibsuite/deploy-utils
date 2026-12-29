package org.wpilib.deployutils

import org.gradle.testkit.runner.GradleRunner
import spock.lang.Specification
import spock.lang.TempDir

import static org.gradle.testkit.runner.TaskOutcome.SUCCESS

class ConfigurationCacheTest extends Specification {
  @TempDir File projectDir

  def "dry deployment rediscovers the target and deploys current files on cache reuse"() {
    given:
    new File(projectDir, 'settings.gradle').text = "rootProject.name = 'sample'"
    new File(projectDir, 'build.gradle').text = '''
      plugins {
        id 'java'
        id 'org.wpilib.DeployUtils'
      }
      deploy {
        targets {
          robot(getTargetTypeClass('RemoteTarget')) {
            directory = '/robot'
            locations {
              mock(getLocationTypeClass('SshDeployLocation')) {
                user = 'example'
                address = 'example.invalid'
              }
            }
            artifacts {
              app(getArtifactTypeClass('JavaClasspathArtifact')) {
                jar = tasks.jar
                configuration = configurations.runtimeClasspath
              }
              data(getArtifactTypeClass('FileTreeArtifact')) { files = fileTree('data') }
              command(getArtifactTypeClass('CommandArtifact')) { command = 'echo hello' }
            }
          }
        }
      }
    '''
    def data = new File(projectDir, 'data')
    data.mkdirs()
    def runner = GradleRunner.create().withProjectDir(projectDir).withPluginClasspath()
        .withArguments('clean', 'deploy', 'listTypeClasses', '-Pdeploy-dry', '--offline',
                       '--configuration-cache', '--configuration-cache-problems=fail')

    when:
    runner.build()
    new File(data, 'added.txt').text = 'new data'
    def result = runner.build()

    then:
    result.output.contains('Configuration cache entry reused')
    result.task(':discoverrobot').outcome == SUCCESS
    result.output.contains('Using DrySessionController for target robot')
    result.output.contains('sample.jar')
    result.output.contains('added.txt')
    result.output.contains('echo hello')
    result.output.contains('SshDeployLocation')
  }
}
