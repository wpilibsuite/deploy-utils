package org.wpilib.deployutils.deploy.artifact;

import java.util.List;
import java.util.function.Predicate;

import org.gradle.api.Action;
import org.gradle.api.Named;
import org.gradle.api.plugins.ExtensionAware;
import org.gradle.api.plugins.ExtensionContainer;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.TaskProvider;
import org.wpilib.deployutils.deploy.context.DeployContext;
import org.wpilib.deployutils.deploy.target.RemoteTarget;

public interface Artifact extends Named {
    TaskProvider<ArtifactDeployTask> getDeployTask();

    TaskProvider<ArtifactDeployTask> getStandaloneDeployTask();

    void allowStandaloneDeploy();

    RemoteTarget getTarget();

    void dependsOn(Object... paths);

    void dependsOnForDeployTask(Object... paths);

    void dependsOnForStandaloneDeployTask(Object... paths);

    List<Action<Artifact>> getPreWorkerThread();

    Property<String> getDirectory();

    List<Action<DeployContext>> getPredeploy();

    List<Action<DeployContext>> getPostdeploy();

    void setOnlyIf(Predicate<DeployContext> action);

    boolean isEnabled(DeployContext context);

    boolean isDisabled();
    void setDisabled();

    void deploy(DeployContext context);

    /**
     * Gets the files this artifact will copy to the target, keyed by absolute remote path.
     *
     * This may be called before this artifact's {@link #getPreWorkerThread()} actions have run,
     * so implementations must compute lazily-resolved files themselves and must not modify
     * artifact state. Callers are responsible for checking {@link #isEnabled(DeployContext)}.
     *
     * Every artifact type registered on targets by default implements this, except those that
     * do not copy files or whose output cannot be predicted (such as commands), which return
     * {@link PlannedFiles#EMPTY}. Types that are not registered by default, such as
     * NativeLibraryArtifact and BinaryLibraryArtifact, also return {@link PlannedFiles#EMPTY}.
     *
     * @return The planned files.
     */
    default PlannedFiles getPlannedFiles() {
        return PlannedFiles.EMPTY;
    }

    public default ExtensionContainer getExtensionContainer() {
        if (this instanceof ExtensionAware) {
            return ((ExtensionAware)this).getExtensions();
        }
        return null;
    }
}
