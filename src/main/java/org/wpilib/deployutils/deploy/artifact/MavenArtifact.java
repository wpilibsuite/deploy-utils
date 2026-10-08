package org.wpilib.deployutils.deploy.artifact;

import java.io.File;

import javax.inject.Inject;

import org.gradle.api.artifacts.Configuration;
import org.gradle.api.artifacts.Dependency;
import org.gradle.api.provider.Property;
import org.wpilib.deployutils.deploy.target.RemoteTarget;

public class MavenArtifact extends FileArtifact {

    private final Property<Dependency> dependency;
    private final Property<Configuration> configuration;

    @Inject
    public MavenArtifact(String name, RemoteTarget target) {
        super(name, target);

        dependency = target.getProject().getObjects().property(Dependency.class);
        configuration = target.getProject().getObjects().property(Configuration.class);

        getPreWorkerThread().add(cfg -> {
            if (!configuration.isPresent() || !dependency.isPresent()) {
                return;
            }
            getFile().set(resolveFile());
        });
    }

    public Property<Dependency> getDependency() {
        return dependency;
    }

    public Property<Configuration> getConfiguration() {
        return configuration;
    }

    @Override
    protected File resolveFile() {
        if (!configuration.isPresent() || !dependency.isPresent()) {
            return super.resolveFile();
        }
        return configuration.get().getSingleFile();
    }
}
