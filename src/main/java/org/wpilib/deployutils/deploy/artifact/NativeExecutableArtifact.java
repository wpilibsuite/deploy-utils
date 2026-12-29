package org.wpilib.deployutils.deploy.artifact;

import java.io.File;

import javax.inject.Inject;

import org.gradle.api.file.FileTree;
import org.gradle.api.provider.Property;
import org.gradle.api.provider.Provider;
import org.gradle.api.tasks.util.PatternFilterable;
import org.gradle.api.tasks.util.PatternSet;
import org.gradle.nativeplatform.NativeExecutableBinarySpec;
import org.gradle.nativeplatform.tasks.InstallExecutable;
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

        executable = target.getProject().provider(() -> installTaskProvider.get().getExecutableFile().get().getAsFile());
        libraries = target.getProject().provider(() -> installTaskProvider.get().getLibs().getAsFileTree().matching(libraryFilter));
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

    private final transient Property<NativeExecutableBinarySpec> binarySpec;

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

    private final transient Provider<InstallExecutable> installTaskProvider;
    private final Provider<File> executable;
    private final Provider<FileTree> libraries;

    public Provider<InstallExecutable> getInstallTaskProvider() {
        return installTaskProvider;
    }

    protected File getDeployedFile() {
        return executable.get();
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
            var libFiles = libraries.get().getFiles();
            libCtx.put(libFiles, cm);
        }
    }
}
