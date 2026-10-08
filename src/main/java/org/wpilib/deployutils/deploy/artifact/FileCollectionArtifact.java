package org.wpilib.deployutils.deploy.artifact;

import java.io.File;
import java.util.LinkedHashMap;
import java.util.Map;

import org.gradle.api.file.FileCollection;
import org.gradle.api.provider.Property;
import org.wpilib.deployutils.PathUtils;
import org.wpilib.deployutils.deploy.cache.CacheMethod;
import org.wpilib.deployutils.deploy.context.DeployContext;
import org.wpilib.deployutils.deploy.target.RemoteTarget;
import org.wpilib.deployutils.log.ETLogger;

import javax.inject.Inject;

public class FileCollectionArtifact extends AbstractArtifact implements CacheableArtifact {

    private final Property<CacheMethod> cacheMethod;

    @Inject
    public FileCollectionArtifact(String name, RemoteTarget target) {
        super(name, target);
        files = target.getProject().getObjects().property(FileCollection.class);
        cacheMethod = target.getProject().getObjects().property(CacheMethod.class);
    }

    private final Property<FileCollection> files;

    public Property<FileCollection> getFiles() {
        return files;
    }

    @Override
    public Property<CacheMethod> getCacheMethod() {
        return cacheMethod;
    }

    /**
     * Gets the files to deploy, resolving them if they are normally set lazily.
     *
     * @return The files, or null if none are set.
     */
    protected FileCollection resolveFiles() {
        return files.getOrNull();
    }

    @Override
    public PlannedFiles getPlannedFiles() {
        FileCollection resolved = resolveFiles();
        if (resolved == null) {
            return PlannedFiles.EMPTY;
        }
        // DeployContext.put(Set) keys each file by its name in the working directory
        String remoteDir = getRemoteDirectory();
        Map<String, File> planned = new LinkedHashMap<>();
        for (File f : resolved.getFiles()) {
            planned.put(PathUtils.combine(remoteDir, f.getName()), f);
        }
        return PlannedFiles.of(planned);
    }

    @Override
    public void deploy(DeployContext context) {
        if (files.isPresent())
            context.put(files.get().getFiles(), cacheMethod.getOrElse(null));
        else {
            ETLogger logger = context.getLogger();
            if (logger != null) {
                logger.log("No file(s) provided for " + toString());
            }
        }
    }
}
