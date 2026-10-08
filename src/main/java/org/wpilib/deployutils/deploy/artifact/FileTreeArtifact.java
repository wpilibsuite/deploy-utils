package org.wpilib.deployutils.deploy.artifact;

import java.io.File;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import javax.inject.Inject;

import org.gradle.api.file.FileTree;
import org.gradle.api.provider.Property;
import org.wpilib.deployutils.PathUtils;
import org.wpilib.deployutils.deploy.cache.CacheMethod;
import org.wpilib.deployutils.deploy.context.DeployContext;
import org.wpilib.deployutils.deploy.target.RemoteTarget;
import org.wpilib.deployutils.log.ETLogger;

public class FileTreeArtifact extends AbstractArtifact implements CacheableArtifact {

    private final Property<CacheMethod> cacheMethod;

    @Inject
    public FileTreeArtifact(String name, RemoteTarget target) {
        super(name, target);
        files = target.getProject().getObjects().property(FileTree.class);
        cacheMethod = target.getProject().getObjects().property(CacheMethod.class);
        deleteOldFiles = target.getProject().getObjects().property(Boolean.class);
    }

    private final Property<FileTree> files;

    public Property<FileTree> getFiles() {
        return files;
    }

    private final Property<Boolean> deleteOldFiles;

    public Property<Boolean> getDeleteOldFiles() {
        return deleteOldFiles;
    }

    @Override
    public Property<CacheMethod> getCacheMethod() {
        return cacheMethod;
    }

    /**
     * Gets the file tree to deploy, resolving it if it is normally set lazily.
     *
     * @return The file tree, or null if none is set.
     */
    protected FileTree resolveFileTree() {
        return files.getOrNull();
    }

    // Collects regular files keyed by path relative to the tree root, and directories into mkdirs
    private static void visitTree(FileTree tree, Map<String, File> f, Set<String> mkdirs) {
        // TODO: we can probably use filevisit in dep root finding.
        tree.visit(details -> {
            if (details.isDirectory()) {
                mkdirs.add(details.getPath());
            } else {
                f.put(details.getPath(), details.getFile());
            }
        });
    }

    @Override
    public PlannedFiles getPlannedFiles() {
        FileTree tree = resolveFileTree();
        if (tree == null) {
            return PlannedFiles.EMPTY;
        }
        Map<String, File> f = new HashMap<>();
        visitTree(tree, f, new HashSet<>());

        String remoteDir = getRemoteDirectory();
        Map<String, File> planned = new LinkedHashMap<>();
        for (Map.Entry<String, File> entry : f.entrySet()) {
            planned.put(PathUtils.combine(remoteDir, entry.getKey()), entry.getValue());
        }
        // deleteOldFiles removes every existing file under the directory that is not redeployed
        Set<String> cleaned = deleteOldFiles.getOrElse(false) ? Set.of(remoteDir) : Set.of();
        return new PlannedFiles(planned, cleaned);
    }

    @Override
    public void deploy(DeployContext context) {
        if (files.isPresent()) {
            Map<String, File> f = new HashMap<>();
            Set<String> mkdirs = new HashSet<>();
            visitTree(files.get(), f, mkdirs);

            context.execute("mkdir -p " + String.join(" ", mkdirs));

            if (deleteOldFiles.getOrElse(false)) {
                ETLogger logger = context.getLogger();
                if (logger != null) {
                    logger.silent(true);
                }

                String existingFilesString = context.execute("find . -type f -print0").getResult();

                Stream<String> toRemoveFiles = Arrays.stream(existingFilesString.split("\0"))
                    .filter(x -> x.startsWith("./"))
                    .map(x -> x.substring(2))
                    .filter(x -> !f.containsKey(x));

                if (logger != null) {
                    logger.silent(false);
                }

                context.delete(toRemoveFiles);
            }

            context.put(f, cacheMethod.getOrElse(null));
        } else {
            ETLogger logger = context.getLogger();
            if (logger != null) {
                logger.log("No file tree provided for " + toString());
            }
        }
    }
}
