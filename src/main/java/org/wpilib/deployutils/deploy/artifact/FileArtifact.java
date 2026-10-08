package org.wpilib.deployutils.deploy.artifact;

import java.io.File;
import java.util.Map;

import javax.inject.Inject;

import org.gradle.api.provider.Property;
import org.wpilib.deployutils.PathUtils;
import org.wpilib.deployutils.deploy.cache.CacheMethod;
import org.wpilib.deployutils.deploy.context.DeployContext;
import org.wpilib.deployutils.deploy.target.RemoteTarget;
import org.wpilib.deployutils.log.ETLogger;

public class FileArtifact extends AbstractArtifact implements CacheableArtifact {

    private final Property<CacheMethod> cacheMethod;

    @Inject
    public FileArtifact(String name, RemoteTarget target) {
        super(name, target);

        file = target.getProject().getObjects().property(File.class);
        filename = target.getProject().getObjects().property(String.class);
        cacheMethod = target.getProject().getObjects().property(CacheMethod.class);
    }

    private final Property<File> file;

    public Property<File> getFile() {
        return file;
    }

    private final Property<String> filename;

    public Property<String> getFilename() {
        return filename;
    }

    @Override
    public Property<CacheMethod> getCacheMethod() {
        return cacheMethod;
    }

    /**
     * Gets the local file to deploy, resolving it if it is normally set lazily.
     *
     * @return The file, or null if none is set.
     */
    protected File resolveFile() {
        return file.getOrNull();
    }

    @Override
    public PlannedFiles getPlannedFiles() {
        File f = resolveFile();
        if (f == null) {
            return PlannedFiles.EMPTY;
        }
        String remotePath = PathUtils.combine(getRemoteDirectory(), filename.getOrElse(f.getName()));
        return PlannedFiles.of(Map.of(remotePath, f));
    }

    @Override
    public void deploy(DeployContext context) {
        if (file.isPresent()) {
            File f = file.get();
            context.put(f, filename.getOrElse(f.getName()), cacheMethod.getOrElse(null));
        } else {
            ETLogger logger = context.getLogger();
            if (logger != null) {
                logger.log("No file provided for " + toString());
            }
        }
    }
}
