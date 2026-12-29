package org.wpilib.deployutils.deploy.target;

import java.util.List;

import org.gradle.api.DefaultTask;
import org.gradle.api.internal.PolymorphicDomainObjectContainerInternal;
import org.gradle.api.provider.Provider;
import org.gradle.api.tasks.TaskAction;
import org.gradle.api.tasks.UntrackedTask;

@UntrackedTask(because = "Helper task")
public class ListTypeClassesTask extends DefaultTask {
    private String targetName;
    private Provider<List<String>> artifacts;
    private Provider<List<String>> locations;

    public void setTarget(RemoteTarget target) {
        targetName = target.getName();
        artifacts = getProject().provider(() -> ((PolymorphicDomainObjectContainerInternal<?>) target.getArtifacts())
                .getCreateableTypes().stream().map(Class::getSimpleName).toList());
        locations = getProject().provider(() -> ((PolymorphicDomainObjectContainerInternal<?>) target.getLocations())
                .getCreateableTypes().stream().map(Class::getSimpleName).toList());
    }

    @TaskAction
    public void execute() {

        getLogger().lifecycle("Type classes for {}", targetName);

        getLogger().lifecycle("Artifact Type Classes (getArtifactTypeClass):");

        artifacts.get().forEach(name -> getLogger().lifecycle("\t{}", name));

        getLogger().lifecycle("");
        getLogger().lifecycle("Location Type Classes (getLocationTypeClass):");

        locations.get().forEach(name -> getLogger().lifecycle("\t{}", name));

    }
}
