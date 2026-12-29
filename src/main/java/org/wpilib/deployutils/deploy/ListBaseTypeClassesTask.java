package org.wpilib.deployutils.deploy;

import java.util.List;

import org.gradle.api.DefaultTask;
import org.gradle.api.internal.PolymorphicDomainObjectContainerInternal;
import org.gradle.api.provider.Provider;
import org.gradle.api.tasks.TaskAction;
import org.gradle.api.tasks.UntrackedTask;

@UntrackedTask(because = "Helper task")
public class ListBaseTypeClassesTask extends DefaultTask {
    private Provider<List<String>> targets;
    private Provider<List<String>> cache;

    public void setExtension(DeployExtension extension) {
        targets = getProject().provider(() -> ((PolymorphicDomainObjectContainerInternal<?>) extension.getTargets())
                .getCreateableTypes().stream().map(Class::getSimpleName).toList());
        cache = getProject().provider(() -> ((PolymorphicDomainObjectContainerInternal<?>) extension.getCache())
                .getCreateableTypes().stream().map(Class::getSimpleName).toList());
    }

    @TaskAction
    public void execute() {

        getLogger().lifecycle("Type classes for targets and cache methods");

        getLogger().lifecycle("Target Type Classes (getTargetTypeClass):");

        targets.get().forEach(name -> getLogger().lifecycle("\t{}", name));

        getLogger().lifecycle("");
        getLogger().lifecycle("Cache Method Type Classes (getCacheTypeClass):");

        cache.get().forEach(name -> getLogger().lifecycle("\t{}", name));

    }
}
