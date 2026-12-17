// Copyright (c) 2026 Glavo
// SPDX-License-Identifier: MPL-2.0

package org.glavo.ruyi.imager.gradle;

import org.gradle.api.DefaultTask;
import org.gradle.api.GradleException;
import org.gradle.api.file.ArchiveOperations;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.file.FileTree;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.ListProperty;
import org.gradle.api.provider.MapProperty;
import org.gradle.api.tasks.CacheableTask;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.InputFile;
import org.gradle.api.tasks.OutputDirectory;
import org.gradle.api.tasks.PathSensitive;
import org.gradle.api.tasks.PathSensitivity;
import org.gradle.api.tasks.TaskAction;
import org.jetbrains.annotations.NotNullByDefault;
import org.jetbrains.annotations.Nullable;

import javax.inject.Inject;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/// Extracts selected ZIP or TAR.GZ entries into a generated output directory.
@CacheableTask
@NotNullByDefault
public abstract class ExtractArchiveEntries extends DefaultTask {
    /// Creates an extraction task with no executable outputs by default.
    public ExtractArchiveEntries() {
        getExecutableFileNames().convention(List.of());
    }

    /// Provides Gradle's archive readers.
    @Inject
    protected abstract ArchiveOperations getArchives();

    /// The file name determines the archive format.
    @InputFile
    @PathSensitive(PathSensitivity.NAME_ONLY)
    public abstract RegularFileProperty getArchiveFile();

    /// Returns the selected archive entries mapped to output file names.
    ///
    /// @return archive entry to output file name mapping.
    @Input
    public abstract MapProperty<String, String> getEntries();

    /// Returns output file names that should be marked executable.
    ///
    /// @return executable output file names.
    @Input
    public abstract ListProperty<String> getExecutableFileNames();

    /// Returns the generated output directory.
    ///
    /// @return output directory.
    @OutputDirectory
    public abstract DirectoryProperty getOutputDirectory();

    /// Extracts the configured entries.
    ///
    /// @throws IOException if the archive cannot be read or an output file cannot be written.
    @TaskAction
    public void run() throws IOException {
        File archiveFile = getArchiveFile().get().getAsFile();
        Path outputDirectory = getOutputDirectory().get().getAsFile().toPath();
        Map<String, String> entries = getEntries().get();
        validateEntries(entries);

        GeneratedDirectories.recreateDirectory(outputDirectory);

        FileTree archive = archiveFile.getName().endsWith(".tar.gz")
                ? getArchives().tarTree(archiveFile)
                : getArchives().zipTree(archiveFile);
        Set<String> missingEntries = new HashSet<>(entries.keySet());
        archive.visit(entry -> {
            @Nullable String outputFileName = entries.get(entry.getPath());
            if (outputFileName != null && !entry.isDirectory()) {
                if (!missingEntries.remove(entry.getPath())) {
                    throw new GradleException("Duplicate archive entry: " + entry.getPath());
                }
                entry.copyTo(outputDirectory.resolve(outputFileName).toFile());
            }
        });

        if (!missingEntries.isEmpty()) {
            throw new GradleException("Missing entries in " + archiveFile.getName() + ": " + missingEntries);
        }

        for (String fileName : getExecutableFileNames().get()) {
            outputDirectory.resolve(fileName).toFile().setExecutable(true, false);
        }
    }

    /// Validates configured archive and output paths.
    ///
    /// @param entries archive entry to output file name mapping.
    private static void validateEntries(Map<String, String> entries) {
        if (entries.isEmpty()) {
            throw new IllegalArgumentException("At least one archive entry must be configured");
        }

        for (Map.Entry<String, String> entry : entries.entrySet()) {
            validateArchiveEntryName(entry.getKey());
            validateOutputFileName(entry.getValue());
        }
    }

    /// Validates an archive entry name.
    ///
    /// @param name archive entry name.
    private static void validateArchiveEntryName(String name) {
        if (name.isBlank() || name.startsWith("/") || name.startsWith("\\") || name.contains("..")) {
            throw new IllegalArgumentException("Invalid archive entry name: " + name);
        }
    }

    /// Validates an output file name.
    ///
    /// @param name output file name.
    private static void validateOutputFileName(String name) {
        if (name.isBlank() || name.contains("/") || name.contains("\\") || name.contains("..")) {
            throw new IllegalArgumentException("Invalid output file name: " + name);
        }
    }
}
