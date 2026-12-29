package org.wpilib.deployutils.deploy.artifact;

import javax.inject.Inject;

import org.gradle.api.artifacts.Configuration;
import org.gradle.api.artifacts.Dependency;
import org.gradle.api.provider.Property;
import org.wpilib.deployutils.deploy.target.RemoteTarget;

public class MavenArtifact extends FileArtifact {

    private final transient Property<Dependency> dependency;
    private final transient Property<Configuration> configuration;

    @Inject
    public MavenArtifact(String name, RemoteTarget target) {
        super(name, target);

        dependency = target.getProject().getObjects().property(Dependency.class);
        configuration = target.getProject().getObjects().property(Configuration.class);

        getFile().convention(target.getProject().provider(() ->
                configuration.isPresent() && dependency.isPresent() ? configuration.get().getSingleFile() : null));
    }

    public Property<Dependency> getDependency() {
        return dependency;
    }

    public Property<Configuration> getConfiguration() {
        return configuration;
    }
}
