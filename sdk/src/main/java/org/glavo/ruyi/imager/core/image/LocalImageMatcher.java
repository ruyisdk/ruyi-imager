// Copyright (c) 2026 Glavo
// SPDX-License-Identifier: MPL-2.0

package org.glavo.ruyi.imager.core.image;

import kala.compress.archivers.tar.TarConstants;
import kala.compress.archivers.tar.TarUtils;
import org.glavo.ruyi.imager.core.ProgressReporter;
import org.jetbrains.annotations.NotNullByDefault;
import org.jetbrains.annotations.Unmodifiable;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/// Identifies local image formats and catalog distfiles by content without extracting them.
@NotNullByDefault
public final class LocalImageMatcher {
    /// Prevents construction.
    private LocalImageMatcher() {
    }

    /// Returns whether the file starts with a recognized compression frame or archive header.
    /// A negative result does not establish that the file is a valid disk image.
    /// @throws IOException when the file cannot be read.
    public static boolean isPackedFile(Path source) throws IOException {
        byte @Unmodifiable [] header;
        try (InputStream input = Files.newInputStream(source)) {
            header = input.readNBytes(TarConstants.DEFAULT_RCDSIZE);
        }
        return (startsWith(header, 0x1f, 0x8b, 8) && header.length >= 4 && (header[3] & 0xe0) == 0) // gzip
                || startsWith(header, 0xfd, '7', 'z', 'X', 'Z', 0)
                || (startsWith(header, 'B', 'Z', 'h') && header.length >= 4 && header[3] >= '1' && header[3] <= '9')
                || startsWith(header, 0x28, 0xb5, 0x2f, 0xfd) // Zstandard
                || startsWith(header, 0x04, 0x22, 0x4d, 0x18) // LZ4
                || startsWith(header, 0x02, 0x21, 0x4c, 0x18) // legacy LZ4
                || (header.length >= 4 && (header[0] & 0xf0) == 0x50 && header[1] == 0x2a
                        && header[2] == 0x4d && header[3] == 0x18) // Zstandard/LZ4 skippable frame
                || startsWith(header, 'P', 'K', 3, 4) || startsWith(header, 'P', 'K', 5, 6)
                || startsWith(header, 'P', 'K', 7, 8)
                || startsWith(header, '!', '<', 'a', 'r', 'c', 'h', '>', '\n') // ar, including Debian packages
                || startsWith(header, '7', 'z', 0xbc, 0xaf, 0x27, 0x1c)
                || isTarHeader(header);
    }

    /// Compares a signature with unsigned bytes at the start of the file.
    private static boolean startsWith(byte @Unmodifiable [] header, int @Unmodifiable ... signature) {
        if (header.length < signature.length) {
            return false;
        }
        for (int i = 0; i < signature.length; i++) {
            if ((header[i] & 0xff) != signature[i]) {
                return false;
            }
        }
        return true;
    }

    /// Recognizes checksummed tar headers, including older headers with no ustar magic.
    private static boolean isTarHeader(byte @Unmodifiable [] header) {
        if (header.length != TarConstants.DEFAULT_RCDSIZE || header[0] == 0) {
            return false;
        }
        // Require an actual octal checksum, not a blank field in a disk sector.
        int start = TarConstants.CHKSUM_OFFSET;
        int end = start + TarConstants.CHKSUMLEN;
        while (start < end && header[start] == ' ') {
            start++;
        }
        if (start == end || header[start] < '0' || header[start] > '7') {
            return false;
        }
        try {
            return TarUtils.verifyCheckSum(header);
        } catch (IllegalArgumentException _) {
            return false;
        }
    }

    /// Returns every matching catalog entry; filenames never establish identity.
    /// @param source regular, nonempty local file.
    /// @param catalog fixed catalog snapshot.
    /// @param reporter cancellable read progress.
    /// @return candidates in catalog order, including incomplete combinations.
    /// @throws IOException when the file cannot be read or changes size.
    public static @Unmodifiable List<LocalImageMatch> match(
            Path source, ImageCatalog catalog, ProgressReporter reporter) throws IOException {
        if (!Files.isRegularFile(source)) {
            throw new IOException("Not a regular local image file: " + source);
        }
        DistfileIntegrity.checkInterrupted();
        long size = Files.size(source);
        @Unmodifiable List<ImageEntry> candidates = catalog.images().stream()
                .filter(image -> image.distfiles().stream().anyMatch(file ->
                        DistfileIntegrity.hasSupportedChecksum(file)
                                && (file.sizeBytes() == null || file.sizeBytes() == size)))
                .toList();
        if (size == 0 || candidates.isEmpty()) {
            return List.of();
        }
        var fingerprint = DistfileIntegrity.read(source, OutputStream.nullOutputStream(), reporter,
                candidates.stream().flatMap(image -> image.distfiles().stream()).toList());
        List<LocalImageMatch> matches = new ArrayList<>();
        for (ImageEntry image : candidates) {
            @Unmodifiable List<RuyiDistfile> files = image.distfiles().stream()
                    .filter(DistfileIntegrity::hasSupportedChecksum)
                    .filter(file -> DistfileIntegrity.matches(fingerprint, file)).toList();
            if (!files.isEmpty()) {
                matches.add(new LocalImageMatch(image, files));
            }
        }
        return List.copyOf(matches);
    }
}
