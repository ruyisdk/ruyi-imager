// Copyright (c) 2026 Glavo
// SPDX-License-Identifier: MPL-2.0

package org.glavo.ruyi.imager.core.fastboot;

import org.jetbrains.annotations.NotNullByDefault;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/// Tests for bundled fastboot executable resolution.
@NotNullByDefault
public final class FastbootExecutableLocatorTest {
    /// Verifies supported platform mappings.
    @Test
    public void mapsSupportedPlatforms() {
        assertPlatform("windows-x86_64", "fastboot.exe", "Windows 11", "amd64");
        assertPlatform("macos-x86_64", "fastboot", "Mac OS X", "x86_64");
        assertPlatform("macos-x86_64", "fastboot", "Darwin", "x86-64");
        assertPlatform("macos-aarch64", "fastboot", "Mac OS X", "aarch64");
        assertPlatform("macos-aarch64", "fastboot", "Darwin", "arm64");
        assertPlatform("linux-x86_64", "fastboot", "Linux", "x64");
    }

    /// Verifies unsupported architectures do not map to bundled binaries.
    @Test
    public void ignoresUnsupportedArchitectures() {
        assertNull(FastbootExecutableLocator.platform("Linux", "armv7l"));
        assertNull(FastbootExecutableLocator.platform("Windows 11", "arm64"));
    }

    /// Linux uses its own bundled binary when present, otherwise the system fastboot.
    @ParameterizedTest
    @CsvSource({"amd64,linux-x86_64", "aarch64,linux-aarch64", "arm64,linux-aarch64",
            "riscv64,linux-riscv64", "riscv64gc,linux-riscv64", "risc-v64,linux-riscv64"})
    public void resolvesLinuxFastboot(String arch, String platform, @TempDir Path temporaryDirectory) throws Exception {
        assertEquals("fastboot", FastbootExecutableLocator.resolve(temporaryDirectory, "Linux", arch));
        Path executable = temporaryDirectory
                .resolve("tools")
                .resolve("fastboot")
                .resolve(platform)
                .resolve("fastboot");
        Files.createDirectories(executable.getParent());
        Files.writeString(executable, "fastboot");

        assertEquals(executable.toString(), FastbootExecutableLocator.resolve(temporaryDirectory, "Linux", arch));
    }

    /// Verifies macOS ARM64 resolves the packaged universal Darwin executable.
    ///
    /// @param temporaryDirectory temporary test directory.
    /// @throws Exception when fixture files cannot be written.
    @Test
    public void findsBundledExecutableForMacOSArm64(@TempDir Path temporaryDirectory) throws Exception {
        Path executable = temporaryDirectory
                .resolve("tools")
                .resolve("fastboot")
                .resolve("macos-aarch64")
                .resolve("fastboot");
        Files.createDirectories(executable.getParent());
        Files.writeString(executable, "fastboot");

        assertEquals(
                executable,
                FastbootExecutableLocator.bundledExecutable(temporaryDirectory, "Mac OS X", "arm64"));
    }

    /// Asserts one platform mapping.
    ///
    /// @param expectedDirectory expected distribution directory.
    /// @param expectedExecutable expected executable name.
    /// @param osName operating system name.
    /// @param osArch operating system architecture.
    private static void assertPlatform(
            String expectedDirectory,
            String expectedExecutable,
            String osName,
            String osArch) {
        @Nullable FastbootExecutableLocator.FastbootPlatform platform =
                FastbootExecutableLocator.platform(osName, osArch);
        assertNotNull(platform);
        assertEquals(expectedDirectory, platform.directory());
        assertEquals(expectedExecutable, platform.executableName());
    }
}
