package org.wpilib.deployutils.deploy;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

import javax.inject.Inject;

import org.apache.sshd.client.SshClient;
import org.gradle.api.services.BuildService;
import org.gradle.api.services.BuildServiceParameters;
import org.wpilib.deployutils.deploy.artifact.Artifact;
import org.wpilib.deployutils.deploy.context.DeployContext;
import org.wpilib.deployutils.deploy.sessions.SessionController;
import org.wpilib.deployutils.deploy.target.RemoteTarget;

public abstract class StorageService implements BuildService<BuildServiceParameters.None>, AutoCloseable {

    public static class DeployStorage {
        public final DeployContext context;
        public final Artifact artifact;
        public DeployStorage(DeployContext context, Artifact artifact) {
            this.context = context;
            this.artifact = artifact;
        }
    }

    public static class DiscoveryStorage {
        public final RemoteTarget target;
        public DiscoveryStorage(RemoteTarget target, Consumer<DeployContext> contextSet) {
            this.target = target;
            this.contextSet = contextSet;
        }
        public final Consumer<DeployContext> contextSet;
    }

    // Task instances are isolated on a configuration cache hit. Only the service
    // owns the live contexts, keyed by the discovery task path for this build.
    private final ConcurrentMap<String, DeployContext> contexts = new ConcurrentHashMap<>();

    public void setContext(String path, DeployContext context) {
        if (context == null) {
            contexts.remove(path);
        } else {
            contexts.put(path, context);
        }
    }

    public DeployContext getContext(String path) {
        return contexts.get(path);
    }

    private final AtomicInteger hashIndex;
    private final ConcurrentMap<Integer, DeployStorage> deployerStorage;
    private final ConcurrentMap<Integer, DiscoveryStorage> discoveryStorage;
    private final List<SessionController> sessions;
    private final SshClient client;

    @Inject
    public StorageService() {
        hashIndex = new AtomicInteger(0);
        deployerStorage = new ConcurrentHashMap<>();
        discoveryStorage = new ConcurrentHashMap<>();
        sessions = Collections.synchronizedList(new ArrayList<>());
        client = SshClient.setUpDefaultClient();
        client.start();
    }

    public SshClient getSshClient() {
        return client;
    }

    public int submitDeployStorage(DeployContext context, Artifact artifact) {
        DeployStorage ds = new DeployStorage(context, artifact);
        int idx = hashIndex.getAndIncrement();
        deployerStorage.put(idx, ds);
        return idx;
    }

    public DeployStorage getDeployStorage(int idx) {
        return deployerStorage.get(idx);
    }

    public int submitDiscoveryStorage(RemoteTarget target, Consumer<DeployContext> cb) {
        DiscoveryStorage stg = new DiscoveryStorage(target, cb);
        int idx = hashIndex.getAndIncrement();
        discoveryStorage.put(idx, stg);
        return idx;
    }

    public DiscoveryStorage getDiscoveryStorage(int idx) {
        return discoveryStorage.get(idx);
    }

    public void addSessionForCleanup(SessionController session) {
        sessions.add(session);
    }

    @Override
    public void close() {
        contexts.clear();
        deployerStorage.clear();
        discoveryStorage.clear();
        for (SessionController sessionController : sessions) {
            try {
                sessionController.close();
            } catch (Exception e) {
            }
        }
        sessions.clear();
        try {
            client.close();
        } catch (IOException e) {
        }
    }
}
