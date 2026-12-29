package org.wpilib.deployutils.deploy.artifact;

import javax.inject.Inject;

import org.gradle.api.provider.Property;
import org.gradle.api.provider.Provider;
import org.gradle.api.tasks.TaskProvider;
import org.gradle.api.tasks.bundling.Jar;
import org.wpilib.deployutils.deploy.target.RemoteTarget;

@Deprecated
public class JavaArtifact extends FileArtifact {

    @Inject
    @Deprecated
    public JavaArtifact(String name, RemoteTarget target) {
        super(name, target);

        jarProvider = target.getProject().getObjects().property(Jar.class);

        dependsOn(jarProvider);
    }

    private final transient Property<Jar> jarProvider;

    @Deprecated
    public Provider<Jar> getJarProvider() {
        return jarProvider;
    }

    @Deprecated
    public void setJarTask(TaskProvider<Jar> jarTask) {
        jarProvider.set(jarTask);
        getFile().set(jarTask.get().getArchiveFile().map(x -> x.getAsFile()));
    }

    public void setJarTask(Jar jarTask) {
        jarProvider.set(jarTask);
        dependsOn(jarTask);
        getFile().set(jarTask.getArchiveFile().map(x -> x.getAsFile()));
    }
}
