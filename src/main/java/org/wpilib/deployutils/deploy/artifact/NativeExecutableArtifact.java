package org.wpilib.deployutils.deploy.artifact;

import java.io.File;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import javax.inject.Inject;

import org.gradle.api.provider.Property;
import org.gradle.api.provider.Provider;
import org.gradle.api.tasks.util.PatternFilterable;
import org.gradle.api.tasks.util.PatternSet;
import org.gradle.nativeplatform.NativeExecutableBinarySpec;
import org.gradle.nativeplatform.tasks.InstallExecutable;
import org.wpilib.deployutils.PathUtils;
import org.wpilib.deployutils.deploy.cache.CacheMethod;
import org.wpilib.deployutils.deploy.context.DeployContext;
import org.wpilib.deployutils.deploy.target.RemoteTarget;

public class NativeExecutableArtifact extends AbstractArtifact implements CacheableArtifact {

    private final Property<CacheMethod> cacheMethod;

    @Inject
    public NativeExecutableArtifact(String name, RemoteTarget target) {
        super(name, target);
        libraryDirectory = target.getProject().getObjects().property(String.class);
        filename = target.getProject().getObjects().property(String.class);
        binarySpec = target.getProject().getObjects().property(NativeExecutableBinarySpec.class);
        cacheMethod = target.getProject().getObjects().property(CacheMethod.class);

        installTaskProvider = target.getProject().getProviders().provider(() -> {
            return (InstallExecutable)binarySpec.get().getTasks().getInstall();
        });

        dependsOn(installTaskProvider);
    }

    @Override
    public Property<CacheMethod> getCacheMethod() {
        return cacheMethod;
    }

    private boolean deployLibraries = true;
    private final Property<String> libraryDirectory;

    private final Property<String> filename;

    public Property<String> getFilename() {
        return filename;
    }

    private Property<NativeExecutableBinarySpec> binarySpec;

    public Property<NativeExecutableBinarySpec> getBinary() {
        return binarySpec;
    }

    public boolean isDeployLibraries() {
        return deployLibraries;
    }

    public void setDeployLibraries(boolean deployLibraries) {
        this.deployLibraries = deployLibraries;
    }

    public Property<String> getLibraryDirectory() {
        return libraryDirectory;
    }

    private final PatternFilterable libraryFilter = new PatternSet();

    public PatternFilterable getLibraryFilter() {
        return libraryFilter;
    }

    private final Provider<InstallExecutable> installTaskProvider;

    public Provider<InstallExecutable> getInstallTaskProvider() {
        return installTaskProvider;
    }

    protected File getDeployedFile() {
        InstallExecutable install = (InstallExecutable)binarySpec.get().getTasks().getInstall();
        return install.getExecutableFile().get().getAsFile();
    }

    private Set<File> getLibraryFiles() {
        InstallExecutable install = (InstallExecutable)binarySpec.get().getTasks().getInstall();
        return install.getLibs().getAsFileTree().matching(libraryFilter).getFiles();
    }

    @Override
    public PlannedFiles getPlannedFiles() {
        if (!binarySpec.isPresent()) {
            return PlannedFiles.EMPTY;
        }
        String remoteDir = getRemoteDirectory();
        Map<String, File> planned = new LinkedHashMap<>();

        File exeFile = getDeployedFile();
        planned.put(PathUtils.combine(remoteDir, getFilename().getOrElse(exeFile.getName())), exeFile);

        if (deployLibraries) {
            String libDir = remoteDir;
            if (libraryDirectory.isPresent()) {
                libDir = PathUtils.combine(remoteDir, libraryDirectory.get());
            }
            // DeployContext.put(Set) keys each library by its name
            for (File lib : getLibraryFiles()) {
                planned.put(PathUtils.combine(libDir, lib.getName()), lib);
            }
        }
        return PlannedFiles.of(planned);
    }

    @Override
    public void deploy(DeployContext context) {
        CacheMethod cm = cacheMethod.getOrElse(null);

        File exeFile = getDeployedFile();
        context.put(exeFile, getFilename().getOrElse(exeFile.getName()), cm);

        if (deployLibraries) {
            DeployContext libCtx = context;
            if (libraryDirectory.isPresent()) {
                libCtx = context.subContext(libraryDirectory.get());
            }
            libCtx.put(getLibraryFiles(), cm);
        }
    }
}
