// Copyright (c) 2026 Glavo
// SPDX-License-Identifier: MPL-2.0

package org.glavo.ruyi.imager.gui;

import io.github.palexdev.materialfx.controls.MFXButton;
import io.github.palexdev.materialfx.controls.MFXComboBox;
import io.github.palexdev.materialfx.controls.MFXProgressBar;
import io.github.palexdev.materialfx.dialogs.MFXGenericDialogBuilder;
import io.github.palexdev.materialfx.dialogs.MFXStageDialog;
import io.github.palexdev.materialfx.dialogs.MFXStageDialogBuilder;
import io.github.palexdev.materialfx.enums.FloatMode;
import io.github.palexdev.materialfx.theming.JavaFXThemes;
import io.github.palexdev.materialfx.theming.MaterialFXStylesheets;
import io.github.palexdev.materialfx.theming.UserAgentBuilder;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.beans.binding.BooleanBinding;
import javafx.beans.binding.BooleanBinding;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.collections.FXCollections;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.css.PseudoClass;
import javafx.event.ActionEvent;
import javafx.geometry.Orientation;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.ScrollBar;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.RadioButton;
import javafx.scene.control.SplitPane;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.stage.Stage;
import javafx.stage.Window;
import org.glavo.ruyi.imager.core.AppDirectories;
import org.glavo.ruyi.imager.core.AppServices;
import org.glavo.ruyi.imager.core.OperationResult;
import org.glavo.ruyi.imager.core.ProgressEvent;
import org.glavo.ruyi.imager.core.ProgressUnit;
import org.glavo.ruyi.imager.core.ProgressReporter;
import org.glavo.ruyi.imager.core.StrategySupport;
import org.glavo.ruyi.imager.core.device.BlockDevice;
import org.glavo.ruyi.imager.core.device.BlockDeviceService;
import org.glavo.ruyi.imager.core.fastboot.FastbootDevice;
import org.glavo.ruyi.imager.core.fastboot.FastbootFlashResult;
import org.glavo.ruyi.imager.core.fastboot.FastbootService;
import org.glavo.ruyi.imager.core.flash.FlashRequest;
import org.glavo.ruyi.imager.core.flash.FlashService;
import org.glavo.ruyi.imager.core.flash.FlashTarget;
import org.glavo.ruyi.imager.core.image.ImageCatalog;
import org.glavo.ruyi.imager.core.image.ImageCatalogService;
import org.glavo.ruyi.imager.core.image.ImageEntry;
import org.glavo.ruyi.imager.core.image.ImageTarget;
import org.glavo.ruyi.imager.core.image.RuyiDistfile;
import org.glavo.ruyi.imager.core.repo.RepositoryService;
import org.glavo.ruyi.imager.i18n.Messages;
import org.glavo.ruyi.imager.update.BuildInfo;
import org.glavo.ruyi.imager.update.UpdateChannel;
import org.glavo.ruyi.imager.update.UpdateChecker;
import org.glavo.ruyi.imager.update.UpdateSource;
import org.jetbrains.annotations.NotNullByDefault;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.Unmodifiable;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.opentest4j.TestAbortedException;

import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.FutureTask;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.zip.GZIPOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.parallel.Resources.SYSTEM_PROPERTIES;

/// Smoke tests for JavaFX controls used by the main window selection flows.
@NotNullByDefault
public final class MainWindowJavaFxSmokeTest {
    /// Dropping a renamed archive prepares its matching recipe or reports it as packed without offering a raw write.
    @ParameterizedTest(name = "Drop local archive: checksum matches = {0}")
    @ValueSource(booleans = {true, false})
    public void identifiesDroppedArchiveByChecksum(boolean matches, @TempDir Path directory) throws Exception {
        Path source = directory.resolve("renamed.img");
        try (var gzip = new GZIPOutputStream(Files.newOutputStream(source))) {
            gzip.write(42);
        }
        String checksum = matches
                ? HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(source)))
                : "0".repeat(64);
        var file = new RuyiDistfile("catalog.img.gz", List.of(), Files.size(source), Map.of("sha256", checksum),
                false, false, null, 0, List.of(), null);
        var image = new ImageEntry("test", "board-image", "board", "1.0", null, "board-image/board(1.0)",
                "Test image", "Test", "board", "generic", "dd-v1", Map.of("disk", "catalog.img"),
                List.of(file), StrategySupport.SUPPORTED);
        AtomicInteger preparations = new AtomicInteger();
        AtomicInteger downloads = new AtomicInteger();
        ImageCatalogService catalog = new ImageCatalogService() {
            /// Supplies a single candidate to the background identification task.
            @Override
            public ImageCatalog listImages() {
                assertFalse(Platform.isFxApplicationThread());
                return new ImageCatalog(List.of(image));
            }

            /// Accepts only local preparation of the identified file.
            @Override
            public @Unmodifiable List<RuyiDistfile> prepareLocalImage(
                    ImageEntry selected, List<Path> sources, boolean allowDownload, ProgressReporter reporter) {
                assertFalse(Platform.isFxApplicationThread());
                assertSame(image, selected);
                assertEquals(List.of(source), sources);
                assertFalse(allowDownload);
                preparations.incrementAndGet();
                return List.of();
            }

            /// Records unexpected downloads without contacting a server.
            @Override
            public Path downloadImage(ImageEntry selected, ProgressReporter reporter) throws IOException {
                downloads.incrementAndGet();
                throw new IOException("Unexpected image download.");
            }
        };
        MainWindow window = runOnJavaFxThread(() -> new MainWindow(testServices(directory, catalog)));
        Stage owner = runOnJavaFxThread(() -> {
            Stage stage = new Stage();
            stage.setScene(new Scene(window.root()));
            if (!matches) {
                stage.show();
            }
            return stage;
        });
        try {
            var stateType = MainWindow.class.getDeclaredField("state").getType();
            var state = stateType.getDeclaredConstructor(ImageEntry.class, Path.class, FlashTarget.class, boolean.class);
            state.setAccessible(true);
            Object previous = state.newInstance(null, directory.resolve("old.img"),
                    FlashTarget.blockDevice(blockDevice("old", directory.resolve("target"))), false);
            runOnJavaFxThread(() -> {
                setWindowField(window, "state", previous);
                assertFalse(window.importDroppedFiles(List.of(directory.toFile())));
                assertFalse(window.importDroppedFiles(List.of(directory.resolve("missing.img").toFile())));
                assertFalse(window.importDroppedFiles(List.of(source.toFile(), directory.toFile())));
                assertFalse(windowBusy(window).get());
                assertTrue(window.importDroppedFiles(List.of(source.toFile())));
                assertFalse(window.importDroppedFiles(List.of(source.toFile())), "A second drop must not replace an active import");
                return null;
            });

            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(FX_TIMEOUT_SECONDS);
            while (!runOnJavaFxThread(() -> {
                @Nullable Stage dialog = ownedDialog(owner);
                if (dialog != null) {
                    try {
                        assertFalse(matches, "A unique checksum match must not open a dialog: " + dialog.getTitle());
                        Scene scene = dialog.getScene();
                        assertNotNull(scene.lookup(".material-info-dialog"));
                        assertEquals(Messages.get("core.flash.packedLocalImage", source.getFileName()),
                                assertInstanceOf(Label.class, scene.lookup(".dialog-message")).getText());
                        assertEquals(List.of(Messages.get("gui.dialog.ok")), scene.getRoot().lookupAll(".dialog-button")
                                .stream().map(Button.class::cast).map(Button::getText).toList());
                    } finally {
                        dialog.close();
                    }
                    return true;
                }
                if (windowBusy(window).get()) {
                    return false;
                }
                assertTrue(matches, "An unmatched archive must show an informational dialog");
                return true;
            })) {
                assertTrue(System.nanoTime() < deadline, "Local identification did not finish");
                Thread.sleep(20L);
            }
            runOnJavaFxThread(() -> {
                assertEquals(matches ? state.newInstance(image, null, null, true) : previous, windowField(window, "state"));
                return null;
            });
            assertEquals(matches ? 1 : 0, preparations.get());
            assertEquals(0, downloads.get());
        } finally {
            runOnJavaFxThread(() -> {
                @Nullable Stage dialog = ownedDialog(owner);
                if (dialog != null) {
                    dialog.close();
                }
                window.shutdown();
                owner.hide();
                return null;
            });
        }
    }

    /// Returns a showing dialog belonging to the test window, including during a nested event loop.
    private static @Nullable Stage ownedDialog(Stage owner) {
        return Window.getWindows().stream().filter(Stage.class::isInstance).map(Stage.class::cast)
                .filter(stage -> stage.getOwner() == owner).findFirst().orElse(null);
    }

    /// Cancelling local preparation leaves the existing selection intact and restores controls.
    @Test
    public void cancelsLocalPreparationWithoutChangingSelection(@TempDir Path directory) throws Exception {
        MainWindow window = runOnJavaFxThread(() -> new MainWindow(testServices(directory)));
        CountDownLatch release = new CountDownLatch(1);
        CompletableFuture<Boolean> finished = new CompletableFuture<>();
        AtomicInteger completions = new AtomicInteger();
        Object original = runOnJavaFxThread(() -> windowField(window, "state"));
        try {
            runOnJavaFxThread(() -> {
                windowBusy(window).addListener((_, _, busy) -> {
                    if (!busy) {
                        finished.complete(true);
                    }
                });
                Task<Boolean> task = new Task<>() {
                    /// Blocks until interrupted without reading files or opening a device.
                    @Override
                    protected Boolean call() throws Exception {
                        return release.await(FX_TIMEOUT_SECONDS, TimeUnit.SECONDS);
                    }
                };
                var start = MainWindow.class.getDeclaredMethod("startLocalImageTask", Task.class, Consumer.class);
                start.setAccessible(true);
                start.invoke(window, task, (Consumer<Boolean>) _ -> completions.incrementAndGet());
                Button local = (Button) windowField(window, "localImageButton");
                assertFalse(local.isDisabled());
                assertTrue(((Button) windowField(window, "settingsButton")).isDisabled());
                local.fire();
                assertTrue(local.isDisabled());
                return null;
            });
            assertTrue(finished.get(FX_TIMEOUT_SECONDS, TimeUnit.SECONDS));
            runOnJavaFxThread(() -> {
                assertSame(original, windowField(window, "state"));
                assertEquals(0, completions.get());
                assertFalse(windowBusy(window).get());
                assertFalse(((Button) windowField(window, "localImageButton")).isDisabled());
                assertFalse(((Button) windowField(window, "settingsButton")).isDisabled());
                return null;
            });
        } finally {
            release.countDown();
            runOnJavaFxThread(() -> {
                window.shutdown();
                return null;
            });
        }
    }

    /// Prepared local images use catalog strategies and never inherit a previously chosen device.
    @Test
    public void preparedLocalImageSelectsCatalogStrategy(@TempDir Path directory) throws Exception {
        runOnJavaFxThread(() -> {
            MainWindow window = new MainWindow(testServices(directory));
            try {
                var stateField = MainWindow.class.getDeclaredField("state");
                stateField.setAccessible(true);
                Class<?> stateClass = stateField.getType();
                var constructor = stateClass.getDeclaredConstructor(ImageEntry.class, Path.class, FlashTarget.class);
                constructor.setAccessible(true);
                stateField.set(window, constructor.newInstance(null, directory.resolve("old.img"),
                        FlashTarget.blockDevice(blockDevice("old", directory.resolve("target")))));
                ImageEntry image = image("board-image", "Local fastboot image", "generic", "fastboot-v1", Map.of("rootfs", "rootfs.img"));
                var select = MainWindow.class.getDeclaredMethod("selectPreparedLocalImage", ImageEntry.class);
                select.setAccessible(true);
                select.invoke(window, image);
                Object state = stateField.get(window);
                var download = (Button) windowField(window, "downloadOsButton");
                assertFalse(download.isVisible());
                assertFalse(download.isManaged());
                window.showHomeCatalog(new MainWindow.CatalogLoadResult(List.of(image), Map.of()));
                assertNull(((ListView<?>) windowField(window, "catalogList")).getSelectionModel().getSelectedItem());
                for (String property : List.of("localImage", "target")) {
                    var getter = stateClass.getDeclaredMethod(property);
                    getter.setAccessible(true);
                    assertNull(getter.invoke(state));
                }
                var getter = stateClass.getDeclaredMethod("image");
                getter.setAccessible(true);
                assertSame(image, getter.invoke(state));
                var fastboot = MainWindow.class.getDeclaredMethod("requiresFastbootTarget");
                fastboot.setAccessible(true);
                assertEquals(true, fastboot.invoke(window));

                var raw = MainWindow.class.getDeclaredMethod("selectRawLocalImage", Path.class);
                raw.setAccessible(true);
                raw.invoke(window, directory.resolve("raw.img"));
                assertNull(getter.invoke(stateField.get(window)));
                assertEquals(false, fastboot.invoke(window));
            } finally {
                window.shutdown();
            }
            return null;
        });
    }

    /// Shows every compatible board and variant without requiring a board selection.
    ///
    /// @param directory isolated application state directory.
    /// @throws Exception when the JavaFX action fails.
    @Test
    public void selectsSharedImageForEveryRelatedBoard(@TempDir Path directory) throws Exception {
        runOnJavaFxThread(() -> {
            MainWindow window = new MainWindow(testServices(directory));
            try {
                ImageEntry image = new ImageEntry("test", "image-combo", "shared", "1.0.0", null,
                        "image-combo/shared(1.0.0)", "Shared image",
                        List.of(new ImageTarget("Allwinner", "awol-d1dev", "sd"),
                                new ImageTarget("Sipeed", "sipeed-licheerv", "generic"),
                                new ImageTarget("Sipeed", "sipeed-licheerv", "alternate")),
                        "dd-v1", Map.of("disk", "image.img"), List.of(), StrategySupport.SUPPORTED, List.of());
                var select = MainWindow.class.getDeclaredMethod("selectCatalogImage", ImageEntry.class);
                select.setAccessible(true);
                select.invoke(window, image);
                var hardware = MainWindow.class.getDeclaredMethod("boardLabel");
                hardware.setAccessible(true);
                assertEquals("awol-d1dev (sd), sipeed-licheerv, sipeed-licheerv (alternate)", hardware.invoke(window));
                assertFalse(((Button) windowField(window, "storageButton")).isDisabled());
                assertTrue(((Button) windowField(window, "flashButton")).isDisabled());
            } finally {
                window.shutdown();
            }
            return null;
        });
    }

    /// Boards combine supplier catalogs while supplier filters retain target associations.
    @Test
    public void combinesSuppliersWithoutMixingBoardAssociations() throws Exception {
        runOnJavaFxThread(() -> {
            ImageEntry shared = new ImageEntry("test", "image-combo", "shared", "1.0.0", null,
                    "image-combo/shared(1.0.0)", "Shared image",
                    List.of(new ImageTarget("Sipeed", "board-a", "sd"),
                            new ImageTarget("Sipeed", "board-a", "emmc"),
                            new ImageTarget("PLCT", "board-b", "sd")),
                    "dd-v1", Map.of("disk", "shared.img"), List.of(), StrategySupport.SUPPORTED, List.of());
            ImageEntry alternate = new ImageEntry("test", "image-combo", "alternate", "1.0.0", null,
                    "image-combo/alternate(1.0.0)", "Alternate image",
                    List.of(new ImageTarget("PLCT", "board-a", "sd")),
                    "dd-v1", Map.of(), List.of(), StrategySupport.SUPPORTED, List.of());
            ImageEntry unassigned = new ImageEntry("test", "board-image", "other", "1.0.0", null,
                    "board-image/other(1.0.0)", "Other image", "PLCT", "", "generic", "dd-v1",
                    Map.of("disk", "other.img"), List.of(), StrategySupport.SUPPORTED);
            ListView<ImageEntry> list = MainWindow.catalogListView();
            VBox content = (VBox) MainWindow.operatingSystemSelectionContent("Images", list,
                    List.of(shared, alternate, unassigned), shared, _ -> {});
            Scene scene = new Scene(content);
            scene.getStylesheets().add(applicationStylesheet());
            content.applyCss();
            content.layout();
            @SuppressWarnings("unchecked")
            MFXComboBox<MainWindow.FilterChoice> boards = (MFXComboBox<MainWindow.FilterChoice>) content.lookup("#image-board-filter");
            @SuppressWarnings("unchecked")
            MFXComboBox<MainWindow.FilterChoice> filter = (MFXComboBox<MainWindow.FilterChoice>) content.lookup("#image-supplier-filter");
            @SuppressWarnings("unchecked")
            MFXComboBox<MainWindow.FilterChoice> variants = (MFXComboBox<MainWindow.FilterChoice>) content.lookup("#image-variant-filter");
            assertEquals(3, list.getItems().size());
            boards.selectItem(new MainWindow.FilterChoice(""));
            assertEquals(List.of(new MainWindow.FilterChoice(null), new MainWindow.FilterChoice("PLCT")), filter.getItems());
            assertEquals(List.of(new MainWindow.FilterChoice(null), new MainWindow.FilterChoice("generic")), variants.getItems());
            assertSame(unassigned, list.getItems().getFirst());
            boards.selectFirst();
            TextField search = (TextField) content.lookup(".selection-search");
            search.setText("board-b");
            assertEquals(1, list.getItems().size());
            assertEquals(List.of(new MainWindow.FilterChoice(null), new MainWindow.FilterChoice("board-b")), boards.getItems());
            var match = list.getItems().getFirst();
            assertSame(shared, match);
            list.getSelectionModel().select(match);
            search.setText("");
            boards.selectItem(new MainWindow.FilterChoice("board-a"));
            assertSame(shared, list.getSelectionModel().getSelectedItem());
            search.setText("board-b");
            assertTrue(list.getItems().isEmpty());
            search.setText("");
            filter.selectItem(new MainWindow.FilterChoice("PLCT"));
            assertEquals(List.of(new MainWindow.FilterChoice(null), new MainWindow.FilterChoice("sd")), variants.getItems());
            assertNull(list.getSelectionModel().getSelectedItem());
            assertEquals(List.of(alternate), list.getItems());
            list.getSelectionModel().selectFirst();
            CheckBox flashable = (CheckBox) content.lookup(".check-box");
            flashable.setSelected(true);
            assertTrue(list.getItems().isEmpty());
            assertNull(list.getSelectionModel().getSelectedItem());
            assertEquals("board-a", boards.getSelectedItem().value());
            assertEquals("PLCT", filter.getSelectedItem().value());
            assertEquals(List.of(new MainWindow.FilterChoice(null)), variants.getItems());
            flashable.setSelected(false);
            filter.selectFirst();
            assertNull(list.getSelectionModel().getSelectedItem());
            assertEquals(2, list.getItems().size());
            boards.selectFirst();
            variants.selectItem(new MainWindow.FilterChoice("emmc"));
            assertEquals(List.of(new MainWindow.FilterChoice(null), new MainWindow.FilterChoice("board-a")), boards.getItems());
            assertEquals(List.of(new MainWindow.FilterChoice(null), new MainWindow.FilterChoice("Sipeed")), filter.getItems());
            variants.selectFirst();
            filter.selectItem(new MainWindow.FilterChoice("Sipeed"));
            assertEquals(List.of(new MainWindow.FilterChoice(null), new MainWindow.FilterChoice("board-a")), boards.getItems());
            assertEquals(List.of(new MainWindow.FilterChoice(null), new MainWindow.FilterChoice("emmc"),
                    new MainWindow.FilterChoice("sd")), variants.getItems());
            return null;
        });
    }

    /// Switching from a raw file to the catalog cannot carry over the old physical target.
    @Test
    public void selectsImageDirectlyAndClearsPreviousDevice(@TempDir Path directory) throws Exception {
        runOnJavaFxThread(() -> {
            MainWindow window = new MainWindow(testServices(directory));
            try {
                assertFalse(((Node) windowField(window, "catalogSurface")).isDisabled());
                var field = MainWindow.class.getDeclaredField("state");
                field.setAccessible(true);
                Class<?> stateClass = field.getType();
                var constructor = stateClass.getDeclaredConstructor(ImageEntry.class, Path.class, FlashTarget.class);
                constructor.setAccessible(true);
                field.set(window, constructor.newInstance(null, directory.resolve("local.img"),
                        FlashTarget.blockDevice(blockDevice("old", directory.resolve("target")))));
                var refresh = MainWindow.class.getDeclaredMethod("refreshState");
                refresh.setAccessible(true);
                refresh.invoke(window);
                assertFalse(((Node) windowField(window, "catalogSurface")).isDisabled());
                var select = MainWindow.class.getDeclaredMethod("selectCatalogImage", ImageEntry.class);
                select.setAccessible(true);
                select.invoke(window, image("board-image", "Catalog image", "generic", "dd-v1", Map.of("disk", "disk.img")));
                Object state = field.get(window);
                for (String property : List.of("localImage", "target")) {
                    var getter = stateClass.getDeclaredMethod(property);
                    getter.setAccessible(true);
                    assertNull(getter.invoke(state));
                }
                assertFalse(((Node) windowField(window, "catalogSurface")).isDisabled());
                assertFalse(((Button) windowField(window, "storageButton")).isDisabled());
                assertTrue(((Button) windowField(window, "flashButton")).isDisabled());
            } finally {
                window.shutdown();
            }
            return null;
        });
    }

    /// Maximum time to wait for one JavaFX action.
    private static final long FX_TIMEOUT_SECONDS = 10L;

    /// Starts the JavaFX toolkit with the application's MaterialFX theme for smoke tests.
    @BeforeAll
    public static void startJavaFx() {
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless(), "JavaFX smoke tests require a graphics environment.");
        try {
            Platform.startup(() -> {
                Platform.setImplicitExit(false);
                UserAgentBuilder.builder()
                        .themes(JavaFXThemes.MODENA)
                        .themes(MaterialFXStylesheets.forAssemble(true))
                        .setDeploy(true)
                        .setResolveAssets(true)
                        .build()
                        .setGlobal();
            });
        } catch (IllegalStateException _) {
        } catch (RuntimeException e) {
            throw new TestAbortedException("JavaFX toolkit is not available.", e);
        }
    }

    /// Constructs the GUI without installers on an unknown architecture regardless of automatic-check preference.
    ///
    /// @param automaticChecks whether automatic checks are enabled.
    /// @param directory isolated application directory without an update manifest.
    /// @throws Exception when preferences or JavaFX execution fail.
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    @ResourceLock(SYSTEM_PROPERTIES)
    public void opensWithoutUpdatePlatformSupport(boolean automaticChecks, @TempDir Path directory) throws Exception {
        AppServices services = testServices(directory);
        GuiPreferences preferences = new GuiPreferences(services.directories());
        preferences.writeStartupSafetyWarningAccepted();
        preferences.writeSettings(Locale.ENGLISH, automaticChecks, UpdateChannel.STABLE);
        runOnJavaFxThread(() -> {
            @Nullable String original = System.getProperty("os.arch");
            MainWindow window;
            System.setProperty("os.arch", "unsupported-arch");
            try {
                window = new MainWindow(services);
            } finally {
                if (original == null) {
                    System.clearProperty("os.arch");
                } else {
                    System.setProperty("os.arch", original);
                }
            }
            try {
                new Scene(window.root());
                assertNotNull(window.root());
                UpdateChecker checker = assertInstanceOf(UpdateChecker.class, windowField(window, "updateChecker"));
                assertNull(checker.target());
                assertNull(windowField(window, "updatePackageManager"));
                window.showStartupActions();
                assertFalse(windowBusy(window).get());
            } finally {
                window.shutdown();
            }
            return null;
        });
    }

    /// A slow or failed metadata fetch neither locks local-file selection nor discards the selected source.
    @Test
    public void localSourceSurvivesCatalogFailure(@TempDir Path directory) throws Exception {
        var entered = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        var finished = new CountDownLatch(1);
        var base = testServices(directory);
        new GuiPreferences(base.directories()).writeStartupSafetyWarningAccepted();
        var repository = new RepositoryService() {
            /// Simulates the first run without a cached checkout.
            @Override
            public boolean hasLocalMetadata() {
                return false;
            }

            /// Allows the test to choose a file while the simulated fetch is pending.
            @Override
            public OperationResult update(ProgressReporter reporter) throws IOException {
                entered.countDown();
                try {
                    if (!release.await(FX_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                        throw new IOException("Timed out waiting for test");
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new IOException(e);
                }
                return OperationResult.failure("offline");
            }
        };
        var services = new AppServices(base.directories(), repository, base.images(), base.devices(), base.fastboot(), base.flash());
        MainWindow window = runOnJavaFxThread(() -> {
            var result = new MainWindow(services);
            result.showStartupActions();
            var loading = (javafx.beans.property.ObjectProperty<?>) windowField(result, "catalogTask");
            loading.addListener((_, _, task) -> {
                if (task == null) finished.countDown();
            });
            return result;
        });
        try {
            assertTrue(entered.await(FX_TIMEOUT_SECONDS, TimeUnit.SECONDS));
            runOnJavaFxThread(() -> {
                assertFalse(windowBusy(window).get());
                assertFalse(((Button) windowField(window, "localImageButton")).isDisabled());
                var raw = MainWindow.class.getDeclaredMethod("selectRawLocalImage", Path.class);
                raw.setAccessible(true);
                raw.invoke(window, directory.resolve("offline.img"));
                return null;
            });
            release.countDown();
            assertTrue(finished.await(FX_TIMEOUT_SECONDS, TimeUnit.SECONDS));
            runOnJavaFxThread(() -> {
                assertTrue(((Label) windowField(window, "osValue")).getText().contains("offline.img"));
                assertFalse(((Button) windowField(window, "storageButton")).isDisabled());
                new Scene(window.root(), 840, 560);
                window.root().applyCss();
                window.root().layout();
                assertNotNull(window.root().lookup(".catalog-surface .header-button"));
                return null;
            });
        } finally {
            release.countDown();
            runOnJavaFxThread(() -> {
                window.shutdown();
                return null;
            });
        }
    }

    /// Verifies that the image list filters results without implicitly selecting an image.
    ///
    /// @throws Exception when JavaFX execution fails.
    @Test
    public void filtersAndSelectsOperatingSystemList() throws Exception {
        runOnJavaFxThread(() -> {
            Locale originalLocale = Messages.locale();
            Messages.setLocale(Locale.ENGLISH);
            try {
                ImageEntry revyos = image(
                        "revyos-test",
                        "RevyOS image for Test Board",
                        "generic",
                        "dd-v1",
                        Map.of("disk", "revyos.raw"));
                ImageEntry ubuntu = image(
                        "ubuntu-test",
                        "Ubuntu image for Test Board",
                        "generic",
                        "dd-v1",
                        Map.of("disk", "ubuntu.raw"));

                ListView<ImageEntry> listView = MainWindow.catalogListView();
                Node content = MainWindow.operatingSystemSelectionContent("Choose OS", listView, List.of(revyos, ubuntu), revyos, _ -> {});
                VBox contentBox = assertInstanceOf(VBox.class, content);
                HBox headerRow = assertInstanceOf(HBox.class, contentBox.getChildren().get(0));
                TextField searchField = assertInstanceOf(
                        TextField.class,
                        headerRow.getChildren().get(headerRow.getChildren().size() - 1));

                assertEquals(revyos, listView.getSelectionModel().getSelectedItem());

                searchField.setText("ubuntu");
                assertEquals(List.of(ubuntu), listView.getItems());

                // Filtering must not select anything by itself.
                assertNull(listView.getSelectionModel().getSelectedItem());

                // Re-filtering must not bring back the image the dialog opened with.
                searchField.setText("revyos");
                assertNull(listView.getSelectionModel().getSelectedItem());

                searchField.clear();
                assertEquals(List.of(revyos, ubuntu), listView.getItems());
                listView.getSelectionModel().select(ubuntu);
                assertSame(ubuntu, listView.getSelectionModel().getSelectedItem());
            } finally {
                Messages.setLocale(originalLocale);
            }
            return null;
        });
    }

    /// Verifies that dialogs map Escape to cancel and Enter to confirm.
    ///
    /// @throws Exception when JavaFX execution fails.
    @Test
    public void handlesDialogKeyboardShortcuts() throws Exception {
        runOnJavaFxThread(() -> {
            Pane content = new Pane();
            AtomicInteger cancels = new AtomicInteger();
            AtomicInteger confirms = new AtomicInteger();
            MainWindow.installDialogKeyHandling(content, cancels::incrementAndGet, confirms::incrementAndGet);

            content.fireEvent(keyPressed(KeyCode.ESCAPE));
            assertEquals(1, cancels.get());
            assertEquals(0, confirms.get());

            content.fireEvent(keyPressed(KeyCode.ENTER));
            assertEquals(1, cancels.get());
            assertEquals(1, confirms.get());

            content.fireEvent(keyPressed(KeyCode.A));
            assertEquals(1, cancels.get());
            assertEquals(1, confirms.get());
            return null;
        });
    }

    /// Verifies that the confirm state follows the current selection of a list.
    ///
    /// @throws Exception when JavaFX execution fails.
    @Test
    public void reportsSelectionConfirmState() throws Exception {
        runOnJavaFxThread(() -> {
            ListView<String> listView = new ListView<>();
            listView.setItems(FXCollections.observableArrayList("alpha", "beta"));
            BooleanBinding listConfirm = MainWindow.selectionCanConfirm(listView);
            assertFalse(listConfirm.get());

            listView.getSelectionModel().selectFirst();
            assertTrue(listConfirm.get());

            listView.getSelectionModel().clearSelection();
            assertFalse(listConfirm.get());
            return null;
        });
    }

    /// Verifies that the partition dialog cannot be confirmed until every partition has a target.
    ///
    /// @param temporaryDirectory temporary application directory.
    /// @throws Exception when JavaFX execution fails.
    @Test
    public void requiresEveryPartitionTargetBeforeConfirming(@TempDir Path temporaryDirectory) throws Exception {
        runOnJavaFxThread(() -> {
            BlockDevice boot = blockDevice("boot", temporaryDirectory.resolve("boot.raw"));
            BlockDevice root = blockDevice("root", temporaryDirectory.resolve("root.raw"));

            MFXComboBox<BlockDevice> bootSelector = new MFXComboBox<>();
            bootSelector.getItems().setAll(List.of(boot, root));
            MFXComboBox<BlockDevice> rootSelector = new MFXComboBox<>();
            rootSelector.getItems().setAll(List.of(boot, root));

            LinkedHashMap<String, MFXComboBox<BlockDevice>> selectors = new LinkedHashMap<>();
            selectors.put("boot", bootSelector);
            selectors.put("root", rootSelector);

            BooleanBinding ready = MainWindow.partitionSelectorsReady(selectors);
            assertFalse(ready.get());

            bootSelector.setValue(boot);
            assertFalse(ready.get());

            rootSelector.setValue(root);
            assertTrue(ready.get());
            return null;
        });
    }

    /// Verifies that filtering a selection list never selects an item on the user's behalf.
    ///
    /// @throws Exception when JavaFX execution fails.
    @Test
    public void keepsListSelectionIndependentOfFiltering() throws Exception {
        runOnJavaFxThread(() -> {
            ListView<String> listView = new ListView<>();
            Node content = MainWindow.searchableSelectionContent(
                    "Choose",
                    listView,
                    List.of("alpha", "beta", "gamma"),
                    (item, query) -> item.contains(query));
            VBox contentBox = assertInstanceOf(VBox.class, content);
            HBox headerRow = assertInstanceOf(HBox.class, contentBox.getChildren().get(0));
            TextField searchField = assertInstanceOf(
                    TextField.class,
                    headerRow.getChildren().get(headerRow.getChildren().size() - 1));

            // Filtering must not hand the selection to whatever lands on the selected index.
            listView.getSelectionModel().select("alpha");
            searchField.setText("beta");
            assertNull(listView.getSelectionModel().getSelectedItem());

            // A selection that stays visible survives filtering.
            listView.getSelectionModel().select("beta");
            searchField.setText("bet");
            assertEquals("beta", listView.getSelectionModel().getSelectedItem());

            // Clearing the filter restores the chosen item instead of selecting another one.
            searchField.setText("");
            assertEquals("beta", listView.getSelectionModel().getSelectedItem());
            return null;
        });
    }

    /// Creates a key-pressed event for dialog shortcut tests.
    ///
    /// @param code key code.
    /// @return key event.
    private static KeyEvent keyPressed(KeyCode code) {
        return new KeyEvent(KeyEvent.KEY_PRESSED, "", "", code, false, false, false, false);
    }

    /// Verifies that Enter activates the focused button instead of confirming the dialog.
    ///
    /// JavaFX maps Enter to buttons on some platforms only, so the dialog activates the focused
    /// button itself: pressing Enter on a focused cancel button must cancel rather than run the
    /// primary action, which would start writing to the device from the flash confirmation dialog.
    ///
    /// @throws Exception when JavaFX execution fails.
    @Test
    public void activatesFocusedButtonForEnter() throws Exception {
        runOnJavaFxThread(() -> {
            AtomicInteger buttonActions = new AtomicInteger();
            MFXButton cancelButton = new MFXButton("Cancel");
            cancelButton.setOnAction(_ -> buttonActions.incrementAndGet());
            Pane content = new Pane(cancelButton);
            AtomicInteger cancels = new AtomicInteger();
            AtomicInteger confirms = new AtomicInteger();
            MainWindow.installDialogKeyHandling(content, cancels::incrementAndGet, confirms::incrementAndGet);

            Scene scene = new Scene(content, 240.0, 120.0);
            cancelButton.requestFocus();
            assertSame(cancelButton, scene.getFocusOwner());

            content.fireEvent(keyPressed(KeyCode.ENTER));
            assertEquals(1, buttonActions.get());
            assertEquals(0, confirms.get());
            assertEquals(0, cancels.get());

            TextField searchField = new TextField();
            content.getChildren().add(searchField);
            searchField.requestFocus();
            assertSame(searchField, scene.getFocusOwner());

            content.fireEvent(keyPressed(KeyCode.ENTER));
            assertEquals(1, confirms.get());
            return null;
        });
    }

    /// Clearing all filters preserves a visible choice and never creates one from empty results.
    @Test
    public void resetsCatalogFiltersWithoutSelectingAnImage() throws Exception {
        runOnJavaFxThread(() -> {
            var images = manyImages();
            var selected = images.getFirst();
            var list = MainWindow.catalogListView();
            var changes = new ArrayList<@Nullable ImageEntry>();
            Node browser = MainWindow.operatingSystemSelectionContent("Catalog", list, images, selected, changes::add);
            Button reset = (Button) browser.lookup("#catalog-reset-filters");
            TextField search = (TextField) browser.lookup(".selection-search");
            CheckBox flashable = (CheckBox) browser.lookup(".catalog-flashable-filter");
            var menus = List.of("image-board-filter", "image-variant-filter", "image-supplier-filter").stream()
                    .map(id -> (MFXComboBox<?>) browser.lookup("#" + id)).toList();
            assertTrue(reset.isDisabled());
            search.setText(selected.displayName());
            menus.forEach(menu -> menu.selectIndex(1));
            flashable.setSelected(true);
            assertFalse(reset.isDisabled());
            reset.fire();
            assertTrue(reset.isDisabled());
            assertTrue(search.getText().isEmpty());
            assertFalse(flashable.isSelected());
            menus.forEach(menu -> assertEquals(new MainWindow.FilterChoice(null), menu.getSelectedItem()));
            assertSame(selected, list.getSelectionModel().getSelectedItem());
            assertTrue(changes.isEmpty());

            search.setText("no-such-image");
            assertFalse(reset.isDisabled());
            reset.fire();
            assertNull(list.getSelectionModel().getSelectedItem());
            assertEquals(1, changes.size());
            assertNull(changes.getFirst());
            assertEquals(images, list.getItems());
            return null;
        });
    }

    /// Rebuilding a filtered list cannot activate a neighboring image or clear a still-visible selection.
    @Test
    public void catalogFilterReportsOnlyEffectiveSelectionChanges() throws Exception {
        runOnJavaFxThread(() -> {
            var images = manyImages();
            var list = MainWindow.catalogListView();
            var changes = new java.util.ArrayList<@Nullable ImageEntry>();
            Node browser = MainWindow.operatingSystemSelectionContent("Catalog", list, images, null, changes::add);
            list.getSelectionModel().select(list.getItems().getFirst());
            assertEquals(1, changes.size());
            var selected = list.getSelectionModel().getSelectedItem();
            TextField search = (TextField) browser.lookup(".selection-search");
            search.setText("ubuntu");
            assertSame(selected, list.getSelectionModel().getSelectedItem());
            assertEquals(1, changes.size());
            search.setText("no-such-board");
            assertNull(list.getSelectionModel().getSelectedItem());
            assertEquals(2, changes.size());
            assertNull(changes.getLast());
            return null;
        });
    }

    /// Verifies that a selection dialog reports an empty state and cannot be confirmed without items.
    ///
    /// @throws Exception when JavaFX execution fails.
    @Test
    public void reportsEmptySelectionStateWhenSearchMatchesNothing() throws Exception {
        runOnJavaFxThread(() -> {
            Locale originalLocale = Messages.locale();
            Messages.setLocale(Locale.ENGLISH);
            try {
                ImageEntry revyos = image(
                        "revyos-test",
                        "RevyOS image for Test Board",
                        "generic",
                        "dd-v1",
                        Map.of("disk", "revyos.raw"));

                ListView<ImageEntry> listView = MainWindow.catalogListView();
                Node content = MainWindow.operatingSystemSelectionContent(
                        "Choose OS",
                        listView,
                        List.of(revyos),
                        revyos, _ -> {});
                VBox contentBox = assertInstanceOf(VBox.class, content);

                HBox headerRow = assertInstanceOf(HBox.class, contentBox.getChildren().get(0));
                TextField searchField = assertInstanceOf(
                        TextField.class,
                        headerRow.getChildren().get(headerRow.getChildren().size() - 1));
                StackPane selectionArea = assertInstanceOf(StackPane.class, contentBox.getChildren().get(2));
                assertEquals(2, selectionArea.getChildren().size());
                VBox emptyHint = assertInstanceOf(VBox.class, selectionArea.getChildren().get(1));

                BooleanBinding canConfirm = MainWindow.selectionCanConfirm(listView);
                assertTrue(canConfirm.get());
                assertFalse(emptyHint.isVisible());

                searchField.setText("no-such-image");

                assertNull(listView.getSelectionModel().getSelectedItem());
                assertFalse(canConfirm.get());
                assertTrue(emptyHint.isVisible());
            } finally {
                Messages.setLocale(originalLocale);
            }
            return null;
        });
    }

    /// Verifies that multi-partition storage selectors produce a partition target map.
    ///
    /// @param temporaryDirectory temporary application directory.
    /// @throws Exception when JavaFX execution fails.
    @Test
    public void mapsPartitionStorageSelectors(@TempDir Path temporaryDirectory) throws Exception {
        runOnJavaFxThread(() -> {
            MainWindow window = new MainWindow(testServices(temporaryDirectory));
            BlockDevice boot = blockDevice("boot", temporaryDirectory.resolve("boot.raw"));
            BlockDevice root = blockDevice("root", temporaryDirectory.resolve("root.raw"));

            LinkedHashMap<String, MFXComboBox<BlockDevice>> selectors = new LinkedHashMap<>();
            selectors.put("boot", selector(List.of(boot, root), boot));
            selectors.put("root", selector(List.of(boot, root), root));

            @Nullable FlashTarget target = window.partitionTargetSelection(selectors);
            assertNotNull(target);
            assertFalse(target.blockDevices().isEmpty());
            assertEquals(boot, target.blockDevices().get("boot"));
            assertEquals(root, target.blockDevices().get("root"));
            selectors.get("root").setValue(boot);
            assertNull(window.partitionTargetSelection(selectors));
            return null;
        });
    }

    /// Verifies that the operating-system list keeps a visible vertical scrollbar.
    ///
    /// @throws Exception when JavaFX execution fails.
    @Test
    public void showsOperatingSystemListScrollbar() throws Exception {
        runOnJavaFxThread(() -> {
            ListView<ImageEntry> listView = MainWindow.catalogListView();
            Node content = MainWindow.operatingSystemSelectionContent("Choose OS", listView, manyImages(), null, _ -> {});
            Parent parent = assertInstanceOf(Parent.class, content);
            Scene scene = new Scene(parent, 800, 400);
            parent.resize(800, 400);
            @Nullable String stylesheet = applicationStylesheet();
            assertNotNull(stylesheet);
            scene.getStylesheets().add(stylesheet);

            parent.applyCss();
            parent.layout();
            listView.applyCss();
            listView.layout();

            @Nullable ScrollBar verticalScrollBar = verticalScrollBar(listView);
            assertNotNull(verticalScrollBar);
            assertTrue(verticalScrollBar.prefWidth(-1.0) > 0.0);
            assertTrue(verticalScrollBar.isVisible());
            return null;
        });
    }

    /// Checks the actual popup labels, not the editor that displays the current selection.
    @Test
    public void showsReadableComboPopupOptions(@TempDir Path directory) throws Exception {
        runOnJavaFxThread(() -> {
            Platform.setImplicitExit(false);
            MainWindow window = new MainWindow(testServices(directory));
            window.showHomeCatalog(new MainWindow.CatalogLoadResult(manyImages(), Map.of()));
            Stage owner = new Stage();
            try {
                var scene = new Scene(window.root(), 840, 560);
                scene.getStylesheets().add(applicationStylesheet());
                owner.setScene(scene);
                owner.show();
                var selector = (MFXComboBox<?>) scene.lookup("#image-board-filter");
                selector.show();
                var popup = javafx.stage.Window.getWindows().stream()
                        .filter(w -> w instanceof javafx.stage.PopupWindow p && p.getOwnerWindow() == owner)
                        .findFirst().orElseThrow();
                Parent content = popup.getScene().getRoot();
                content.applyCss();
                content.layout();
                Set<String> options = new java.util.HashSet<>();
                for (Node cell : content.lookupAll(".mfx-combo-box-cell")) {
                    Label label = assertInstanceOf(Label.class, cell.lookup(".label"));
                    options.add(label.getText());
                    assertTrue(((Color) label.getTextFill()).getBrightness() < 0.6, label.getText());
                    cell.pseudoClassStateChanged(PseudoClass.getPseudoClass("hover"), true);
                    content.applyCss();
                    assertTrue(((Color) label.getTextFill()).getBrightness() < 0.6, label.getText());
                }
                assertEquals(Set.of(Messages.get("gui.image.allHardware"), "test-board"), options);
            } finally {
                owner.hide();
                window.shutdown();
            }
            return null;
        });
    }

    /// Verifies that MaterialFX selectors center their editor when no floating label is used.
    ///
    /// @throws Exception when JavaFX execution fails.
    @Test
    public void centersMaterialFxSelectorText() throws Exception {
        runOnJavaFxThread(() -> {
            MFXComboBox<String> selector = new MFXComboBox<>();
            selector.setPrefWidth(220.0);
            selector.setText("Simplified Chinese");
            VBox parent = new VBox(selector);
            Scene scene = new Scene(parent);
            @Nullable String stylesheet = applicationStylesheet();
            assertNotNull(stylesheet);
            scene.getStylesheets().add(stylesheet);

            parent.applyCss();
            parent.autosize();
            parent.layout();
            selector.applyCss();
            selector.layout();

            TextField editor = assertInstanceOf(TextField.class, selector.lookup(".text-field"));
            assertEquals(FloatMode.DISABLED, selector.getFloatMode());
            assertEquals(
                    selector.localToScene(selector.getBoundsInLocal()).getCenterY(),
                    editor.localToScene(editor.getBoundsInLocal()).getCenterY(),
                    0.5);
            return null;
        });
    }

    /// Verifies that the brand palette reaches MaterialFX controls without changing destructive action colors.
    ///
    /// @throws Exception when JavaFX execution fails.
    @Test
    public void appliesBrandColorsToControls() throws Exception {
        runOnJavaFxThread(() -> {
            MFXButton action = new MFXButton("Choose image");
            action.getStyleClass().add("step-button");
            MFXButton destructive = new MFXButton("Write image");
            destructive.getStyleClass().add("primary-action-button");
            MFXButton secondary = new MFXButton("Use local image");
            secondary.getStyleClass().add("secondary-action-button");
            MFXProgressBar progress = new MFXProgressBar(0.5);
            MFXComboBox<String> selector = new MFXComboBox<>();
            selector.setText("English");
            VBox parent = new VBox(action, secondary, destructive, progress, selector);
            parent.getStyleClass().add("app-root");
            Scene scene = new Scene(parent, 400, 240);
            @Nullable String stylesheet = applicationStylesheet();
            assertNotNull(stylesheet);
            scene.getStylesheets().add(stylesheet);
            parent.applyCss();
            parent.layout();

            Color primary = Color.web("#0a2c7e");
            assertEquals(primary, action.getBackground().getFills().getFirst().getFill());
            assertEquals(Color.WHITE, action.getTextFill());
            assertEquals(Color.web("#f4eedb"), secondary.getBackground().getFills().getFirst().getFill());
            assertEquals(primary, secondary.getTextFill());
            assertEquals(Color.web("#d33f49"), destructive.getBackground().getFills().getFirst().getFill());
            assertEquals(primary, assertInstanceOf(Rectangle.class, progress.lookup(".bar1")).getFill());

            progress.setProgress(-1);
            selector.pseudoClassStateChanged(PseudoClass.getPseudoClass("focus-within"), true);
            parent.applyCss();
            assertEquals(primary, assertInstanceOf(Rectangle.class, progress.lookup(".bar2")).getFill());
            assertEquals(primary, selector.getBorder().getStrokes().getFirst().getTopStroke());
            return null;
        });
    }

    /// Verifies the daily automatic metadata update boundary.
    @Test
    public void schedulesDailyMetadataUpdates() {
        Instant now = Instant.parse("2026-07-14T06:00:00Z");

        assertTrue(MainWindow.metadataUpdateDue(null, now));
        assertFalse(MainWindow.metadataUpdateDue(now.minus(Duration.ofHours(23)), now));
        assertTrue(MainWindow.metadataUpdateDue(now.minus(Duration.ofHours(24)), now));
        assertFalse(MainWindow.metadataUpdateDue(now.plus(Duration.ofHours(1)), now));
    }

    /// Verifies the one-hour startup application update check boundary.
    @Test
    public void schedulesHourlyStartupApplicationUpdateChecks() {
        Instant now = Instant.parse("2026-07-16T06:00:00Z");

        assertTrue(MainWindow.applicationUpdateCheckDue(null, now));
        assertFalse(MainWindow.applicationUpdateCheckDue(now.minus(Duration.ofHours(1)).plusNanos(1), now));
        assertTrue(MainWindow.applicationUpdateCheckDue(now.minus(Duration.ofHours(1)), now));
        assertTrue(MainWindow.applicationUpdateCheckDue(now.minus(Duration.ofHours(2)), now));
        assertFalse(MainWindow.applicationUpdateCheckDue(now.plus(Duration.ofHours(1)), now));
    }

    /// Keeps application update controls outside the scene when disabled without hiding metadata updates.
    ///
    /// @param enabled whether application update entry points are enabled in the fixture build.
    /// @param directory local manifest directory.
    /// @throws Exception when JavaFX execution fails.
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    public void gatesApplicationUpdateSettings(boolean enabled, @TempDir Path directory) throws Exception {
        runOnJavaFxThread(() -> {
            SettingsDialog settings = new SettingsDialog(Locale.ENGLISH,
                    new BuildInfo("1.0.0", enabled), UpdateSource.of(directory.resolve("update.json")),
                    true, UpdateChannel.STABLE, new SimpleBooleanProperty());
            Scene scene = new Scene((Parent) settings.root());
            assertEquals(enabled, settings.applicationUpdateButton().getScene() == scene);
            assertSame(scene, settings.metadataUpdateButton().getScene());
            assertFalse(settings.metadataUpdateButton().isDisabled());
            settings.metadataUpdateStarted();
            settings.metadataUpdateFinished(true, "Metadata updated");
            assertFalse(settings.metadataUpdateButton().isDisabled());
            assertEquals(enabled, settings.applicationUpdateButton().getScene() == scene);
            return null;
        });
    }

    /// Prevents settings operations from replacing an active preparation task and restores controls on completion.
    ///
    /// @param successful whether the controlled preparation task succeeds.
    /// @param directory isolated application directory.
    /// @throws Exception when fixture setup, reflection, or JavaFX execution fails.
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    public void blocksSettingsDuringPreparation(boolean successful, @TempDir Path directory) throws Exception {
        CountDownLatch release = new CountDownLatch(1);
        CompletableFuture<Boolean> finished = new CompletableFuture<>();
        MainWindow window = runOnJavaFxThread(() -> new MainWindow(testServices(directory)));
        SettingsDialog settings = runOnJavaFxThread(() -> {
            SettingsDialog result = new SettingsDialog(Locale.ENGLISH, new BuildInfo("1.0.0", true),
                    UpdateSource.of(directory.resolve("update.json")), true, UpdateChannel.STABLE, windowBusy(window));
            new Scene((Parent) result.root());
            return result;
        });
        try {
            runOnJavaFxThread(() -> {
                Task<Boolean> task = new Task<>() {
                    /// Waits without touching an installer or disk device.
                    @Override
                    protected Boolean call() throws Exception {
                        if (!release.await(FX_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                            throw new IOException("Fixture timed out.");
                        }
                        if (!successful) {
                            throw new IOException("Preparation failed.");
                        }
                        return true;
                    }
                };
                var start = MainWindow.class.getDeclaredMethod("startBackgroundTask", Task.class, Consumer.class, Consumer.class);
                start.setAccessible(true);
                start.invoke(window, task, (Consumer<Boolean>) finished::complete,
                        (Consumer<@Nullable Throwable>) _ -> finished.complete(false));
                Object worker = windowField(window, "currentBackgroundThread");
                settings.applicationUpdateFinished(true, "Update available");
                assertTrue(settings.applicationUpdateButton().isDisabled());
                assertTrue(settings.metadataUpdateButton().isDisabled());
                for (String name : List.of("checkApplicationUpdate", "updateRepository")) {
                    var action = MainWindow.class.getDeclaredMethod(name, SettingsDialog.class);
                    action.setAccessible(true);
                    action.invoke(window, settings);
                    assertSame(worker, windowField(window, "currentBackgroundThread"));
                    assertTrue(windowBusy(window).get());
                }
                return null;
            });
            release.countDown();
            assertEquals(successful, finished.get(FX_TIMEOUT_SECONDS, TimeUnit.SECONDS));
            runOnJavaFxThread(() -> {
                assertFalse(windowBusy(window).get());
                assertFalse(settings.applicationUpdateButton().isDisabled());
                assertFalse(settings.metadataUpdateButton().isDisabled());
                assertNull(windowField(window, "currentBackgroundThread"));
                return null;
            });
        } finally {
            release.countDown();
            runOnJavaFxThread(() -> {
                settings.root().disableProperty().unbind();
                window.shutdown();
                return null;
            });
        }
    }

    /// Keeps startup and timer callbacks inactive even with saved opt-in and a configured update source.
    ///
    /// @param directory isolated application directory.
    /// @throws Exception when preferences or JavaFX execution fail.
    @Test
    @ResourceLock(SYSTEM_PROPERTIES)
    public void disablesApplicationUpdateScheduling(@TempDir Path directory) throws Exception {
        Assumptions.assumeFalse(BuildInfo.current().applicationUpdatesEnabled());
        AppServices services = testServices(directory);
        GuiPreferences preferences = new GuiPreferences(services.directories());
        preferences.writeStartupSafetyWarningAccepted();
        preferences.writeSettings(Locale.ENGLISH, true, UpdateChannel.STABLE);
        Path manifest = directory.resolve("update.json");
        Files.writeString(manifest, "{\"schemaVersion\":1,\"releases\":[]}");
        @Nullable String original = System.getProperty(UpdateChecker.SOURCE_PROPERTY);
        System.setProperty(UpdateChecker.SOURCE_PROPERTY, manifest.toString());
        try {
            runOnJavaFxThread(() -> {
                Platform.setImplicitExit(false);
                MainWindow window = new MainWindow(services);
                Stage owner = new Stage();
                try {
                    owner.setOpacity(0);
                    owner.setScene(new Scene(window.root()));
                    owner.show();
                    window.showStartupActions();
                    Timeline timer = assertInstanceOf(Timeline.class, windowField(window, "applicationUpdateTimer"));
                    assertEquals(Animation.Status.STOPPED, timer.getStatus());
                    timer.getKeyFrames().getFirst().getOnFinished().handle(new ActionEvent());
                    window.showStartupActions();
                    assertEquals(Animation.Status.STOPPED, timer.getStatus());
                    assertFalse(windowBusy(window).get());
                    assertNull(windowField(window, "currentBackgroundThread"));
                    assertNull(windowField(window, "updatePackageManager"));
                    assertNull(preferences.readApplicationUpdateCheckedAt(UpdateChannel.STABLE));
                    assertTrue(preferences.readAutomaticUpdateChecksEnabled());
                } finally {
                    window.shutdown();
                    owner.hide();
                }
                return null;
            });
        } finally {
            if (original == null) {
                System.clearProperty(UpdateChecker.SOURCE_PROPERTY);
            } else {
                System.setProperty(UpdateChecker.SOURCE_PROPERTY, original);
            }
        }
    }

    /// Exercises timer wiring, preference changes, workflow exclusion, silent failures, and shutdown.
    ///
    /// @param directory isolated application directory.
    /// @throws Exception when fixture setup or JavaFX execution fails.
    @Test
    public void checksUpdatesPeriodicallyWithoutOverlappingWork(@TempDir Path directory) throws Exception {
        Assumptions.assumeTrue(BuildInfo.current().applicationUpdatesEnabled());
        AppServices services = testServices(directory);
        GuiPreferences preferences = new GuiPreferences(services.directories());
        preferences.writeStartupSafetyWarningAccepted();
        preferences.writeSettings(Locale.ENGLISH, true, UpdateChannel.STABLE);
        Instant previousCheck = Instant.now().minusSeconds(60);
        preferences.writeApplicationUpdateCheckedAt(UpdateChannel.STABLE, previousCheck);
        Path manifest = services.directories().configDirectory().resolve("update-manifest.json");
        Files.writeString(manifest, "{\"schemaVersion\":1,\"releases\":[]}");
        MainWindow window = runOnJavaFxThread(() -> {
            Platform.setImplicitExit(false);
            MainWindow result = new MainWindow(services);
            Stage owner = new Stage();
            owner.setOpacity(0);
            owner.setScene(new Scene(result.root()));
            owner.show();
            result.showStartupActions();
            return result;
        });
        try {
            Thread worker = runOnJavaFxThread(() -> {
                Timeline timer = assertInstanceOf(Timeline.class, windowField(window, "applicationUpdateTimer"));
                assertEquals(Animation.Status.RUNNING, timer.getStatus());
                assertEquals(Animation.INDEFINITE, timer.getCycleCount());
                assertEquals(javafx.util.Duration.hours(4), timer.getKeyFrames().getFirst().getTime());
                assertFalse(windowBusy(window).get());
                window.showStartupActions();
                assertEquals(previousCheck, preferences.readApplicationUpdateCheckedAt(UpdateChannel.STABLE));

                preferences.writeSettings(Locale.ENGLISH, false, UpdateChannel.STABLE);
                timer.getKeyFrames().getFirst().getOnFinished().handle(new ActionEvent());
                assertFalse(windowBusy(window).get());
                preferences.writeSettings(Locale.ENGLISH, true, UpdateChannel.NIGHTLY);

                Stage dialog = new Stage();
                dialog.initOwner(window.root().getScene().getWindow());
                dialog.setOpacity(0);
                dialog.show();
                try {
                    timer.getKeyFrames().getFirst().getOnFinished().handle(new ActionEvent());
                    assertFalse(windowBusy(window).get());
                } finally {
                    dialog.hide();
                }

                timer.getKeyFrames().getFirst().getOnFinished().handle(new ActionEvent());
                assertTrue(windowBusy(window).get());
                Thread first = assertInstanceOf(Thread.class, windowField(window, "currentBackgroundThread"));
                timer.getKeyFrames().getFirst().getOnFinished().handle(new ActionEvent());
                assertSame(first, windowField(window, "currentBackgroundThread"));
                return first;
            });
            assertTrue(worker.join(Duration.ofSeconds(FX_TIMEOUT_SECONDS)));

            Thread failingWorker = runOnJavaFxThread(() -> {
                assertFalse(windowBusy(window).get());
                assertNotNull(preferences.readApplicationUpdateCheckedAt(UpdateChannel.NIGHTLY));
                assertEquals(previousCheck, preferences.readApplicationUpdateCheckedAt(UpdateChannel.STABLE));
                Files.writeString(manifest, "invalid JSON");
                Timeline timer = assertInstanceOf(Timeline.class, windowField(window, "applicationUpdateTimer"));
                timer.getKeyFrames().getFirst().getOnFinished().handle(new ActionEvent());
                return assertInstanceOf(Thread.class, windowField(window, "currentBackgroundThread"));
            });
            assertTrue(failingWorker.join(Duration.ofSeconds(FX_TIMEOUT_SECONDS)));
            runOnJavaFxThread(() -> {
                assertFalse(windowBusy(window).get());
                assertEquals(1, javafx.stage.Window.getWindows().size());
                Timeline timer = assertInstanceOf(Timeline.class, windowField(window, "applicationUpdateTimer"));
                assertEquals(Animation.Status.RUNNING, timer.getStatus());
                assertTrue(window.requestClose(() -> {}));
                assertEquals(Animation.Status.STOPPED, timer.getStatus());
                timer.getKeyFrames().getFirst().getOnFinished().handle(new ActionEvent());
                window.showStartupActions();
                assertFalse(windowBusy(window).get());
                assertEquals(Animation.Status.STOPPED, timer.getStatus());
                return null;
            });
        } finally {
            runOnJavaFxThread(() -> {
                window.shutdown();
                window.root().getScene().getWindow().hide();
                return null;
            });
        }
    }

    /// Reads the shared background-operation state on the JavaFX thread.
    ///
    /// @param window inspected main window.
    /// @return observable busy state.
    /// @throws ReflectiveOperationException when the field is unavailable.
    private static ReadOnlyBooleanProperty windowBusy(MainWindow window) throws ReflectiveOperationException {
        return assertInstanceOf(ReadOnlyBooleanProperty.class, windowField(window, "busy"));
    }

    /// Reads lifecycle state without exposing mutable test hooks in the window API.
    ///
    /// @param window window inspected on the JavaFX thread.
    /// @param name declared field name.
    /// @return current field value, possibly null.
    /// @throws ReflectiveOperationException when the field is unavailable.
    private static @Nullable Object windowField(MainWindow window, String name) throws ReflectiveOperationException {
        var field = MainWindow.class.getDeclaredField(name);
        field.setAccessible(true);
        return field.get(window);
    }

    /// Sets lifecycle state without exposing mutable test hooks in the window API.
    ///
    /// @param window window updated on the JavaFX thread.
    /// @param name declared field name.
    /// @param value new field value.
    /// @throws ReflectiveOperationException when the field is unavailable.
    private static void setWindowField(MainWindow window, String name, Object value)
            throws ReflectiveOperationException {
        var field = MainWindow.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(window, value);
    }

    /// Verifies flash progress rows are known before backend progress events arrive.
    @Test
    public void createsInitialFlashProgressStages() {
        ImageEntry ddImage = image(
                "dd-test",
                "DD image for Test Board",
                "generic",
                "dd-v1",
                Map.of("disk", "dd.raw"));
        ImageEntry fastbootImage = image(
                "fastboot-test",
                "Fastboot image for Test Board",
                "generic",
                "fastboot-v1",
                Map.of("root", "root.ext4"));
        BlockDevice block = blockDevice("target", Path.of("target.raw"));
        FastbootDevice fastboot = new FastbootDevice("serial", "serial", "fastboot");

        assertEquals(
                List.of("download", "materialize", "prepare", "flash", "verify"),
                MainWindow.initialPhaseProgressStages(ddImage, FlashTarget.blockDevice(block)));
        assertEquals(
                List.of("prepare", "flash", "verify"),
                MainWindow.initialPhaseProgressStages(null, FlashTarget.blockDevice(block)));
        assertEquals(
                List.of("download", "materialize", "fastboot"),
                MainWindow.initialPhaseProgressStages(fastbootImage, FlashTarget.fastbootDevice(fastboot)));
    }

    /// Navigating backward preserves both choices, but a different source invalidates the destination.
    @Test
    public void reviewsOnlyExplicitlySelectedDevices(@TempDir Path directory) throws Exception {
        runOnJavaFxThread(() -> {
            MainWindow window = new MainWindow(testServices(directory));
            try {
                window.showHomeCatalog(new MainWindow.CatalogLoadResult(manyImages(), Map.of()));
                var images = (ListView<?>) windowField(window, "catalogList");
                images.getSelectionModel().selectFirst();
                var devices = MainWindow.class.getDeclaredMethod("showStorageDevices", List.class);
                Scene scene = new Scene(window.root(), 840, 560);
                scene.getStylesheets().add(applicationStylesheet());
                window.root().applyCss();
                devices.setAccessible(true);
                devices.invoke(window, List.of(blockDevice("example", directory.resolve("target.raw"))));
                var next = (Button) windowField(window, "storageButton");
                var review = (Button) windowField(window, "reviewButton");
                var flash = (Button) windowField(window, "flashButton");
                next.fire();
                assertTrue(((Node) windowField(window, "targetPage")).isVisible());
                Node targetBody = (Node) windowField(window, "targetBody");
                boolean reducedMotion = Platform.getPreferences().isReducedMotion();
                assertEquals(reducedMotion ? 0 : 8, targetBody.getTranslateX());
                assertTrue(review.isDisabled());
                window.root().applyCss();
                window.root().layout();
                var choice = (RadioButton) window.root().lookup(".target-choice");
                assertTrue(choice.getAccessibleText().contains(Messages.get("gui.target.pending")));
                Node surface = (Node) windowField(window, "deviceSurface");
                assertNull(surface.lookup(".selection-search"));
                assertTrue(choice.getLayoutBounds().getHeight() < scene.getHeight() / 3);
                assertFalse(choice.isSelected());
                choice.fire();
                assertFalse(review.isDisabled());
                var actionBounds = review.localToScene(review.getLayoutBounds());
                review.fire();
                assertEquals(0, targetBody.getTranslateX());
                assertEquals(1, targetBody.getOpacity());
                window.root().applyCss();
                window.root().layout();
                assertTrue(((Node) windowField(window, "reviewPage")).isVisible());
                assertNotNull(window.root().lookup(".confirmation-warning"));
                var flashBounds = flash.localToScene(flash.getLayoutBounds());
                assertEquals(actionBounds.getMaxY(), flashBounds.getMaxY(), 1);
                assertEquals(actionBounds.getMaxX(), flashBounds.getMaxX(), 1);
                assertTrue(flash.isDisabled());
                var checked = (CheckBox) windowField(window, "targetConfirmed");
                checked.fire();
                assertFalse(flash.isDisabled());
                var steps = (List<?>) windowField(window, "stepButtons");
                Node reviewPage = (Node) windowField(window, "reviewPage");
                Button backToTarget = (Button) reviewPage.lookup(".header-button");
                assertEquals(Messages.get("gui.wizard.back"), backToTarget.getText());
                backToTarget.fire();
                assertEquals(reducedMotion ? 0 : -8, targetBody.getTranslateX());
                assertSame(choice, window.root().lookup(".target-choice"));
                assertTrue(choice.isSelected());
                review.fire();
                assertFalse(checked.isSelected());
                assertTrue(flash.isDisabled());
                ((Button) steps.get(1)).fire();
                devices.invoke(window, List.of(blockDevice("a", directory.resolve("a.raw")),
                        blockDevice("b", directory.resolve("b.raw"))));
                ((RadioButton) surface.lookup(".target-choice")).fire();
                TextField search = (TextField) surface.lookup(".selection-search");
                search.setText("missing-device");
                assertTrue(review.isDisabled());
                search.clear();
                assertTrue(review.isDisabled());
                Button backToImage = (Button) review.getParent().lookup(".header-button");
                assertEquals(Messages.get("gui.wizard.back"), backToImage.getText());
                backToImage.fire();
                assertEquals(0, images.getSelectionModel().getSelectedIndex());
                images.getSelectionModel().select(1);
                assertTrue(review.isDisabled());
                assertNull(window.root().lookup(".target-choice"));
            } finally {
                window.shutdown();
            }
            return null;
        });
    }

    /// A raw file must fit before the user can advance, even if a blocked choice is selected programmatically.
    ///
    /// @param bytes image length relative to the 1024-byte simulated target.
    /// @param directory isolated application state directory.
    /// @throws Exception when the test cannot create the image or complete the scan.
    @ParameterizedTest
    @ValueSource(ints = {1024, 1025})
    public void checksRawImageCapacity(int bytes, @TempDir Path directory) throws Exception {
        Path image = Files.write(directory.resolve("source.img"), new byte[bytes]);
        BlockDevice device = blockDevice("simulated", directory.resolve("target.raw"));
        var base = testServices(directory);
        var services = new AppServices(base.directories(), base.repository(), base.images(),
                () -> List.of(device), base.fastboot(), base.flash());
        MainWindow window = runOnJavaFxThread(() -> new MainWindow(services));
        CountDownLatch scanned = new CountDownLatch(1);
        try {
            runOnJavaFxThread(() -> {
                new Scene(window.root(), 840, 560);
                var select = MainWindow.class.getDeclaredMethod("selectRawLocalImage", Path.class);
                select.setAccessible(true);
                select.invoke(window, image);
                windowBusy(window).addListener((_, _, busy) -> {
                    if (!busy) scanned.countDown();
                });
                ((Button) windowField(window, "storageButton")).fire();
                return null;
            });
            assertTrue(scanned.await(FX_TIMEOUT_SECONDS, TimeUnit.SECONDS));
            runOnJavaFxThread(() -> {
                Node surface = (Node) windowField(window, "deviceSurface");
                var choice = assertInstanceOf(RadioButton.class, surface.lookup(".target-choice"));
                boolean tooSmall = bytes > device.sizeBytes();
                assertEquals(tooSmall, choice.isDisabled());
                assertEquals(tooSmall, choice.getAccessibleText().contains(Messages.get("gui.target.tooSmall")));
                choice.setSelected(true);
                assertEquals(tooSmall, ((Button) windowField(window, "reviewButton")).isDisabled());
                return null;
            });
        } finally {
            runOnJavaFxThread(() -> {
                window.shutdown();
                return null;
            });
        }
    }

    /// Scanning and scrolling the results never move the forward action away from its image-page position.
    @ParameterizedTest
    @ValueSource(ints = {0, 1, 32})
    public void keepsNextFixedDuringDeviceScan(int count, @TempDir Path directory) throws Exception {
        var base = testServices(directory);
        var devices = java.util.stream.IntStream.range(0, count)
                .mapToObj(i -> blockDevice("device-" + i, directory.resolve(i + ".raw"))).toList();
        var services = new AppServices(base.directories(), base.repository(), base.images(),
                () -> devices, base.fastboot(), base.flash());
        MainWindow window = runOnJavaFxThread(() -> new MainWindow(services));
        CountDownLatch finished = new CountDownLatch(1);
        try {
            var expected = runOnJavaFxThread(() -> {
                Scene scene = new Scene(window.root(), 840, 560);
                scene.getStylesheets().add(applicationStylesheet());
                window.showHomeCatalog(new MainWindow.CatalogLoadResult(manyImages(), Map.of()));
                ((ListView<?>) windowField(window, "catalogList")).getSelectionModel().selectFirst();
                window.root().applyCss();
                window.root().layout();
                Button next = (Button) windowField(window, "storageButton");
                var bounds = next.localToScene(next.getLayoutBounds());
                windowBusy(window).addListener((_, _, busy) -> {
                    if (!busy) finished.countDown();
                });
                next.fire();
                window.root().applyCss();
                window.root().layout();
                var spinner = assertInstanceOf(javafx.scene.control.ProgressIndicator.class,
                        window.root().lookup(".device-scroll .progress-indicator"));
                assertTrue(spinner.isIndeterminate());
                assertFalse(spinner.isDisabled());
                Button review = (Button) windowField(window, "reviewButton");
                assertEquals(bounds, review.localToScene(review.getLayoutBounds()));
                assertTrue(review.isDisabled());
                assertTrue(review.getParent().lookup(".header-button").isDisabled());
                return bounds;
            });
            assertTrue(finished.await(FX_TIMEOUT_SECONDS, TimeUnit.SECONDS));
            runOnJavaFxThread(() -> {
                window.root().applyCss();
                window.root().layout();
                var scroll = (javafx.scene.control.ScrollPane) window.root().lookup(".device-scroll");
                assertNull(scroll.lookup(".progress-indicator"));
                assertEquals(count, scroll.getContent().lookupAll(".target-choice").size());
                if (count == 32) {
                    assertTrue(scroll.getContent().getLayoutBounds().getHeight() > scroll.getViewportBounds().getHeight());
                    scroll.setVvalue(scroll.getVmax());
                    window.root().layout();
                }
                Button review = (Button) windowField(window, "reviewButton");
                assertEquals(expected, review.localToScene(review.getLayoutBounds()));
                assertTrue(review.isDisabled());
                return null;
            });
        } finally {
            runOnJavaFxThread(() -> {
                window.shutdown();
                return null;
            });
        }
    }

    /// Widening the sidebar gives a long image name more space without obscuring the catalog.
    @ParameterizedTest
    @ValueSource(ints = {840, 1180})
    public void resizesWizardSummary(int width, @TempDir Path directory) throws Exception {
        runOnJavaFxThread(() -> {
            MainWindow window = new MainWindow(testServices(directory));
            try {
                ImageEntry entry = image("bianbu", "Official Bianbu Desktop Image for Test Board",
                        "generic", "dd-v1", Map.of("disk", "disk.img"));
                window.showHomeCatalog(new MainWindow.CatalogLoadResult(List.of(entry), Map.of()));
                Scene scene = new Scene(window.root(), width, 650);
                scene.getStylesheets().add(applicationStylesheet());
                ((ListView<?>) windowField(window, "catalogList")).getSelectionModel().selectFirst();
                window.root().applyCss();
                window.root().layout();
                SplitPane split = (SplitPane) window.root().lookup(".workflow");
                Node rail = split.getItems().getFirst();
                Label summary = (Label) windowField(window, "osValue");
                split.setDividerPosition(0, 0);
                window.root().layout();
                double narrow = summary.getWidth();
                assertTrue(narrow < summary.prefWidth(-1));
                split.setDividerPosition(0, 1);
                window.root().layout();
                assertTrue(summary.getWidth() > narrow + 30);
                assertTrue(summary.localToScene(summary.getLayoutBounds()).getMaxX()
                        <= rail.localToScene(rail.getLayoutBounds()).getMaxX());
                assertTrue(split.getItems().getLast().getLayoutBounds().getWidth() >= 540);
                assertTrue(split.localToScene(split.getLayoutBounds()).getMaxX() <= width);
            } finally {
                window.shutdown();
            }
            return null;
        });
    }

    /// Keeps a single-line footer stable across progress changes, scrolling, and flash-view transitions.
    ///
    /// @param width available window width.
    /// @param directory isolated application directory.
    /// @throws Exception when JavaFX execution or reflection fails.
    @ParameterizedTest
    @ValueSource(ints = {840, 1180, 1440})
    public void separatesProgressFromLongStatus(int width, @TempDir Path directory) throws Exception {
        runOnJavaFxThread(() -> {
            MainWindow window = new MainWindow(testServices(directory));
            try {
                window.showHomeCatalog(new MainWindow.CatalogLoadResult(manyImages(), Map.of()));
                Scene scene = new Scene(window.root(), width, width == 840 ? 560 : 700);
                scene.getStylesheets().add(applicationStylesheet());
                Label status = assertInstanceOf(Label.class, windowField(window, "statusLabel"));
                MFXProgressBar progress = assertInstanceOf(MFXProgressBar.class, windowField(window, "progressBar"));
                Node settings = assertInstanceOf(Node.class, windowField(window, "settingsButton"));
                window.root().applyCss();
                window.root().layout();
                Node header = window.root().lookup(".app-header");
                Node footer = window.root().lookup(".app-status-bar");
                Node flash = assertInstanceOf(Node.class, windowField(window, "flashButton"));
                Node cancel = assertInstanceOf(Node.class, windowField(window, "cancelFlashButton"));
                Node workflow = window.root().lookup(".workflow-scroll-pane");
                double headerHeight = header.getLayoutBounds().getHeight();
                double statusY = status.localToScene(status.getLayoutBounds()).getMinY();
                var workflowBounds = workflow.localToScene(workflow.getLayoutBounds());
                assertTrue(headerHeight <= 130);
                assertEquals(32, footer.getLayoutBounds().getHeight(), 0.5);
                assertEquals(scene.getHeight(), footer.localToScene(footer.getLayoutBounds()).getMaxY(), 0.5);
                assertNull(flash.getParent());
                assertFalse(cancel.getParent().getParent().isVisible());
                assertAbove(header, workflow);
                assertAbove(workflow, footer);
                Node catalog = window.root().lookup(".catalog-surface");
                Node rail = window.root().lookup(".wizard-rail");
                assertTrue(rail.localToScene(rail.getLayoutBounds()).getMaxX()
                        < catalog.localToScene(catalog.getLayoutBounds()).getMinX());
                assertAbove(catalog, footer);
                var local = (Button) windowField(window, "localImageButton");
                var download = (Button) windowField(window, "downloadOsButton");
                var next = (Button) windowField(window, "storageButton");
                assertAbove(catalog, local);
                assertTrue(next.isDisabled());
                double nextX = next.localToScene(next.getLayoutBounds()).getMinX();
                var list = (ListView<?>) windowField(window, "catalogList");
                list.getSelectionModel().selectFirst();
                assertFalse(next.isDisabled());
                assertTrue(download.isManaged());
                window.root().layout();
                var downloadBounds = download.localToScene(download.getLayoutBounds());
                assertEquals(nextX, next.localToScene(next.getLayoutBounds()).getMinX(), 0.5);
                assertEquals(8, nextX - downloadBounds.getMaxX(), 0.5);
                assertTrue(local.localToScene(local.getLayoutBounds()).getMaxX() < downloadBounds.getMinX());
                assertTrue(((Node) windowField(window, "imagePage")).isVisible());
                assertFalse(((Node) windowField(window, "targetPage")).isVisible());
                list.getSelectionModel().clearSelection();
                assertFalse(download.isManaged());

                String detail = "Writing https://example.invalid/" + "long-image-directory/".repeat(20) + "root.img";
                status.setText(detail);
                progress.setVisible(true);
                progress.setProgress(0.5);
                window.root().layout();
                assertEquals(statusY, status.localToScene(status.getLayoutBounds()).getMinY(), 0.5);
                var statusBounds = status.localToScene(status.getLayoutBounds());
                var progressBounds = progress.localToScene(progress.getLayoutBounds());
                assertEquals(statusBounds.getCenterY(), progressBounds.getCenterY(), 0.5);
                assertTrue(statusBounds.getMaxX() < progressBounds.getMinX());
                var scrollPane = assertInstanceOf(javafx.scene.control.ScrollPane.class, workflow);
                scrollPane.setVvalue(1);
                window.root().layout();
                assertEquals(statusY, status.localToScene(status.getLayoutBounds()).getMinY(), 0.5);
                scrollPane.setVvalue(0);
                var flashing = MainWindow.class.getDeclaredField("flashInProgress");
                flashing.setAccessible(true);
                var refresh = MainWindow.class.getDeclaredMethod("refreshState");
                refresh.setAccessible(true);
                flashing.setBoolean(window, true);
                refresh.invoke(window);
                assertFalse(((Node) windowField(window, "imagePage")).isVisible());
                assertTrue(cancel.getParent().getParent().isVisible());

                var update = MainWindow.class.getDeclaredMethod("updatePhaseProgress", long.class, ProgressEvent.class);
                update.setAccessible(true);
                long generation = (Long) windowField(window, "phaseProgressGeneration");
                update.invoke(window, generation, new ProgressEvent("flash", detail, 50L, 100L));
                window.root().applyCss();
                window.root().layout();
                assertEquals(headerHeight, header.getLayoutBounds().getHeight(), 0.5);
                assertEquals(180, progress.getWidth(), 0.5);
                assertEquals(detail, status.getTooltip().getText());
                assertEquals(workflowBounds, workflow.localToScene(workflow.getLayoutBounds()));

                Label message = assertInstanceOf(Label.class, window.root().lookup(".phase-progress-message"));
                Node bar = window.root().lookup(".phase-progress-bar");
                Label percent = assertInstanceOf(Label.class,
                        window.root().lookup(".phase-progress-row .phase-progress-percent"));
                assertEquals("50%", percent.getText());
                assertAbove(bar, message);
                assertEquals(status.localToScene(status.getLayoutBounds()).getCenterY(),
                        progress.localToScene(progress.getLayoutBounds()).getCenterY(), 0.5);
                assertAbove(settings, status);
                assertTrue(message.getHeight() > percent.getHeight());
                assertTrue(message.getWidth() <= message.getParent().getLayoutBounds().getWidth());
                double barWidth = bar.getLayoutBounds().getWidth();

                update.invoke(window, generation, new ProgressEvent("flash", "Complete", 100L, 100L));
                window.root().layout();
                assertEquals("100%", percent.getText());
                assertEquals(barWidth, bar.getLayoutBounds().getWidth(), 0.5);
                progress.setProgress(-1);
                Label activityPercent = assertInstanceOf(Label.class, progress.getParent().lookup(".phase-progress-percent"));
                assertEquals("", activityPercent.getText());
                progress.setVisible(false);
                status.setText("Ready");
                flashing.setBoolean(window, false);
                refresh.invoke(window);
                window.root().layout();
                assertTrue(progress.getParent().isManaged());
                assertEquals(headerHeight, header.getLayoutBounds().getHeight(), 0.5);
                assertEquals(statusY, status.localToScene(status.getLayoutBounds()).getMinY(), 0.5);
                assertEquals(workflowBounds, workflow.localToScene(workflow.getLayoutBounds()));
            } finally {
                window.shutdown();
            }
            return null;
        });
    }

    /// Keeps update progress separate from wrapping results and hides it on both success and failure.
    ///
    /// @param applicationUpdate whether to exercise the application rather than metadata update.
    /// @param directory local manifest directory.
    /// @throws Exception when JavaFX execution fails.
    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    public void separatesSettingsProgressAndResults(boolean applicationUpdate, @TempDir Path directory) throws Exception {
        runOnJavaFxThread(() -> {
            SettingsDialog settings = new SettingsDialog(Locale.ENGLISH,
                    new BuildInfo("1.0.0", true), UpdateSource.of(directory.resolve("update.json")),
                    true, UpdateChannel.STABLE, new SimpleBooleanProperty());
            VBox root = assertInstanceOf(VBox.class, settings.root());
            Label footer = new Label("Save settings");
            VBox surface = new VBox(root, footer);
            Scene scene = new Scene(surface, 560, 1000);
            scene.getStylesheets().add(applicationStylesheet());
            Node button = applicationUpdate ? settings.applicationUpdateButton() : settings.metadataUpdateButton();
            Parent section = button.getParent().getParent();
            surface.applyCss();
            surface.layout();
            double footerY = footer.localToScene(footer.getLayoutBounds()).getMinY();
            if (applicationUpdate) {
                settings.applicationUpdateStarted();
            } else {
                settings.metadataUpdateStarted();
            }
            surface.applyCss();
            surface.layout();
            assertEquals(footerY, footer.localToScene(footer.getLayoutBounds()).getMinY(), 0.5);
            MFXProgressBar progress = assertInstanceOf(MFXProgressBar.class, section.lookup(".mfx-progress-bar"));
            Label status = assertInstanceOf(Label.class, section.lookup(".settings-update-status"));
            assertTrue(progress.isVisible());
            assertTrue(progress.isManaged());
            assertEquals(100, progress.getWidth(), 0.5);
            assertEquals(-1, progress.getProgress());
            assertAbove(button, status);
            assertAbove(progress, status);
            assertEquals(button.localToScene(button.getLayoutBounds()).getCenterY(),
                    progress.localToScene(progress.getLayoutBounds()).getCenterY(), 0.5);
            assertTrue(button.localToScene(button.getLayoutBounds()).getMaxX()
                    < progress.localToScene(progress.getLayoutBounds()).getMinX());

            String failure = "Failed to update https://example.invalid/" + "long-repository-name/".repeat(30);
            if (applicationUpdate) {
                settings.applicationUpdateFailed(failure);
            } else {
                settings.metadataUpdateFinished(false, failure);
            }
            surface.layout();
            assertFalse(progress.isVisible());
            assertTrue(progress.isManaged());
            assertFalse(status.isVisible());
            assertFalse(status.isManaged());
            Label error = assertInstanceOf(Label.class, section.lookup(".settings-update-error"));
            assertEquals(failure, error.getText());
            assertTrue(error.isVisible());
            assertTrue(error.getHeight() >= error.prefHeight(error.getWidth()) - 0.5);
            assertAbove(error, footer);
            if (applicationUpdate) {
                settings.applicationUpdateStarted();
                settings.applicationUpdateFinished(false, "Up to date");
            } else {
                settings.metadataUpdateStarted();
                settings.metadataUpdateFinished(true, "Metadata updated");
            }
            assertFalse(progress.isVisible());
            assertTrue(status.isVisible());
            assertFalse(error.isVisible());
            assertFalse(error.isManaged());
            assertEquals("", error.getText());
            assertFalse(status.getStyleClass().contains("settings-update-error"));
            assertFalse(button.isDisabled());
            surface.layout();
            assertEquals(footerY, footer.localToScene(footer.getLayoutBounds()).getMinY(), 0.5);
            root.disableProperty().unbind();
            return null;
        });
    }

    /// Checks the settings form inside its actual dialog shell in both supported languages.
    ///
    /// @param languageTag GUI language tag.
    /// @param directory isolated update source directory.
    /// @throws Exception when JavaFX execution fails.
    @ParameterizedTest
    @ValueSource(strings = {"en", "zh-CN"})
    public void alignsCompactSettingsDialog(String languageTag, @TempDir Path directory) throws Exception {
        runOnJavaFxThread(() -> {
            Locale original = Messages.locale();
            Messages.setLocale(Locale.forLanguageTag(languageTag));
            SettingsDialog settings = new SettingsDialog(Messages.locale(), new BuildInfo("1.0.0", false),
                    UpdateSource.of(directory.resolve("update.json")), true, UpdateChannel.STABLE,
                    new SimpleBooleanProperty());
            try {
                MFXButton cancel = new MFXButton(Messages.get("gui.dialog.cancel"));
                cancel.getStyleClass().addAll("dialog-button", "dialog-secondary-button");
                MFXButton save = new MFXButton(Messages.get("gui.settings.save"));
                save.getStyleClass().addAll("dialog-button", "dialog-primary-button");
                var dialog = MFXGenericDialogBuilder.build()
                        .setHeaderText(Messages.get("gui.settings.title"))
                        .setContent(settings.root())
                        .setShowClose(false).setShowMinimize(false).setShowAlwaysOnTop(false)
                        .addStyleClasses("material-dialog", "material-settings-dialog")
                        .addActions(cancel, save).get();
                Scene scene = new Scene(dialog);
                scene.getStylesheets().add(applicationStylesheet());
                dialog.applyCss();
                dialog.autosize();
                dialog.layout();
                Node language = dialog.lookup(".settings-language-selector");
                Node version = dialog.lookup(".settings-value");
                Node update = settings.metadataUpdateButton();
                double controlX = language.localToScene(language.getLayoutBounds()).getMinX();
                assertEquals(controlX, version.localToScene(version.getLayoutBounds()).getMinX(), 0.5);
                assertEquals(controlX, update.localToScene(update.getLayoutBounds()).getMinX(), 0.5);
                Node header = dialog.lookup(".header-label");
                assertTrue(language.localToScene(language.getLayoutBounds()).getMinY()
                        - header.localToScene(header.getLayoutBounds()).getMaxY() >= 12);
                assertTrue(dialog.getWidth() <= 500);
                assertTrue(dialog.getHeight() < 320);
                double initialHeight = dialog.getHeight();
                double initialWidth = dialog.getWidth();
                settings.metadataUpdateStarted();
                dialog.autosize();
                dialog.layout();
                assertEquals(initialHeight, dialog.getHeight(), 0.5);
                settings.metadataUpdateFinished(false,
                        "Repository update failed: https://example.invalid/" + "long-repository-path/".repeat(12));
                dialog.autosize();
                dialog.layout();
                Node error = dialog.lookup(".settings-update-error");
                assertAbove(error, save);
                assertAbove(error, cancel);
                assertEquals(initialWidth, dialog.getWidth(), 0.5);
            } finally {
                settings.root().disableProperty().unbind();
                Messages.setLocale(original);
            }
            return null;
        });
    }

    /// Verifies the paused and aggregate download status texts.
    @Test
    public void formatsDownloadStatusTexts() {
        Locale original = Locale.getDefault();
        try {
            Messages.setLocale(Locale.ENGLISH);
            long fiveMiB = 5L * 1024L * 1024L;
            long tenMiB = 10L * 1024L * 1024L;
            assertEquals(
                    "Download paused: 5.0 MiB downloaded, can resume from 50%",
                    MainWindow.downloadPausedMessage(fiveMiB, tenMiB));
            assertEquals(
                    "Download paused",
                    MainWindow.downloadPausedMessage(-1L, tenMiB));
            assertEquals(
                    "Downloading boot.img · file 2/3 · 5.0 MiB / 10.0 MiB · 1.0 MiB/s · 5s left",
                    MainWindow.downloadProgressMessage(
                            "Downloading boot.img", 2, 3, fiveMiB, tenMiB, 1024.0 * 1024.0));
            assertEquals(
                    "Downloading boot.img · 5.0 MiB / 10.0 MiB · 1.0 MiB/s · 5s left",
                    MainWindow.downloadProgressMessage(
                            "Downloading boot.img", 1, 1, fiveMiB, tenMiB, 1024.0 * 1024.0));
            assertEquals("1023 B", MainWindow.sizeLabel(1023L));
            assertEquals("1.5 KiB", MainWindow.sizeLabel(1536L));
            assertEquals("5s", MainWindow.etaText(5.2));
            assertEquals("1m 5s", MainWindow.etaText(65.0));
            assertEquals("1h 1m 5s", MainWindow.etaText(3665.0));
            assertEquals("11h 6m 39s", MainWindow.etaText(39_999.0));
        } finally {
            Messages.setLocale(original);
        }
    }

    /// Interrupting an active download switches the window into a resumable paused state.
    ///
    /// @param directory isolated application state directory.
    /// @throws Exception when the JavaFX action fails.
    @Test
    public void pausesDownloadAndOffersResume(@TempDir Path directory) throws Exception {
        MainWindow window = runOnJavaFxThread(() -> new MainWindow(testServices(directory)));
        Locale original = Locale.getDefault();
        CompletableFuture<Boolean> finished = new CompletableFuture<>();
        try {
            Messages.setLocale(Locale.ENGLISH);
            runOnJavaFxThread(() -> {
                windowBusy(window).addListener((_, _, busy) -> {
                    if (!busy) {
                        finished.complete(true);
                    }
                });
                setWindowField(window, "downloadInProgress", true);
                setWindowField(window, "downloadPauseRequested", true);
                setWindowField(window, "downloadCurrentBytes", 5L * 1024L * 1024L);
                setWindowField(window, "downloadTotalBytes", 10L * 1024L * 1024L);
                Task<Void> task = new Task<>() {
                    /// Fails with an interruption so the pause path handles it.
                    ///
                    /// @return never returns.
                    /// @throws InterruptedException always.
                    @Override
                    protected Void call() throws InterruptedException {
                        throw new InterruptedException("paused");
                    }
                };
                var start = MainWindow.class.getDeclaredMethod(
                        "startBackgroundTask", Task.class, Consumer.class, Consumer.class);
                start.setAccessible(true);
                start.invoke(window, task, (Consumer<Void>) _ -> { }, (Consumer<@Nullable Throwable>) _ -> { });
                return null;
            });
            assertTrue(finished.get(FX_TIMEOUT_SECONDS, TimeUnit.SECONDS));
            runOnJavaFxThread(() -> {
                assertEquals(true, windowField(window, "downloadPaused"));
                Button pause = assertInstanceOf(Button.class, windowField(window, "pauseDownloadButton"));
                assertTrue(pause.isVisible());
                assertEquals("Resume download", pause.getText());
                Label status = assertInstanceOf(Label.class, windowField(window, "statusLabel"));
                assertEquals("Download paused: 5.0 MiB downloaded, can resume from 50%", status.getText());
                return null;
            });
        } finally {
            Messages.setLocale(original);
            runOnJavaFxThread(() -> {
                window.shutdown();
                return null;
            });
        }
    }

    /// Shows the pause action while a download runs and the resume action while it is paused.
    ///
    /// @param directory isolated application state directory.
    /// @throws Exception when the JavaFX action fails.
    @Test
    public void showsPauseActionOnlyWhileDownloading(@TempDir Path directory) throws Exception {
        MainWindow window = runOnJavaFxThread(() -> new MainWindow(testServices(directory)));
        Locale original = Locale.getDefault();
        try {
            Messages.setLocale(Locale.ENGLISH);
            runOnJavaFxThread(() -> {
                Button pause = assertInstanceOf(Button.class, windowField(window, "pauseDownloadButton"));
                assertFalse(pause.isVisible());
                var refresh = MainWindow.class.getDeclaredMethod("refreshDownloadControls");
                refresh.setAccessible(true);
                setWindowField(window, "downloadInProgress", true);
                refresh.invoke(window);
                assertTrue(pause.isVisible());
                assertEquals("Pause download", pause.getText());
                setWindowField(window, "downloadInProgress", false);
                setWindowField(window, "downloadPaused", true);
                refresh.invoke(window);
                assertTrue(pause.isVisible());
                assertEquals("Resume download", pause.getText());
                return null;
            });
        } finally {
            Messages.setLocale(original);
            runOnJavaFxThread(() -> {
                window.shutdown();
                return null;
            });
        }
    }

    /// Byte sizes use ASCII digits regardless of the JVM format locale.
    @Test
    public void formatsByteSizesWithRootLocale() {
        Locale original = Locale.getDefault(Locale.Category.FORMAT);
        try {
            Locale.setDefault(Locale.Category.FORMAT, Locale.forLanguageTag("ar-EG"));
            assertEquals("1023 B", MainWindow.sizeLabel(1023L));
            assertEquals("1.5 KiB", MainWindow.sizeLabel(1536L));
        } finally {
            Locale.setDefault(Locale.Category.FORMAT, original);
        }
    }

    /// Finishing an unrelated background task keeps a paused download resumable.
    ///
    /// @param directory isolated application state directory.
    /// @throws Exception when the JavaFX action fails.
    @Test
    public void keepsPausedDownloadWhenAnotherTaskFinishes(@TempDir Path directory) throws Exception {
        MainWindow window = runOnJavaFxThread(() -> new MainWindow(testServices(directory)));
        try {
            ImageEntry image = image("board-image", "Paused image", "generic", "dd-v1", Map.of("disk", "paused.img"));
            runOnJavaFxThread(() -> {
                setWindowField(window, "downloadPaused", true);
                setWindowField(window, "pausedImage", image);
                var finish = MainWindow.class.getDeclaredMethod("finishBackgroundTask");
                finish.setAccessible(true);
                finish.invoke(window);
                assertEquals(true, windowField(window, "downloadPaused"));
                assertSame(image, windowField(window, "pausedImage"));
                return null;
            });
        } finally {
            runOnJavaFxThread(() -> {
                window.shutdown();
                return null;
            });
        }
    }

    /// Changing the language keeps the paused download message instead of showing the idle text.
    ///
    /// @param directory isolated application state directory.
    /// @throws Exception when the JavaFX action fails.
    @Test
    public void keepsPausedDownloadMessageWhenLocaleChanges(@TempDir Path directory) throws Exception {
        MainWindow window = runOnJavaFxThread(() -> new MainWindow(testServices(directory)));
        Locale original = Locale.getDefault();
        try {
            runOnJavaFxThread(() -> {
                setWindowField(window, "downloadPaused", true);
                setWindowField(window, "downloadCurrentBytes", 5L * 1024L * 1024L);
                setWindowField(window, "downloadTotalBytes", 10L * 1024L * 1024L);
                Messages.setLocale(Locale.GERMANY);
                Label status = assertInstanceOf(Label.class, windowField(window, "statusLabel"));
                assertTrue(status.getText().contains("MiB"), status.getText());
                return null;
            });
        } finally {
            Messages.setLocale(original);
            runOnJavaFxThread(() -> {
                window.shutdown();
                return null;
            });
        }
    }

    /// Byte counters feed download sizes and rates; step and sentinel counters do not.
    ///
    /// @param directory isolated application state directory.
    /// @throws Exception when the JavaFX action fails.
    @Test
    public void onlyByteCountersFeedDownloadSizes(@TempDir Path directory) throws Exception {
        MainWindow window = runOnJavaFxThread(() -> new MainWindow(testServices(directory)));
        Locale original = Locale.getDefault();
        try {
            Messages.setLocale(Locale.ENGLISH);
            runOnJavaFxThread(() -> {
                MainWindow.DownloadProgressUpdate bytes = window.downloadProgressUpdate(new ProgressEvent(
                        "download", "Downloading image", 5L * 1024L * 1024L, 10L * 1024L * 1024L, ProgressUnit.BYTES));
                assertFalse(bytes.indeterminate());
                assertTrue(bytes.message().contains("5.0 MiB / 10.0 MiB"), bytes.message());
                assertEquals(5L * 1024L * 1024L, windowField(window, "downloadCurrentBytes"));

                MainWindow.DownloadProgressUpdate steps = window.downloadProgressUpdate(new ProgressEvent(
                        "fastboot", "Sending root", 500L, 1000L, ProgressUnit.STEPS));
                assertFalse(steps.indeterminate());
                assertEquals("Sending root", steps.message());
                assertEquals(-1L, windowField(window, "downloadCurrentBytes"));

                MainWindow.DownloadProgressUpdate sentinel = window.downloadProgressUpdate(new ProgressEvent(
                        "materialize", "Image prepared", 1L, 1L));
                assertTrue(sentinel.indeterminate());
                assertEquals("Image prepared", sentinel.message());
                assertEquals(-1L, windowField(window, "downloadCurrentBytes"));
                return null;
            });
        } finally {
            Messages.setLocale(original);
            runOnJavaFxThread(() -> {
                window.shutdown();
                return null;
            });
        }
    }

    /// Finishing another background task restores the paused status and an enabled resume action.
    ///
    /// @param directory isolated application state directory.
    /// @throws Exception when the JavaFX action fails.
    @Test
    public void restoresPausedStatusAfterAnotherTaskFinishes(@TempDir Path directory) throws Exception {
        MainWindow window = runOnJavaFxThread(() -> new MainWindow(testServices(directory)));
        Locale original = Locale.getDefault();
        try {
            Messages.setLocale(Locale.ENGLISH);
            ImageEntry image = image("board-image", "Paused image", "generic", "dd-v1", Map.of("disk", "paused.img"));
            runOnJavaFxThread(() -> {
                setWindowField(window, "downloadPaused", true);
                setWindowField(window, "pausedImage", image);
                setWindowField(window, "downloadCurrentBytes", 5L * 1024L * 1024L);
                setWindowField(window, "downloadTotalBytes", 10L * 1024L * 1024L);
                var finish = MainWindow.class.getDeclaredMethod("finishBackgroundTask");
                finish.setAccessible(true);
                finish.invoke(window);
                Label status = assertInstanceOf(Label.class, windowField(window, "statusLabel"));
                assertEquals("Download paused: 5.0 MiB downloaded, can resume from 50%", status.getText());
                Button pause = assertInstanceOf(Button.class, windowField(window, "pauseDownloadButton"));
                assertTrue(pause.isVisible());
                assertFalse(pause.isDisabled());
                assertEquals("Resume download", pause.getText());
                return null;
            });
        } finally {
            Messages.setLocale(original);
            runOnJavaFxThread(() -> {
                window.shutdown();
                return null;
            });
        }
    }

    /// Disables the resume action while another background task occupies the window.
    ///
    /// @param directory isolated application state directory.
    /// @throws Exception when the JavaFX action fails.
    @Test
    public void disablesResumeWhileAnotherTaskRuns(@TempDir Path directory) throws Exception {
        MainWindow window = runOnJavaFxThread(() -> new MainWindow(testServices(directory)));
        Locale original = Locale.getDefault();
        CountDownLatch release = new CountDownLatch(1);
        CompletableFuture<Boolean> finished = new CompletableFuture<>();
        try {
            Messages.setLocale(Locale.ENGLISH);
            ImageEntry image = image("board-image", "Paused image", "generic", "dd-v1", Map.of("disk", "paused.img"));
            runOnJavaFxThread(() -> {
                setWindowField(window, "downloadPaused", true);
                setWindowField(window, "pausedImage", image);
                setWindowField(window, "downloadCurrentBytes", 5L * 1024L * 1024L);
                setWindowField(window, "downloadTotalBytes", 10L * 1024L * 1024L);
                windowBusy(window).addListener((_, _, busy) -> {
                    if (!busy) {
                        finished.complete(true);
                    }
                });
                Task<Boolean> task = new Task<>() {
                    /// Keeps the window busy until the test releases it.
                    ///
                    /// @return whether the wait finished.
                    /// @throws Exception when interrupted.
                    @Override
                    protected Boolean call() throws Exception {
                        return release.await(FX_TIMEOUT_SECONDS, TimeUnit.SECONDS);
                    }
                };
                var start = MainWindow.class.getDeclaredMethod(
                        "startBackgroundTask", Task.class, Consumer.class, Consumer.class);
                start.setAccessible(true);
                start.invoke(window, task, (Consumer<Boolean>) _ -> { }, (Consumer<@Nullable Throwable>) _ -> { });
                Button pause = assertInstanceOf(Button.class, windowField(window, "pauseDownloadButton"));
                assertTrue(pause.isVisible());
                assertTrue(pause.isDisabled());
                return null;
            });
            release.countDown();
            assertTrue(finished.get(FX_TIMEOUT_SECONDS, TimeUnit.SECONDS));
            runOnJavaFxThread(() -> {
                Button pause = assertInstanceOf(Button.class, windowField(window, "pauseDownloadButton"));
                assertFalse(pause.isDisabled());
                Label status = assertInstanceOf(Label.class, windowField(window, "statusLabel"));
                assertEquals("Download paused: 5.0 MiB downloaded, can resume from 50%", status.getText());
                return null;
            });
        } finally {
            release.countDown();
            Messages.setLocale(original);
            runOnJavaFxThread(() -> {
                window.shutdown();
                return null;
            });
        }
    }

    /// Declining the close confirmation keeps a running flash operation untouched.
    ///
    /// @param directory isolated application state directory.
    /// @throws Exception when the JavaFX action fails.
    @Test
    public void keepsFlashRunningWhenCloseIsDeclined(@TempDir Path directory) throws Exception {
        MainWindow window = runOnJavaFxThread(() -> new MainWindow(testServices(directory)));
        CountDownLatch release = new CountDownLatch(1);
        CountDownLatch closed = new CountDownLatch(1);
        try {
            runOnJavaFxThread(() -> {
                AtomicInteger confirmations = new AtomicInteger();
                setWindowField(window, "flashInProgress", true);
                setWindowField(window, "closeConfirmationOverride", (BooleanSupplier) () -> {
                    confirmations.incrementAndGet();
                    return false;
                });
                Task<Boolean> task = new Task<>() {
                    /// Keeps the flash worker alive until the test releases it.
                    ///
                    /// @return whether the wait finished.
                    /// @throws Exception when interrupted.
                    @Override
                    protected Boolean call() throws Exception {
                        return release.await(FX_TIMEOUT_SECONDS, TimeUnit.SECONDS);
                    }
                };
                var start = MainWindow.class.getDeclaredMethod(
                        "startBackgroundTask", Task.class, Consumer.class, Consumer.class);
                start.setAccessible(true);
                start.invoke(window, task, (Consumer<Boolean>) _ -> { }, (Consumer<@Nullable Throwable>) _ -> { });
                assertFalse(window.requestClose(closed::countDown));
                assertEquals(1, confirmations.get());
                assertEquals(false, windowField(window, "cancellationRequested"));
                assertNull(windowField(window, "pendingCloseAction"));
                return null;
            });
            assertFalse(closed.await(300L, TimeUnit.MILLISECONDS));
        } finally {
            release.countDown();
            runOnJavaFxThread(() -> {
                window.shutdown();
                return null;
            });
        }
    }

    /// Confirming the close request cancels the flash operation and defers the close until it stops.
    ///
    /// @param directory isolated application state directory.
    /// @throws Exception when the JavaFX action fails.
    @Test
    public void cancelsFlashWhenCloseIsConfirmed(@TempDir Path directory) throws Exception {
        MainWindow window = runOnJavaFxThread(() -> new MainWindow(testServices(directory)));
        CountDownLatch release = new CountDownLatch(1);
        CountDownLatch closed = new CountDownLatch(1);
        CountDownLatch interrupted = new CountDownLatch(1);
        try {
            runOnJavaFxThread(() -> {
                setWindowField(window, "flashInProgress", true);
                setWindowField(window, "closeConfirmationOverride", (BooleanSupplier) () -> true);
                Task<Boolean> task = new Task<>() {
                    /// Ignores the close interrupt until the test releases the worker.
                    ///
                    /// @return whether the wait finished.
                    /// @throws Exception when the wait fails.
                    @Override
                    protected Boolean call() throws Exception {
                        while (true) {
                            try {
                                release.await(FX_TIMEOUT_SECONDS, TimeUnit.SECONDS);
                                return true;
                            } catch (InterruptedException _) {
                                interrupted.countDown();
                                // Keep working so the deferred close stays pending.
                            }
                        }
                    }
                };
                var start = MainWindow.class.getDeclaredMethod(
                        "startBackgroundTask", Task.class, Consumer.class, Consumer.class);
                start.setAccessible(true);
                start.invoke(window, task, (Consumer<Boolean>) _ -> { }, (Consumer<@Nullable Throwable>) _ -> { });
                assertFalse(window.requestClose(closed::countDown));
                assertEquals(true, windowField(window, "cancellationRequested"));
                assertNotNull(windowField(window, "pendingCloseAction"));
                return null;
            });
            // The worker still runs, so the deferred close must not run yet.
            assertTrue(interrupted.await(FX_TIMEOUT_SECONDS, TimeUnit.SECONDS));
            assertFalse(closed.await(300L, TimeUnit.MILLISECONDS));
            release.countDown();
            assertTrue(closed.await(FX_TIMEOUT_SECONDS, TimeUnit.SECONDS));
        } finally {
            release.countDown();
            runOnJavaFxThread(() -> {
                window.shutdown();
                return null;
            });
        }
    }

    /// A flash operation that is already being cancelled closes without another question.
    ///
    /// @param directory isolated application state directory.
    /// @throws Exception when the JavaFX action fails.
    @Test
    public void defersCloseWithoutAskingWhenFlashIsCancelling(@TempDir Path directory) throws Exception {
        MainWindow window = runOnJavaFxThread(() -> new MainWindow(testServices(directory)));
        CountDownLatch release = new CountDownLatch(1);
        CountDownLatch closed = new CountDownLatch(1);
        try {
            runOnJavaFxThread(() -> {
                AtomicInteger confirmations = new AtomicInteger();
                setWindowField(window, "flashInProgress", true);
                setWindowField(window, "closeConfirmationOverride", (BooleanSupplier) () -> {
                    confirmations.incrementAndGet();
                    return true;
                });
                Task<Boolean> task = new Task<>() {
                    /// Keeps the cancelled worker alive until the test releases it.
                    ///
                    /// @return whether the wait finished.
                    /// @throws Exception when interrupted.
                    @Override
                    protected Boolean call() throws Exception {
                        return release.await(FX_TIMEOUT_SECONDS, TimeUnit.SECONDS);
                    }
                };
                var start = MainWindow.class.getDeclaredMethod(
                        "startBackgroundTask", Task.class, Consumer.class, Consumer.class);
                start.setAccessible(true);
                start.invoke(window, task, (Consumer<Boolean>) _ -> { }, (Consumer<@Nullable Throwable>) _ -> { });
                setWindowField(window, "cancellationRequested", true);
                assertFalse(window.requestClose(closed::countDown));
                assertEquals(0, confirmations.get());
                assertNotNull(windowField(window, "pendingCloseAction"));
                return null;
            });
            assertFalse(closed.await(300L, TimeUnit.MILLISECONDS));
        } finally {
            release.countDown();
            runOnJavaFxThread(() -> {
                window.shutdown();
                return null;
            });
        }
    }

    /// Dismisses a real close confirmation when the flash finishes and keeps the window open.
    ///
    /// @param directory isolated application state directory.
    /// @throws Exception when the JavaFX action fails.
    @Test
    public void dismissesCloseConfirmationWhenFlashFinishes(@TempDir Path directory) throws Exception {
        MainWindow window = runOnJavaFxThread(() -> new MainWindow(testServices(directory)));
        Stage owner = runOnJavaFxThread(() -> {
            Stage stage = new Stage();
            stage.setOpacity(0);
            stage.setScene(new Scene(window.root()));
            stage.show();
            return stage;
        });
        CountDownLatch release = new CountDownLatch(1);
        AtomicBoolean resultDelivered = new AtomicBoolean();
        AtomicBoolean dialogObserved = new AtomicBoolean();
        AtomicReference<@Nullable Throwable> failure = new AtomicReference<>();
        try {
            runOnJavaFxThread(() -> {
                setWindowField(window, "flashInProgress", true);
                Task<Boolean> task = new Task<>() {
                    /// Keeps the worker alive until the releaser thread answers.
                    ///
                    /// @return whether the wait finished.
                    /// @throws Exception when interrupted.
                    @Override
                    protected Boolean call() throws Exception {
                        return release.await(FX_TIMEOUT_SECONDS, TimeUnit.SECONDS);
                    }
                };
                var start = MainWindow.class.getDeclaredMethod(
                        "startBackgroundTask", Task.class, Consumer.class, Consumer.class);
                start.setAccessible(true);
                start.invoke(window, task,
                        (Consumer<Boolean>) _ -> resultDelivered.set(true),
                        (Consumer<@Nullable Throwable>) _ -> resultDelivered.set(true));
                return null;
            });
            Thread releaser = new Thread(() -> {
                try {
                    for (int attempt = 0; attempt < 100 && !dialogObserved.get(); attempt++) {
                        Thread.sleep(50L);
                        dialogObserved.set(runOnJavaFxThread(
                                () -> windowField(window, "interruptConfirmationDialog") != null));
                    }
                } catch (Exception exception) {
                    failure.set(exception);
                } finally {
                    release.countDown();
                }
            }, "close-confirmation-releaser");
            releaser.start();

            boolean closed = runOnJavaFxThread(() -> window.requestClose(() -> { }));

            assertNull(failure.get());
            assertFalse(closed);
            assertTrue(dialogObserved.get(), "the close confirmation should have been shown");
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(FX_TIMEOUT_SECONDS);
            while (!resultDelivered.get() && System.nanoTime() < deadline) {
                Thread.sleep(20L);
            }
            assertTrue(resultDelivered.get(), "the flash result should have been reported");
            runOnJavaFxThread(() -> {
                assertNull(windowField(window, "interruptConfirmationDialog"));
                assertEquals(false, windowField(window, "closing"));
                return null;
            });
        } finally {
            release.countDown();
            runOnJavaFxThread(() -> {
                window.shutdown();
                owner.hide();
                return null;
            });
        }
    }

    /// Pressing Enter in the real close confirmation keeps the flash running.
    ///
    /// @param directory isolated application state directory.
    /// @throws Exception when the JavaFX action fails.
    @Test
    public void enterKeepsFlashRunningFromRealConfirmation(@TempDir Path directory) throws Exception {
        MainWindow window = runOnJavaFxThread(() -> new MainWindow(testServices(directory)));
        Stage owner = runOnJavaFxThread(() -> {
            Stage stage = new Stage();
            stage.setOpacity(0);
            stage.setScene(new Scene(window.root()));
            stage.show();
            return stage;
        });
        CountDownLatch started = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        AtomicBoolean interrupted = new AtomicBoolean();
        try {
            Thread worker = runOnJavaFxThread(() -> {
                setWindowField(window, "flashInProgress", true);
                Task<Boolean> task = new Task<>() {
                    /// Waits for the test to release the worker and records any interruption.
                    ///
                    /// @return whether the worker was released normally.
                    /// @throws InterruptedException when the worker receives an interrupt.
                    @Override
                    protected Boolean call() throws InterruptedException {
                        started.countDown();
                        try {
                            release.await();
                            return true;
                        } catch (InterruptedException exception) {
                            interrupted.set(true);
                            throw exception;
                        }
                    }
                };
                var start = MainWindow.class.getDeclaredMethod(
                        "startBackgroundTask", Task.class, Consumer.class, Consumer.class);
                start.setAccessible(true);
                start.invoke(window, task,
                        (Consumer<Boolean>) _ -> { },
                        (Consumer<@Nullable Throwable>) _ -> { });
                @Nullable Thread background = (Thread) windowField(window, "currentBackgroundThread");
                assertNotNull(background);
                return background;
            });
            assertTrue(started.await(FX_TIMEOUT_SECONDS, TimeUnit.SECONDS), "the flash worker should start");

            boolean closed = requestCloseWithEnter(window, () -> { }, _ -> { });

            assertFalse(closed);
            assertTrue(worker.isAlive(), "the flash worker should still be running");
            assertFalse(worker.isInterrupted(), "the flash worker should not have a pending interrupt");
            assertFalse(interrupted.get(), "the flash worker should not have received an interrupt");
            assertEquals(false, windowField(window, "cancellationRequested"));
            assertNull(windowField(window, "pendingCloseAction"));
            runOnJavaFxThread(() -> {
                assertNull(window.interruptConfirmationContent());
                assertEquals(false, windowField(window, "closing"));
                return null;
            });
        } finally {
            release.countDown();
            runOnJavaFxThread(() -> {
                window.shutdown();
                owner.hide();
                return null;
            });
        }
    }

    /// Pressing Enter on the explicit exit action cancels the flash and defers the close.
    ///
    /// @param directory isolated application state directory.
    /// @throws Exception when the JavaFX action fails.
    @Test
    public void enterOnExitButtonCancelsFlash(@TempDir Path directory) throws Exception {
        MainWindow window = runOnJavaFxThread(() -> new MainWindow(testServices(directory)));
        Stage owner = runOnJavaFxThread(() -> {
            Stage stage = new Stage();
            stage.setOpacity(0);
            stage.setScene(new Scene(window.root()));
            stage.show();
            return stage;
        });
        CountDownLatch release = new CountDownLatch(1);
        CountDownLatch closed = new CountDownLatch(1);
        try {
            runOnJavaFxThread(() -> {
                setWindowField(window, "flashInProgress", true);
                Task<Boolean> task = new Task<>() {
                    /// Keeps the worker alive after an interrupt so the close stays pending.
                    ///
                    /// @return whether the wait finished.
                    /// @throws Exception when the wait fails.
                    @Override
                    protected Boolean call() throws Exception {
                        while (true) {
                            try {
                                release.await();
                                return true;
                            } catch (InterruptedException _) {
                                // Keep working so the deferred close stays pending.
                            }
                        }
                    }
                };
                var start = MainWindow.class.getDeclaredMethod(
                        "startBackgroundTask", Task.class, Consumer.class, Consumer.class);
                start.setAccessible(true);
                start.invoke(window, task,
                        (Consumer<Boolean>) _ -> { },
                        (Consumer<@Nullable Throwable>) _ -> { });
                return null;
            });

            boolean closedRequest = requestCloseWithEnter(window, closed::countDown, content -> {
                @Nullable Node exit = content.lookupAll(".dialog-secondary-button").stream()
                        .filter(Button.class::isInstance)
                        .findFirst()
                        .orElse(null);
                assertNotNull(exit, "the close confirmation should have an explicit exit button");
                exit.requestFocus();
            });
            assertFalse(closedRequest);

            assertEquals(true, windowField(window, "cancellationRequested"));
            assertNotNull(windowField(window, "pendingCloseAction"));
            release.countDown();
            assertTrue(closed.await(FX_TIMEOUT_SECONDS, TimeUnit.SECONDS));
        } finally {
            release.countDown();
            runOnJavaFxThread(() -> {
                window.shutdown();
                owner.hide();
                return null;
            });
        }
    }

    /// Opens the close confirmation and sends Enter from its nested JavaFX event loop.
    ///
    /// @param window window under test.
    /// @param closeAction action to run when the window may close.
    /// @param beforeEnter action to run on the dialog before sending Enter.
    /// @return whether the close request was accepted immediately.
    /// @throws Exception when opening the confirmation or sending Enter fails.
    private static boolean requestCloseWithEnter(
            MainWindow window, Runnable closeAction, Consumer<Node> beforeEnter) throws Exception {
        FutureTask<Boolean> enter = new FutureTask<>(() -> {
            @Nullable Node content = window.interruptConfirmationContent();
            assertNotNull(content, "the close confirmation should be shown");
            beforeEnter.accept(content);
            content.fireEvent(keyPressed(KeyCode.ENTER));
            return true;
        });
        FutureTask<Boolean> close = new FutureTask<>(() -> {
            Platform.runLater(enter);
            return window.requestClose(closeAction);
        });
        Platform.runLater(close);
        // Wait for the key action first so its failure can surface while the dialog is still open.
        awaitJavaFxAction(enter);
        return awaitJavaFxAction(close);
    }

    /// Keeps the window open when the flash thread stopped before its result was handled.
    ///
    /// @param directory isolated application state directory.
    /// @throws Exception when the JavaFX action fails.
    @Test
    public void keepsWindowWhenFlashThreadJustStopped(@TempDir Path directory) throws Exception {
        MainWindow window = runOnJavaFxThread(() -> new MainWindow(testServices(directory)));
        try {
            runOnJavaFxThread(() -> {
                Thread finished = new Thread(() -> { });
                finished.start();
                finished.join(FX_TIMEOUT_SECONDS * 1000L);
                setWindowField(window, "flashInProgress", true);
                setWindowField(window, "currentBackgroundThread", finished);
                setWindowField(window, "closeConfirmationOverride", (BooleanSupplier) () -> true);
                CountDownLatch closed = new CountDownLatch(1);
                assertFalse(window.requestClose(closed::countDown));
                assertEquals(false, windowField(window, "closing"));
                assertNull(windowField(window, "pendingCloseAction"));
                assertEquals(1L, closed.getCount());
                return null;
            });
        } finally {
            runOnJavaFxThread(() -> {
                window.shutdown();
                return null;
            });
        }
    }
    /// Asserts that two laid-out nodes have disjoint vertical bounds in scene coordinates.
    ///
    /// @param upper node expected above the other node.
    /// @param lower node expected below the other node.
    private static void assertAbove(Node upper, Node lower) {
        assertTrue(upper.localToScene(upper.getLayoutBounds()).getMaxY()
                <= lower.localToScene(lower.getLayoutBounds()).getMinY() + 0.5);
    }

    /// Runs an action on the JavaFX application thread.
    ///
    /// @param action action to run.
    /// @param <T> action result type.
    /// @return action result.
    /// @throws Exception when the action fails.
    private static <T> T runOnJavaFxThread(Callable<T> action) throws Exception {
        if (Platform.isFxApplicationThread()) {
            return action.call();
        }

        CompletableFuture<T> future = new CompletableFuture<>();
        Platform.runLater(() -> {
            try {
                future.complete(action.call());
            } catch (Throwable e) {
                future.completeExceptionally(e);
            }
        });

        return awaitJavaFxAction(future);
    }

    /// Waits for a JavaFX action and rethrows its original failure on the test thread.
    ///
    /// @param future completion of the action.
    /// @param <T> action result type.
    /// @return action result.
    /// @throws Exception when the action fails.
    private static <T> T awaitJavaFxAction(Future<T> future) throws Exception {
        try {
            return future.get(FX_TIMEOUT_SECONDS, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            @Nullable Throwable cause = e.getCause();
            if (cause instanceof Exception exception) {
                throw exception;
            }
            if (cause instanceof Error error) {
                throw error;
            }
            throw new RuntimeException(cause);
        } catch (TimeoutException e) {
            throw new AssertionError("Timed out waiting for JavaFX action.", e);
        }
    }

    /// Creates a block-device selector with a selected value.
    ///
    /// @param devices available devices.
    /// @param selected selected device.
    /// @return configured selector.
    private static MFXComboBox<BlockDevice> selector(
            @Unmodifiable List<BlockDevice> devices,
            BlockDevice selected) {
        MFXComboBox<BlockDevice> selector = new MFXComboBox<>();
        selector.getItems().setAll(devices);
        selector.setValue(selected);
        return selector;
    }

    /// Finds the vertical scrollbar inside a list view.
    ///
    /// @param listView list view.
    /// @return vertical scrollbar, or null when no scrollbar exists.
    private static @Nullable ScrollBar verticalScrollBar(ListView<?> listView) {
        Set<Node> scrollBars = listView.lookupAll(".scroll-bar");
        for (Node node : scrollBars) {
            if (node instanceof ScrollBar scrollBar && scrollBar.getOrientation() == Orientation.VERTICAL) {
                return scrollBar;
            }
        }
        return null;
    }

    /// Returns the application stylesheet for GUI smoke tests.
    ///
    /// @return stylesheet URL, or null when missing.
    private static @Nullable String applicationStylesheet() {
        @Nullable URL stylesheet = MainWindow.class.getResource("/org/glavo/ruyi/imager/gui/application.css");
        return stylesheet == null ? null : stylesheet.toExternalForm();
    }

    /// Creates enough image entries to require scrolling in the operating-system list.
    ///
    /// @return image list.
    private static @Unmodifiable List<ImageEntry> manyImages() {
        ArrayList<ImageEntry> images = new ArrayList<>();
        for (int i = 0; i < 40; i++) {
            images.add(image(
                    "ubuntu-test-" + i,
                    "Ubuntu image " + i + " for Test Board",
                    "generic",
                    "dd-v1",
                    Map.of("disk", "ubuntu-" + i + ".raw")));
        }
        return List.copyOf(images);
    }

    /// Creates an image entry for GUI smoke tests.
    ///
    /// @param name package name.
    /// @param displayName image display name.
    /// @param variant image variant.
    /// @param strategy provision strategy.
    /// @param partitionMap image partition map.
    /// @return image entry.
    private static ImageEntry image(
            String name,
            String displayName,
            String variant,
            String strategy,
            @Unmodifiable Map<String, String> partitionMap) {
        return new ImageEntry(
                "ruyisdk",
                name,
                "test-board",
                "1.0.0",
                null,
                name + "/test-board(1.0.0)",
                displayName,
                "Test Manufacturer",
                "test-board",
                variant,
                strategy,
                partitionMap,
                List.of(),
                StrategySupport.SUPPORTED);
    }

    /// Creates block-device metadata for GUI smoke tests.
    ///
    /// @param id device id.
    /// @param path device path.
    /// @return block-device metadata.
    private static BlockDevice blockDevice(String id, Path path) {
        return new BlockDevice(
                id,
                "Test " + id,
                path,
                1024L,
                true,
                false,
                false,
                false,
                "Test",
                "file");
    }

    /// Creates a minimal service graph for constructing the main window.
    ///
    /// @param directory temporary application directory.
    /// @return test service graph.
    private static AppServices testServices(Path directory) {
        return testServices(directory, new EmptyImageCatalogService());
    }

    /// Creates isolated services using the supplied catalog and no physical devices.
    private static AppServices testServices(Path directory, ImageCatalogService catalog) {
        AppDirectories directories = new AppDirectories(directory.resolve("config"), directory.resolve("cache"));
        return new AppServices(
                directories,
                new EmptyRepositoryService(),
                catalog,
                new EmptyBlockDeviceService(),
                new EmptyFastbootService(),
                new NoOpFlashService());
    }

    /// Repository service that reports a no-op success.
    @NotNullByDefault
    private static final class EmptyRepositoryService implements RepositoryService {
        /// Reports that local metadata is already available.
        ///
        /// @return true.
        @Override
        public boolean hasLocalMetadata() {
            return true;
        }

        /// Reports a successful no-op update.
        ///
        /// @param reporter progress reporter.
        /// @return successful operation result.
        @Override
        public OperationResult update(ProgressReporter reporter) {
            return OperationResult.success("No update.");
        }
    }

    /// Image catalog service with no images.
    @NotNullByDefault
    private static final class EmptyImageCatalogService implements ImageCatalogService {
        /// Lists no images.
        ///
        /// @return empty image catalog.
        @Override
        public ImageCatalog listImages() {
            return new ImageCatalog(List.of());
        }

        /// Refuses image downloads.
        ///
        /// @param image image to download.
        /// @param reporter progress reporter.
        /// @return never returns.
        /// @throws IOException always thrown.
        @Override
        public Path downloadImage(ImageEntry image, ProgressReporter reporter) throws IOException {
            throw new IOException("No images are available.");
        }
    }

    /// Block-device service with no devices.
    @NotNullByDefault
    private static final class EmptyBlockDeviceService implements BlockDeviceService {
        /// Lists no block devices.
        ///
        /// @return empty device list.
        @Override
        public @Unmodifiable List<BlockDevice> listDevices() {
            return List.of();
        }
    }

    /// Fastboot service with no devices.
    @NotNullByDefault
    private static final class EmptyFastbootService implements FastbootService {
        /// Lists no fastboot devices.
        ///
        /// @return empty fastboot device list.
        @Override
        public @Unmodifiable List<FastbootDevice> listDevices() {
            return List.of();
        }

        /// Refuses fastboot flashing.
        ///
        /// @param strategy Ruyi provision strategy.
        /// @param partitions materialized partition images keyed by target partition name.
        /// @param device target fastboot device.
        /// @param reporter progress reporter.
        /// @return never returns.
        /// @throws IOException always thrown.
        @Override
        public FastbootFlashResult flash(
                String strategy,
                @Unmodifiable Map<String, Path> partitions,
                FastbootDevice device,
                ProgressReporter reporter) throws IOException {
            throw new IOException("Fastboot is not available.");
        }
    }

    /// Flash service that does nothing.
    @NotNullByDefault
    private static final class NoOpFlashService implements FlashService {
        /// Reports a successful no-op flash.
        ///
        /// @param request flash request.
        /// @param reporter progress reporter.
        /// @return successful operation result.
        @Override
        public OperationResult flash(FlashRequest request, ProgressReporter reporter) {
            return OperationResult.success("No flash.");
        }
    }
}
