package org.wpilib.deployutils.deploy.artifact;

import java.io.File;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Describes the files an artifact will write to the remote target, without deploying anything.
 *
 * Paths are absolute remote paths, resolved the same way the artifact's deploy context resolves them.
 */
public final class PlannedFiles {
    public static final PlannedFiles EMPTY = new PlannedFiles(Map.of(), Set.of());

    private final Map<String, File> files;
    private final Set<String> cleanedDirectories;

    /**
     * @param files Remote path to the local file that will be copied there.
     * @param cleanedDirectories Remote directories whose existing regular files (recursively)
     *     are all deleted or overwritten by the deploy, e.g. by deleteOldFiles.
     */
    public PlannedFiles(Map<String, File> files, Set<String> cleanedDirectories) {
        this.files = Collections.unmodifiableMap(new LinkedHashMap<>(files));
        this.cleanedDirectories = Collections.unmodifiableSet(new HashSet<>(cleanedDirectories));
    }

    public static PlannedFiles of(Map<String, File> files) {
        return new PlannedFiles(files, Set.of());
    }

    public Map<String, File> getFiles() {
        return files;
    }

    public Set<String> getCleanedDirectories() {
        return cleanedDirectories;
    }

    public PlannedFiles plus(PlannedFiles other) {
        Map<String, File> mergedFiles = new LinkedHashMap<>(files);
        mergedFiles.putAll(other.files);
        Set<String> mergedDirs = new HashSet<>(cleanedDirectories);
        mergedDirs.addAll(other.cleanedDirectories);
        return new PlannedFiles(mergedFiles, mergedDirs);
    }

    @Override
    public String toString() {
        return "PlannedFiles[files=" + files + ", cleanedDirectories=" + cleanedDirectories + "]";
    }
}
