package org.wpilib.deployutils.deploy.target.discovery;

import java.util.function.Consumer;

import javax.inject.Inject;

import org.gradle.api.DefaultTask;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Internal;
import org.gradle.api.tasks.TaskAction;
import org.gradle.workers.WorkerExecutor;
import org.wpilib.deployutils.deploy.StorageService;
import org.wpilib.deployutils.deploy.context.DeployContext;
import org.wpilib.deployutils.deploy.target.RemoteTarget;
import org.wpilib.deployutils.log.ETLogger;
import org.wpilib.deployutils.log.ETLoggerFactory;

public abstract class TargetDiscoveryTask extends DefaultTask implements Consumer<DeployContext> {

    @Internal
    public abstract Property<StorageService> getStorageService();

    @Inject
    public abstract WorkerExecutor getWorkerExecutor();

    private RemoteTarget target;

    public void setTarget(RemoteTarget target) {
        this.target = target;
    }

    @Internal
    public RemoteTarget getTarget() {
        return target;
    }

    @Internal
    public boolean isAvailable() {
        return getStorageService().get().getContext(target.getDiscoveryPath()) != null;
    }

    @Internal
    public DeployContext getActiveContext() {
        return target.getActiveContext();
    }

    @Override
    public void accept(DeployContext ctx) {
        getStorageService().get().setContext(target.getDiscoveryPath(), ctx);
    }

    @TaskAction
    public void discoverTarget() {
        StorageService storageService = getStorageService().get();
        ETLogger log = ETLoggerFactory.INSTANCE.create("TargetDiscoveryTask[" + target.getName() + "]");

        log.log("Discovering Target " + target.getName());
        int hashcode = storageService.submitDiscoveryStorage(target, this);

        // We use the Worker API since it allows for multiple of this task to run at the
        // same time. Inside the worker we split off into a threadpool so we can introduce
        // our own timeout logic.
        log.debug("Submitting worker ${hashcode}...");
        getWorkerExecutor().noIsolation().submit(TargetDiscoveryWorker.class, config -> {
            config.getStorageService().set(getStorageService());
            config.getIndex().set(hashcode);
        });
        log.debug("Submitted!");
    }
}
