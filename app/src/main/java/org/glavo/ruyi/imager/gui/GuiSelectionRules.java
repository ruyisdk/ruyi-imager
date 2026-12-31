// Copyright (c) 2026 Glavo
// SPDX-License-Identifier: MPL-2.0

package org.glavo.ruyi.imager.gui;

import org.glavo.ruyi.imager.BlockDeviceSelection;
import org.glavo.ruyi.imager.core.ProvisionStrategies;
import org.glavo.ruyi.imager.core.device.BlockDevice;
import org.glavo.ruyi.imager.core.flash.FlashTarget;
import org.glavo.ruyi.imager.core.image.ImageEntry;
import org.jetbrains.annotations.NotNullByDefault;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.Unmodifiable;

import java.nio.file.Path;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/// Pure GUI selection rules shared by the JavaFX window and unit tests.
@NotNullByDefault
final class GuiSelectionRules {
    /// Prevents construction of the selection-rule utility.
    private GuiSelectionRules() {
    }

    /// Returns whether an image requires partition-specific block targets.
    ///
    /// @param image image entry.
    /// @return whether the image should use a partition target map.
    static boolean requiresPartitionTargets(@Nullable ImageEntry image) {
        return image != null && ProvisionStrategies.isDD(image.strategy()) && image.partitionMap().size() > 1;
    }

    /// Returns whether the target is known to be too small. Unknown sizes are checked before writing.
    static boolean insufficientCapacity(BlockDevice target, long requiredBytes) {
        return target.sizeBytes() > 0 && requiredBytes > target.sizeBytes();
    }

    /// Returns whether partition target selections are complete and writable.
    ///
    /// @param image selected image.
    /// @param target selected target.
    /// @param sizes known write sizes keyed by partition.
    /// @return whether every image partition has a unique writable block target.
    static boolean partitionTargetsReady(ImageEntry image, FlashTarget target, @Unmodifiable Map<String, Long> sizes) {
        if (!partitionTargetKeysMatch(image, target)) {
            return false;
        }

        Set<Path> paths = new HashSet<>();
        for (String partition : image.partitionMap().keySet()) {
            @Nullable BlockDevice blockDevice = target.blockDevices().get(partition);
            if (blockDevice == null || !BlockDeviceSelection.targetWritable(blockDevice)
                    || insufficientCapacity(blockDevice, sizes.getOrDefault(partition, 0L))) {
                return false;
            }
            if (!paths.add(blockDevice.path().toAbsolutePath().normalize())) {
                return false;
            }
        }
        return true;
    }

    /// Returns whether selected partition target keys match image partition keys.
    ///
    /// @param image selected image.
    /// @param target selected target.
    /// @return whether the target map contains exactly the required partitions.
    static boolean partitionTargetKeysMatch(@Nullable ImageEntry image, FlashTarget target) {
        return image != null
                && target.blockDevice() == null
                && target.fastbootDevice() == null
                && target.blockDevices().keySet().equals(image.partitionMap().keySet());
    }
}
