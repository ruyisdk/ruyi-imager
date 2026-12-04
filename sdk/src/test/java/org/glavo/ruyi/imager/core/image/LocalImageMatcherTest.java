// Copyright (c) 2026 Glavo
// SPDX-License-Identifier: MPL-2.0

package org.glavo.ruyi.imager.core.image;

import kala.compress.archivers.tar.TarArchiveEntry;
import org.jetbrains.annotations.NotNullByDefault;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HexFormat;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Tests bounded, name-independent packed-file recognition.
@NotNullByDefault
final class LocalImageMatcherTest {
    /// Recognizes compression frames and archive signatures without their usual extension.
    @ParameterizedTest
    @ValueSource(strings = {
            "1f8b0800", "fd377a585a00", "425a6839", "28b52ffd", "04224d18", "02214c18", "5f2a4d18",
            "504b0304", "504b0506", "504b0708", "213c617263683e0a", "377abcaf271c"
    })
    void recognizesRenamedPackedFile(String signature, @TempDir Path directory) throws IOException {
        Path source = Files.write(directory.resolve("disk.img"), HexFormat.of().parseHex(signature));
        assertTrue(LocalImageMatcher.isPackedFile(source));
    }

    /// Short reads and misleading extensions do not establish a format.
    @ParameterizedTest
    @ValueSource(strings = {"", "1f", "1f8b0000", "1f8b08e0", "fd377a585a", "425a6830", "504b", "504b0000"})
    void ignoresIncompleteOrInvalidSignatures(String prefix, @TempDir Path directory) throws IOException {
        Path source = Files.write(directory.resolve("disk.img.gz"), HexFormat.of().parseHex(prefix));
        assertFalse(LocalImageMatcher.isPackedFile(source));
    }

    /// The first tar record must have a valid checksum, not just a ustar marker.
    @Test
    void checksTarHeader(@TempDir Path directory) throws IOException {
        byte[] header = new byte[512];
        new TarArchiveEntry("disk.img").writeEntryHeader(header);
        Path source = Files.write(directory.resolve("renamed.bin"), header);
        assertTrue(LocalImageMatcher.isPackedFile(source));
        header[0]++;
        Files.write(source, header);
        assertFalse(LocalImageMatcher.isPackedFile(source));
    }

    /// Zero-filled sectors and an MBR containing archive magic are not packed files.
    @Test
    void acceptsDiskSectors(@TempDir Path directory) throws IOException {
        byte[] disk = new byte[4096];
        Path source = Files.write(directory.resolve("disk.tar"), disk);
        assertFalse(LocalImageMatcher.isPackedFile(source));
        disk[0] = (byte) 0xeb;
        // One Linux partition spans LBAs 1 through 7; bootstrap bytes happen to contain ustar magic.
        disk[446 + 4] = (byte) 0x83;
        disk[446 + 8] = 1;
        disk[446 + 12] = 7;
        byte[] marker = "ustar\00000".getBytes(StandardCharsets.US_ASCII);
        System.arraycopy(marker, 0, disk, 257, marker.length);
        disk[510] = 0x55;
        disk[511] = (byte) 0xaa;
        System.arraycopy(HexFormat.of().parseHex("504b0304"), 0, disk, 512, 4);
        Files.write(source, disk);
        assertFalse(LocalImageMatcher.isPackedFile(source));
    }

    /// An unreadable path is not classified as a raw image.
    @Test
    void propagatesReadFailure(@TempDir Path directory) {
        assertThrows(IOException.class, () -> LocalImageMatcher.isPackedFile(directory.resolve("missing")));
    }
}
