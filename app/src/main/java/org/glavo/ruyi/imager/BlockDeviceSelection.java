// Copyright (c) 2026 Glavo
// SPDX-License-Identifier: MPL-2.0

package org.glavo.ruyi.imager;

import org.glavo.ruyi.imager.core.device.BlockDevice;
import org.jetbrains.annotations.NotNullByDefault;
import org.jetbrains.annotations.Unmodifiable;

import java.util.List;

/// Filters block devices for selection without replacing the writer's safety checks.
@NotNullByDefault
public final class BlockDeviceSelection {
    /// Prevents instantiation.
    private BlockDeviceSelection() {
    }

    /// Returns whether a device is a candidate for flashing.
    ///
    /// @param target target device.
    /// @return whether the target is not blocked by safety flags.
    public static boolean targetWritable(BlockDevice target) {
        return target.removable()
                && !target.system()
                && (target.sizeBytes() > 0L || target.fileBacked())
                && !target.readOnly()
                && (!target.mounted() || targetPreparablyMounted(target));
    }

    /// Returns the block targets offered by the CLI and GUI.
    ///
    /// @param targets detected target devices.
    /// @return supported target devices.
    public static @Unmodifiable List<BlockDevice> supportedTargets(List<BlockDevice> targets) {
        return targets.stream()
                .filter(BlockDeviceSelection::targetWritable)
                .toList();
    }

    /// Returns whether a mounted target can be prepared by the current writer.
    ///
    /// @param target target device.
    /// @return whether the mounted target can be prepared automatically.
    public static boolean targetPreparablyMounted(BlockDevice target) {
        return target.mounted()
                && target.removable()
                && (target.id().startsWith("windows-disk-")
                        || target.id().startsWith("linux-disk-")
                        || target.id().startsWith("macos-disk-"));
    }
}
