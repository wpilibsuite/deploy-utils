package org.wpilib.deployutils.deploy.target;

import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

import javax.inject.Inject;

import org.gradle.api.ExtensiblePolymorphicDomainObjectContainer;
import org.gradle.api.GradleException;
import org.gradle.api.Named;
import org.gradle.api.Project;
import org.gradle.api.Task;
import org.gradle.api.internal.PolymorphicDomainObjectContainerInternal;
import org.gradle.api.logging.Logger;
import org.gradle.api.logging.Logging;
import org.gradle.api.provider.Property;
import org.gradle.api.provider.Provider;
import org.gradle.api.tasks.TaskProvider;
import org.wpilib.deployutils.DeployUtils;
import org.wpilib.deployutils.deploy.DeployExtension;
import org.wpilib.deployutils.deploy.StorageService;
import org.wpilib.deployutils.deploy.artifact.Artifact;
import org.wpilib.deployutils.deploy.context.DeployContext;
import org.wpilib.deployutils.deploy.target.discovery.TargetDiscoveryTask;
import org.wpilib.deployutils.deploy.target.location.DeployLocation;

public class RemoteTarget implements Named {
    private final Logger log;
    private final String name;
    // The Gradle model is used only for configuration. Workers receive the
    // configured locations and resolve the live session through StorageService.
    private final transient Project project;
    private final String discoveryPath;
    private final Provider<List<DeployLocation>> deploymentLocations;
    private final transient TaskProvider<ListTypeClassesTask> listTypeClassesTask;

    private final transient TaskProvider<Task> deployTask;
    private final transient TaskProvider<Task> standaloneDeployTask;
    private final transient TaskProvider<TargetDiscoveryTask> targetDiscoveryTask;
    private final Property<String> targetPlatform;
    private final transient ExtensiblePolymorphicDomainObjectContainer<Artifact> artifacts;
    private final transient ExtensiblePolymorphicDomainObjectContainer<DeployLocation> locations;
    private final Provider<StorageService> storageServiceProvider;

    public Provider<StorageService> getStorageServiceProvider() {
        return storageServiceProvider;
    }

    public ExtensiblePolymorphicDomainObjectContainer<DeployLocation> getLocations() {
        return locations;
    }

    public ExtensiblePolymorphicDomainObjectContainer<Artifact> getArtifacts() {
        return artifacts;
    }

    public Class<? extends Artifact> getArtifactTypeClass(String name) {
        @SuppressWarnings("unchecked")
        PolymorphicDomainObjectContainerInternal<Artifact> internalArtifacts =
            (PolymorphicDomainObjectContainerInternal<Artifact>) artifacts;
        Set<? extends java.lang.Class<? extends Artifact>> artifactTypeSet = internalArtifacts.getCreateableTypes();
        for (Class<? extends Artifact> artifactType : artifactTypeSet) {
            if (artifactType.getSimpleName().equals(name)) {
                return artifactType;
            }
        }
        return null;
    }

    public Class<? extends DeployLocation> getLocationTypeClass(String name) {
        @SuppressWarnings("unchecked")
        PolymorphicDomainObjectContainerInternal<DeployLocation> internalLocations =
            (PolymorphicDomainObjectContainerInternal<DeployLocation>) locations;
        Set<? extends java.lang.Class<? extends DeployLocation>> locationTypeSet = internalLocations.getCreateableTypes();
        for (Class<? extends DeployLocation> locationType : locationTypeSet) {
            if (locationType.getSimpleName().equals(name)) {
                return locationType;
            }
        }
        return null;
    }

    @Inject
    public RemoteTarget(String name, Project project, DeployExtension de) {
        this.name = name;
        this.project = project;
        this.storageServiceProvider = de.getStorageServiceProvider();
        targetPlatform = project.getObjects().property(String.class);
        artifacts = project.getObjects().polymorphicDomainObjectContainer(Artifact.class);
        this.dry = DeployUtils.isDryRun(project);
        locations = project.getObjects().polymorphicDomainObjectContainer(DeployLocation.class);
        deploymentLocations = project.provider(() -> List.copyOf(locations));
        discoveryPath = project.absoluteProjectPath("discover" + name);
        log = Logging.getLogger(toString());
        deployTask = project.getTasks().register("deploy" + name, task -> {
            task.setGroup("DeployUtils");
            task.setDescription("Deploy task for " + name);
        });
        standaloneDeployTask = project.getTasks().register("deployStandalone" + name, task -> {
            task.setGroup("DeployUtils");
            task.setDescription("Standalone deploy task for " + name);
        });
        targetDiscoveryTask = project.getTasks().register("discover" + name, TargetDiscoveryTask.class, task -> {
            task.setGroup("DeployUtils");
            task.setDescription("Determine the address(es) of target " + name);
            task.setTarget(this);
            task.getStorageService().set(de.getStorageServiceProvider());
            task.usesService(de.getStorageServiceProvider());
        });
        listTypeClassesTask = project.getTasks().register("listTypeClasses" + name, ListTypeClassesTask.class, task -> {
            task.setGroup("DeployUtils");
            task.setDescription("Lists all type classes for a target");
            task.setTarget(this);
        });
        de.getListTypeClassesTask().configure(x -> x.dependsOn(listTypeClassesTask));
    }

    public List<DeployLocation> getDeploymentLocations() {
        return deploymentLocations.get();
    }

    public String getDiscoveryPath() {
        return discoveryPath;
    }

    public DeployContext getActiveContext() {
        DeployContext context = storageServiceProvider.get().getContext(discoveryPath);
        if (context == null) {
            throw new GradleException("Target " + name + " is not available");
        }
        return context;
    }

    public TaskProvider<ListTypeClassesTask> getListTypeClassesTask() {
        return listTypeClassesTask;
    }

    public Property<String> getTargetPlatform() {
        return targetPlatform;
    }

    public TaskProvider<Task> getDeployTask() {
        return deployTask;
    }

    public TaskProvider<Task> getStandaloneDeployTask() {
        return standaloneDeployTask;
    }

    public TaskProvider<TargetDiscoveryTask> getTargetDiscoveryTask() {
        return targetDiscoveryTask;
    }

    private String directory = null;

    public String getDirectory() {
        return directory;
    }

    public void setDirectory(String directory) {
        this.directory = directory;
    }

    private int timeout = 3;

    public int getTimeout() {
        return timeout;
    }

    public void setTimeout(int timeout) {
        this.timeout = timeout;
    }

    private boolean failOnMissing = true;

    public boolean isFailOnMissing() {
        return failOnMissing;
    }

    public void setFailOnMissing(boolean failOnMissing) {
        this.failOnMissing = failOnMissing;
    }

    private int maxChannels = 1;

    public int getMaxChannels() {
        return maxChannels;
    }

    public void setMaxChannels(int maxChannels) {
        this.maxChannels = maxChannels;
    }

    private boolean dry = false;

    public boolean isDry() {
        return dry;
    }

    public void setDry(boolean dry) {
        this.dry = dry;
    }

    private Predicate<DeployContext> onlyIf = null;;

    public Predicate<DeployContext> getOnlyIf() {
        return onlyIf;
    }

    public void setOnlyIf(Predicate<DeployContext> onlyIf) {
        this.onlyIf = onlyIf;
    }

    @Override
    public String getName() {
        return name;
    }

    public Project getProject() {
        return project;
    }

    @Override
    public String toString() {
        return "RemoteTarget[" + name + "]";
    }

    public boolean verify(DeployContext ctx) {
        if (onlyIf == null) {
            return true;
        }

        log.debug("OnlyIf...");
        boolean toConnect = onlyIf.test(ctx);
        if (!toConnect) {
            log.debug("OnlyIf check failed! Not connecting...");
            return false;
        }
        return true;
    }

}
