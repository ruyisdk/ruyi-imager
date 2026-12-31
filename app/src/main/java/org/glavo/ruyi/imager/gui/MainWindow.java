// Copyright (c) 2026 Glavo
// SPDX-License-Identifier: MPL-2.0

package org.glavo.ruyi.imager.gui;

import javafx.animation.Animation;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.beans.InvalidationListener;
import javafx.beans.Observable;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.BooleanBinding;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.value.ObservableBooleanValue;
import javafx.collections.FXCollections;
import javafx.collections.transformation.FilteredList;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.Cell;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Control;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.RadioButton;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.SplitPane;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.DragEvent;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.util.StringConverter;
import io.github.palexdev.materialfx.controls.MFXButton;
import io.github.palexdev.materialfx.controls.MFXComboBox;
import io.github.palexdev.materialfx.controls.MFXProgressBar;
import io.github.palexdev.materialfx.controls.MFXScrollPane;
import io.github.palexdev.materialfx.controls.legacy.MFXLegacyListCell;
import io.github.palexdev.materialfx.controls.legacy.MFXLegacyListView;
import io.github.palexdev.materialfx.dialogs.MFXGenericDialog;
import io.github.palexdev.materialfx.dialogs.MFXGenericDialogBuilder;
import io.github.palexdev.materialfx.dialogs.MFXStageDialog;
import io.github.palexdev.materialfx.dialogs.MFXStageDialogBuilder;
import org.glavo.ruyi.imager.core.AppServices;
import org.glavo.ruyi.imager.core.OperationResult;
import org.glavo.ruyi.imager.core.ProvisionStrategies;
import org.glavo.ruyi.imager.core.ProgressEvent;
import org.glavo.ruyi.imager.core.ProgressUnit;
import org.glavo.ruyi.imager.core.StrategySupport;
import org.glavo.ruyi.imager.core.device.BlockDevice;
import org.glavo.ruyi.imager.core.fastboot.FastbootDevice;
import org.glavo.ruyi.imager.core.flash.FlashRequest;
import org.glavo.ruyi.imager.core.flash.FlashTarget;
import org.glavo.ruyi.imager.core.image.ImageCacheStatus;
import org.glavo.ruyi.imager.core.image.ImageCatalog;
import org.glavo.ruyi.imager.core.image.ImageEntry;
import org.glavo.ruyi.imager.core.image.ImageProgressAggregator;
import org.glavo.ruyi.imager.core.image.ImageTarget;
import org.glavo.ruyi.imager.core.image.LocalImageMatch;
import org.glavo.ruyi.imager.core.image.LocalImageMatcher;
import org.glavo.ruyi.imager.core.image.RuyiDistfile;
import org.glavo.ruyi.imager.i18n.Messages;
import org.glavo.ruyi.imager.logging.LoggingProgressReporter;
import org.glavo.ruyi.imager.logging.RuyiLogging;
import org.glavo.ruyi.imager.update.BuildInfo;
import org.glavo.ruyi.imager.update.PreparedUpdate;
import org.glavo.ruyi.imager.update.UpdateChannel;
import org.glavo.ruyi.imager.update.UpdateCheckResult;
import org.glavo.ruyi.imager.update.UpdateChecker;
import org.glavo.ruyi.imager.update.UpdateInstaller;
import org.glavo.ruyi.imager.update.UpdatePackageManager;
import org.glavo.ruyi.imager.update.UpdateRelease;
import org.glavo.ruyi.imager.update.UpdateSource;
import org.jetbrains.annotations.NotNullByDefault;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.Unmodifiable;

import java.io.File;
import java.io.IOException;
import java.io.InterruptedIOException;
import java.net.URL;
import java.nio.channels.ClosedByInterruptException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiPredicate;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Function;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static org.glavo.ruyi.imager.BlockDeviceSelection.supportedTargets;
import static org.glavo.ruyi.imager.BlockDeviceSelection.targetPreparablyMounted;
import static org.glavo.ruyi.imager.BlockDeviceSelection.targetWritable;
import static org.glavo.ruyi.imager.gui.GuiSelectionRules.insufficientCapacity;
import static org.glavo.ruyi.imager.gui.GuiSelectionRules.partitionTargetsReady;

/// Main JavaFX window for the guided imager workflow.
@NotNullByDefault
public final class MainWindow {
    /// Logger for GUI workflow events.
    private static final Logger LOGGER = LoggerFactory.getLogger(MainWindow.class);

    /// Minimum interval between successful automatic metadata updates.
    private static final Duration METADATA_AUTO_UPDATE_INTERVAL = Duration.ofHours(24);

    /// Minimum age of the last successful check before checking again at startup.
    private static final Duration APPLICATION_UPDATE_CHECK_INTERVAL = Duration.ofHours(1);

    /// Period between automatic update attempts while the application remains open.
    private static final javafx.util.Duration APPLICATION_UPDATE_TIMER_INTERVAL = javafx.util.Duration.hours(4);

    /// Binary size units used by storage device summaries.
    private static final @Unmodifiable List<String> SIZE_UNITS = List.of("B", "KiB", "MiB", "GiB", "TiB");

    /// Fixed width used by modal selection lists.
    private static final double SELECTION_LIST_WIDTH = 640.0;

    /// Fixed height used by modal selection lists so dialog actions never overlap them.
    private static final double SELECTION_LIST_HEIGHT = 320.0;

    /// Compact bottom inset between modal selection lists and dialog actions.
    private static final double SELECTION_CONTENT_BOTTOM_INSET = 14.0;

    /// Height reserved for the hint shown while a selection dialog has no confirmable selection.
    private static final double SELECTION_HINT_HEIGHT = 18.0;

    /// Large logo resource shown beside the main title.
    private static final String HEADER_LOGO_RESOURCE = "/ruyi-logo-128.png";

    /// Rendered logo size used in the application header.
    private static final double HEADER_LOGO_SIZE = 36.0;

    /// Core services shared with the CLI.
    private final AppServices services;

    /// GUI preferences store.
    private final GuiPreferences preferences;

    /// Application update checker.
    private final UpdateChecker updateChecker;

    /// Application update package preparation service.
    private final @Nullable UpdatePackageManager updatePackageManager;

    /// JavaFX timer whose ticks attempt checks only when no workflow or owned dialog is active.
    private final Timeline applicationUpdateTimer = new Timeline(new KeyFrame(
            APPLICATION_UPDATE_TIMER_INTERVAL, _ -> checkApplicationUpdateAutomatically(false)));

    /// Whether update scheduling has started, preventing duplicate startup attempts.
    private boolean applicationUpdateSchedulingStarted;

    /// Whether the main window is closing, preventing new automatic checks.
    private boolean closing;

    /// Root node for the window.
    private final BorderPane root;

    /// Current user selections.
    private WizardState state = new WizardState(null, null, null);

    /// Status text shown in the top bar.
    private final Label statusLabel = new Label();

    /// Progress bar shown for background work.
    private final MFXProgressBar progressBar = new MFXProgressBar(0);

    /// Progress rows shown for each flash operation stage.
    private final VBox phaseProgressBox = new VBox(8);

    /// Progress rows keyed by stage identifier for the active flash operation.
    private final LinkedHashMap<String, PhaseProgressRow> phaseProgressRows = new LinkedHashMap<>();

    /// Current page of the flashing workflow.
    private WizardStep step = WizardStep.IMAGE;

    /// Main content for each step; switching pages preserves selection and scroll position.
    private final VBox imagePage = new VBox(12);
    /// Device enumeration and partition editors for the current image.
    private final StackPane deviceSurface = new StackPane();

    /// Uncompressed sizes for the current device scan, keyed by DD partition.
    private @Unmodifiable Map<String, Long> partitionSizes = Map.of();
    /// Device page, including refresh and forward navigation.
    private final VBox targetPage = new VBox(12);
    /// Destructive-operation review, or the result after writing.
    private final VBox reviewPage = new VBox(16);
    /// Target page content above the stationary navigation bar.
    private final VBox targetBody = new VBox(12);
    /// Review content above the stationary warning and write controls.
    private final VBox reviewBody = new VBox(16);
    /// Entrance animation shared by explicit wizard navigation.
    private final Timeline stepTransition = new Timeline();
    /// Body to restore if another navigation interrupts its entrance.
    private @Nullable Node transitioningBody;
    /// Step indicators, in navigation order.
    private final List<Button> stepButtons = new ArrayList<>();
    /// Advances from target selection to review without writing.
    private final Button reviewButton = localizedButton("gui.wizard.next");
    /// Refreshes target enumeration without implicitly restoring a selection.
    private final Button refreshDevices = localizedButton("gui.wizard.refresh");
    /// Whether the final page is displaying a completed operation.
    private boolean showingResult;

    /// Compact flash progress surface shown while a flash operation is running.
    private final VBox activeFlashBox = new VBox(16);

    /// Generation token used to ignore late progress events from a finished flash task.
    private long phaseProgressGeneration;

    /// Operating system selection summary.
    private final Label osValue = new Label();

    /// Holds the catalog or its inline loading and error state.
    private final StackPane catalogSurface = new StackPane();

    /// Current catalog browser, absent before the first successful load.
    private @Nullable ListView<ImageEntry> catalogList;

    /// Background catalog load, independent of foreground flash and local-file operations.
    private final ObjectProperty<@Nullable Task<CatalogLoadResult>> catalogTask = new SimpleObjectProperty<>();

    /// Snapshot displayed by the persistent catalog browser.
    private @Nullable CatalogLoadResult displayedCatalog;

    /// Last complete local snapshot for file matching during repository synchronization.
    private volatile @Nullable ImageCatalog localCatalog;

    /// Storage selection summary.
    private final Label storageValue = new Label();

    /// Header describing the target type required by the source.
    private final Label targetTitle = new Label();

    /// Active flash manufacturer summary.
    private final Label activeManufacturerValue = new Label();

    /// Active flash board summary.
    private final Label activeBoardValue = new Label();

    /// Active flash image summary.
    private final Label activeImageValue = new Label();

    /// Active flash target summary.
    private final Label activeTargetValue = new Label();

    /// Optional download action for the selected catalog image.
    private final Button downloadOsButton = localizedButton("gui.button.downloadOs");

    /// Local image selection button.
    private final Button localImageButton = localizedButton("gui.button.useLocalImage");

    /// Whether the local-image button cancels an active identification or preparation task.
    private boolean localImageInProgress;

    /// Suppresses completion dialogs after the user cancels local-image preparation.
    private boolean localImageCancellationRequested;

    /// Advances from image selection without touching a device.
    private final Button storageButton = localizedButton("gui.wizard.next");

    /// Settings button.
    private final Button settingsButton = localizedButton("gui.button.settings");

    /// Whether an automatic metadata update was already attempted in this process.
    private final AtomicBoolean automaticMetadataUpdateAttempted = new AtomicBoolean();

    /// Flash action button.
    private final Button flashButton = localizedButton("gui.wizard.start");

    /// Each visit to the review page requires a new acknowledgement of the destination.
    private final CheckBox targetConfirmed = new CheckBox();

    /// Cancel action shown while a flash operation is active.
    private final Button cancelFlashButton = localizedButton("gui.button.cancelFlash");

    /// Action shown while an image download is active; pauses the download or resumes a paused one.
    private final Button pauseDownloadButton = new MFXButton();

    /// Whether a catalog image download is active.
    private boolean downloadInProgress;

    /// Whether the last image download was paused by the user and can be resumed.
    private boolean downloadPaused;

    /// Whether the active download stopped because the user paused it.
    private boolean downloadPauseRequested;

    /// Last reported download byte count, or a negative value when unknown.
    private long downloadCurrentBytes = -1L;

    /// Last reported download total byte count, or a negative value when unknown.
    private long downloadTotalBytes = -1L;

    /// Number of distfiles in the image being downloaded.
    private int downloadFileCount;

    /// Index of the distfile currently being downloaded, starting at zero.
    private int downloadFileIndex;


    /// Recent transfer-rate estimate of the active download.
    private final DownloadRateMeter downloadRateMeter = new DownloadRateMeter();

    /// Thread running the current background task, or null when idle.
    private @Nullable Thread currentBackgroundThread;

    /// Whether a background operation is active.
    private final ReadOnlyBooleanWrapper busy = new ReadOnlyBooleanWrapper();

    /// Whether the active background operation is a flash operation.
    private boolean flashInProgress;

    /// Whether cancellation has already been requested for the current flash operation.
    private boolean cancellationRequested;

    /// Action that closes the stage after an active flash worker has stopped, or null when no close is pending.
    private @Nullable Runnable pendingCloseAction;

    /// Overrides the close-confirmation answer, used by tests; null asks the user.
    private @Nullable BooleanSupplier closeConfirmationOverride;

    /// Open interruption confirmation dialog, or null when none is shown.
    private @Nullable MFXStageDialog interruptConfirmationDialog;

    /// Content of the open interruption confirmation, or null when none is shown.
    private @Nullable Node interruptConfirmationContent;

    /// Whether the open interruption confirmation was dismissed because its operation stopped.
    private boolean interruptConfirmationDismissed;

    /// Creates the main window.
    ///
    /// @param services shared application services.
    public MainWindow(AppServices services) {
        this.services = services;
        this.preferences = new GuiPreferences(services.directories());
        this.updateChecker = BuildInfo.current().applicationUpdatesEnabled()
                ? UpdateChecker.createDefault(services.directories())
                : new UpdateChecker(BuildInfo.current(),
                        UpdateSource.of(services.directories().configDirectory().resolve("update-manifest.json")), null);
        @Nullable UpdatePackageManager packageManager = null;
        if (updateChecker.current().applicationUpdatesEnabled()) {
            try {
                packageManager = UpdatePackageManager.createDefault(services.directories(), updateChecker);
            } catch (IllegalStateException exception) {
                LOGGER.warn("Application update installers are unavailable on this platform.", exception);
            }
        }
        this.updatePackageManager = packageManager;
        loadPreferredLocale();
        this.root = createRoot();
        Messages.localeProperty().addListener((_, _, _) -> {
            if (!busy.get() && !statusLabel.textProperty().isBound()) {
                statusLabel.setText(downloadPaused
                        ? downloadPausedMessage(downloadCurrentBytes, downloadTotalBytes)
                        : Messages.get("gui.status.ready"));
            }
            if (displayedCatalog != null && catalogTask.get() == null && !closing) {
                showHomeCatalog(displayedCatalog);
            }
            if (step == WizardStep.REVIEW && !showingResult && !flashInProgress && state.target() != null) {
                showWriteReview();
            }
            refreshState();
        });
        statusLabel.setText(Messages.get("gui.status.ready"));
        refreshState();
        LOGGER.info("Main window initialized.");
    }

    /// Returns the root node for scene installation.
    ///
    /// @return root node.
    public Parent root() {
        return root;
    }

    /// Shows the first-run safety warning when it has not been accepted yet.
    public void showStartupSafetyWarningIfNeeded() {
        boolean accepted;
        try {
            accepted = preferences.readStartupSafetyWarningAccepted();
        } catch (IOException exception) {
            LOGGER.warn("Failed to read GUI startup safety warning preference.", exception);
            accepted = false;
        }

        if (accepted) {
            return;
        }

        LOGGER.info("Showing startup safety warning.");
        boolean confirmed = showMaterialDialog(
                Messages.get("gui.dialog.startupSafetyWarning"),
                Messages.get("gui.dialog.startupSafetyWarning"),
                messageContent(Messages.get("gui.dialog.startupSafetyWarning.message")),
                "gui.dialog.ok",
                "material-warning-dialog",
                false,
                null,
                null);
        if (!confirmed) {
            return;
        }

        try {
            preferences.writeStartupSafetyWarningAccepted();
            LOGGER.info("Saved GUI startup safety warning acknowledgement.");
        } catch (IOException exception) {
            LOGGER.warn("Failed to write GUI startup safety warning preference.", exception);
            showError(Messages.get("gui.dialog.preferencesWriteFailed"), exception.getMessage());
        }
    }

    /// Shows first-run notices and, when enabled in this build, starts application update checks once.
    /// This method must be called on the JavaFX application thread.
    public void showStartupActions() {
        if (closing || applicationUpdateSchedulingStarted) {
            return;
        }
        applicationUpdateSchedulingStarted = true;
        showStartupSafetyWarningIfNeeded();
        if (!closing) {
            loadHomeCatalog(CatalogRefresh.IF_STALE);
        }
        if (!closing && updateChecker.current().applicationUpdatesEnabled()) {
            applicationUpdateTimer.setCycleCount(Animation.INDEFINITE);
            applicationUpdateTimer.play();
            checkApplicationUpdateAutomatically(true);
        }
    }

    /// Attempts an automatic check without overlapping another workflow or owned dialog.
    /// Busy ticks and failures are not retried before the next timer tick. Preferences are
    /// reread for each attempt, and only startup attempts use the persisted success interval.
    ///
    /// @param startup whether the one-hour startup interval must be applied.
    private void checkApplicationUpdateAutomatically(boolean startup) {
        if (!updateChecker.current().applicationUpdatesEnabled() || closing || busy.get() || root.getScene() == null) {
            return;
        }
        @Nullable Window owner = root.getScene().getWindow();
        if (owner == null || !owner.isShowing()
                || Window.getWindows().stream().anyMatch(window -> window instanceof Stage stage
                        && stage.getOwner() == owner && stage.isShowing())) {
            return;
        }
        if (!updateChecker.source().isAvailable()) {
            LOGGER.debug("Skipping automatic application update check because the local manifest is absent.");
            return;
        }

        UpdateChannel channel;
        try {
            if (!preferences.readAutomaticUpdateChecksEnabled()) {
                return;
            }
            channel = preferences.readUpdateChannel(updateChecker.current().inferredChannel());
            if (startup && !applicationUpdateCheckDue(
                    preferences.readApplicationUpdateCheckedAt(channel),
                    Instant.now())) {
                return;
            }
        } catch (IOException exception) {
            LOGGER.warn("Failed to read automatic application update preferences.", exception);
            return;
        }

        Task<UpdateCheckResult> task = new Task<>() {
            /// Checks the selected update channel outside the JavaFX application thread.
            ///
            /// @return update check result.
            @Override
            protected UpdateCheckResult call() throws Exception {
                updateMessage(Messages.get("gui.progress.checkingForUpdates"));
                return updateChecker.check(channel);
            }
        };
        startBackgroundTask(task, result -> {
            if (closing) {
                return;
            }
            recordApplicationUpdateCheckSuccess(channel);
            if (result.status() == UpdateCheckResult.Status.UPDATE_AVAILABLE
                    && !isUpdateSkipped(Objects.requireNonNull(result.available()))) {
                handleAvailableUpdate(Objects.requireNonNull(result.available()));
            }
        }, failure -> {
            if (failure == null) {
                LOGGER.warn("Automatic application update check failed without an exception.");
            } else {
                LOGGER.warn("Automatic application update check failed.", failure);
            }
        });
    }

    /// Evaluates the one-hour startup application update check interval.
    ///
    /// @param checkedAt last successful check time, or null when unknown.
    /// @param now       current time.
    /// @return whether an automatic check is due.
    static boolean applicationUpdateCheckDue(@Nullable Instant checkedAt, Instant now) {
        return checkedAt == null
                || Duration.between(checkedAt, now).compareTo(APPLICATION_UPDATE_CHECK_INTERVAL) >= 0;
    }

    /// Creates the main layout.
    ///
    /// @return root layout.
    private BorderPane createRoot() {
        BorderPane pane = new BorderPane();
        pane.getStyleClass().add("app-root");
        pane.setTop(createHeader());
        pane.setCenter(createWorkflowScrollPane());
        pane.setBottom(createStatusBar());
        pane.addEventFilter(DragEvent.DRAG_OVER, event -> {
            var board = event.getDragboard();
            if (!busy.get() && !closing && board.hasFiles() && board.getFiles().size() == 1) {
                event.acceptTransferModes(TransferMode.COPY);
                event.consume();
            }
        });
        pane.addEventFilter(DragEvent.DRAG_DROPPED, event -> {
            var board = event.getDragboard();
            if (board.hasFiles()) {
                event.setDropCompleted(importDroppedFiles(board.getFiles()));
                event.consume();
            }
        });
        return pane;
    }

    /// Creates the scrollable workflow surface.
    ///
    /// @return workflow scroll pane.
    private MFXScrollPane createWorkflowScrollPane() {
        MFXScrollPane scrollPane = new MFXScrollPane(createWorkflow());
        scrollPane.setFitToWidth(true);
        scrollPane.setFitToHeight(true);
        scrollPane.getStyleClass().add("workflow-scroll-pane");
        return scrollPane;
    }

    /// Creates the window header.
    ///
    /// @return header node.
    private HBox createHeader() {
        Label title = localizedLabel("app.title");
        title.getStyleClass().add("app-title");

        settingsButton.setOnAction(_ -> showSettings());
        settingsButton.getStyleClass().add("header-button");
        settingsButton.setMinWidth(Region.USE_PREF_SIZE);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox titleRow = new HBox(16, createHeaderLogo(), title, spacer, settingsButton);
        titleRow.setAlignment(Pos.CENTER_LEFT);
        titleRow.getStyleClass().add("app-header");
        return titleRow;
    }

    /// Creates a fixed-height footer with status text and a compact progress indicator on one line.
    ///
    /// @return global status bar below the scrollable workflow.
    private HBox createStatusBar() {
        statusLabel.getStyleClass().add("app-status-text");
        statusLabel.setWrapText(false);
        statusLabel.setMinWidth(0);
        statusLabel.setMinHeight(20);
        statusLabel.setPrefHeight(20);
        statusLabel.setMaxHeight(20);
        statusLabel.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(statusLabel, Priority.ALWAYS);
        Tooltip statusTooltip = new Tooltip();
        statusTooltip.textProperty().bind(statusLabel.textProperty());
        statusTooltip.setWrapText(true);
        statusTooltip.setMaxWidth(520);
        statusLabel.setTooltip(statusTooltip);
        progressBar.setPrefWidth(180);
        progressBar.setMinWidth(180);
        progressBar.setMaxWidth(180);
        progressBar.setVisible(false);
        Label percent = new Label();
        percent.getStyleClass().add("phase-progress-percent");
        percent.setMinWidth(44);
        percent.setPrefWidth(44);
        percent.setMaxWidth(44);
        percent.textProperty().bind(Bindings.createStringBinding(
                () -> progressBar.getProgress() < 0 ? "" : percentText(progressBar.getProgress()),
                progressBar.progressProperty()));
        HBox progress = new HBox(10, progressBar, percent);
        progress.setAlignment(Pos.CENTER_LEFT);
        progress.setMinWidth(Region.USE_PREF_SIZE);
        progress.setMaxWidth(Region.USE_PREF_SIZE);
        progress.visibleProperty().bind(progressBar.visibleProperty());
        pauseDownloadButton.getStyleClass().add("status-action-button");
        pauseDownloadButton.setText(Messages.get("gui.button.pauseDownload"));
        pauseDownloadButton.setVisible(false);
        pauseDownloadButton.setManaged(false);
        pauseDownloadButton.setOnAction(_ -> toggleDownloadPause());
        HBox status = new HBox(16, statusLabel, progress, pauseDownloadButton);
        status.setAlignment(Pos.CENTER_LEFT);
        status.getStyleClass().add("app-status-bar");
        status.setMinWidth(0);
        status.setMinHeight(32);
        status.setPrefHeight(32);
        status.setMaxHeight(32);
        return status;
    }

    /// Creates the logo node shown beside the application title.
    ///
    /// @return header logo node.
    private static Node createHeaderLogo() {
        @Nullable URL logoResource = MainWindow.class.getResource(HEADER_LOGO_RESOURCE);
        if (logoResource == null) {
            LOGGER.warn("Header logo resource is missing: {}", HEADER_LOGO_RESOURCE);
            return new Region();
        }

        Image image = new Image(logoResource.toExternalForm());
        if (image.isError()) {
            @Nullable Throwable failure = image.getException();
            if (failure == null) {
                LOGGER.warn("Header logo could not be loaded: {}", HEADER_LOGO_RESOURCE);
            } else {
                LOGGER.warn("Header logo could not be loaded: " + HEADER_LOGO_RESOURCE, failure);
            }
            return new Region();
        }

        ImageView logo = new ImageView(image);
        logo.getStyleClass().add("app-logo");
        logo.setFitWidth(HEADER_LOGO_SIZE);
        logo.setFitHeight(HEADER_LOGO_SIZE);
        logo.setPreserveRatio(true);
        logo.setSmooth(true);
        return logo;
    }

    /// Creates the guided workflow controls.
    ///
    /// @return workflow node.
    private SplitPane createWorkflow() {
        downloadOsButton.setOnAction(_ -> downloadSelectedImage());

        localImageButton.setOnAction(_ -> {
            if (localImageInProgress) {
                localImageCancellationRequested = true;
                localImageButton.setDisable(true);
                @Nullable Thread thread = currentBackgroundThread;
                if (thread != null) {
                    thread.interrupt();
                }
            } else {
                chooseLocalImage();
            }
        });

        storageButton.setOnAction(_ -> goToStep(WizardStep.TARGET));
        reviewButton.setOnAction(_ -> goToStep(WizardStep.REVIEW));
        refreshDevices.setOnAction(_ -> chooseStorage());

        flashButton.setOnAction(_ -> flash());
        targetConfirmed.textProperty().bind(Messages.binding("gui.wizard.targetChecked"));
        targetConfirmed.setOnAction(_ -> refreshState());
        cancelFlashButton.setOnAction(_ -> requestFlashCancellation());

        localImageButton.getStyleClass().add("secondary-action-button");
        flashButton.getStyleClass().add("primary-action-button");
        cancelFlashButton.getStyleClass().add("cancel-flash-button");
        storageButton.getStyleClass().add("step-button");
        downloadOsButton.getStyleClass().add("header-button");
        downloadOsButton.managedProperty().bind(downloadOsButton.visibleProperty());

        phaseProgressBox.getStyleClass().add("phase-progress-box");
        phaseProgressBox.setVisible(false);
        phaseProgressBox.setManaged(false);
        phaseProgressBox.setFillWidth(true);
        phaseProgressBox.setMaxWidth(Double.MAX_VALUE);

        catalogSurface.getStyleClass().add("catalog-surface");
        catalogSurface.setMinHeight(110);
        VBox.setVgrow(catalogSurface, Priority.ALWAYS);
        catalogSurface.getChildren().setAll(loadingView(localizedLabel("gui.progress.loadingCatalog")));

        reviewButton.getStyleClass().add("step-button");
        refreshDevices.getStyleClass().add("header-button");
        imagePage.getChildren().setAll(catalogSurface, wizardActions(localImageButton, downloadOsButton, storageButton));
        targetTitle.getStyleClass().add("step-title");
        Region targetHeaderSpacer = new Region();
        HBox.setHgrow(targetHeaderSpacer, Priority.ALWAYS);
        HBox targetHeader = new HBox(10, targetTitle, targetHeaderSpacer, refreshDevices);
        targetHeader.setAlignment(Pos.CENTER_LEFT);
        deviceSurface.setAlignment(Pos.TOP_LEFT);
        deviceSurface.setMinHeight(Region.USE_PREF_SIZE);
        ScrollPane devices = wizardPageScroll(deviceSurface);
        devices.getStyleClass().add("device-scroll");
        VBox.setVgrow(targetBody, Priority.ALWAYS);
        VBox.setVgrow(reviewBody, Priority.ALWAYS);
        targetBody.getChildren().setAll(targetHeader, devices);
        targetPage.getChildren().setAll(targetBody, wizardActions(backButton(WizardStep.IMAGE), reviewButton));
        reviewPage.setAlignment(Pos.TOP_LEFT);

        VBox rail = new VBox(2,
                stepButton(WizardStep.IMAGE, "gui.wizard.image", osValue),
                stepButton(WizardStep.TARGET, "gui.wizard.target", storageValue),
                stepButton(WizardStep.REVIEW, "gui.wizard.review", null));
        rail.getStyleClass().add("wizard-rail");
        StackPane pages = new StackPane(imagePage, targetPage, reviewPage, createActiveFlashBox());
        pages.setMinWidth(540);
        pages.setPadding(new Insets(0, 0, 0, 12));
        for (Node page : pages.getChildren()) {
            page.managedProperty().bind(page.visibleProperty());
        }
        SplitPane workflow = new SplitPane(rail, pages);
        SplitPane.setResizableWithParent(rail, false);
        workflow.setDividerPositions(0.23);
        workflow.getStyleClass().add("workflow");
        return workflow;
    }

    /// Keeps overflowing page content scrollable without moving the bottom actions.
    private static ScrollPane wizardPageScroll(Node content) {
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setFitToHeight(true);
        scroll.setMinHeight(0);
        scroll.setPrefViewportHeight(160);
        scroll.getStyleClass().add("wizard-page-scroll");
        VBox.setVgrow(scroll, Priority.ALWAYS);
        return scroll;
    }

    /// Keeps the optional leading action on the left and groups the remaining actions on the right.
    private static HBox wizardActions(@Nullable Node leading, Node... trailing) {
        HBox bar = new HBox(8);
        bar.setAlignment(Pos.CENTER_LEFT);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        if (leading != null) {
            bar.getChildren().add(leading);
        }
        bar.getChildren().add(spacer);
        bar.getChildren().addAll(trailing);
        return bar;
    }

    /// Returns to the preceding page without changing the selected image or device.
    private Button backButton(WizardStep previous) {
        Button back = localizedButton("gui.wizard.back");
        back.getStyleClass().add("header-button");
        back.disableProperty().bind(busy);
        back.setOnAction(_ -> goToStep(previous));
        return back;
    }

    /// Builds a backward navigation entry with an optional selection summary.
    private Button stepButton(WizardStep destination, String key, @Nullable Label detail) {
        Label number = new Label(Integer.toString(destination.ordinal() + 1));
        number.getStyleClass().add("wizard-number");
        Label title = localizedLabel(key);
        VBox labels = new VBox(2, title);
        labels.setMinWidth(0);
        labels.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(labels, Priority.ALWAYS);
        if (detail != null) {
            detail.getStyleClass().add("wizard-detail");
            detail.setMinWidth(0);
            detail.visibleProperty().bind(detail.textProperty().isNotEmpty());
            detail.managedProperty().bind(detail.visibleProperty());
            Tooltip tooltip = new Tooltip();
            tooltip.textProperty().bind(detail.textProperty());
            detail.setTooltip(tooltip);
            labels.getChildren().add(detail);
        }
        HBox graphic = new HBox(8, number, labels);
        graphic.setAlignment(Pos.CENTER_LEFT);
        graphic.setMinWidth(0);
        graphic.setMaxHeight(Region.USE_PREF_SIZE);
        Button button = new Button("", graphic);
        button.accessibleTextProperty().bind(title.textProperty());
        button.getStyleClass().add("wizard-step");
        button.setMinWidth(0);
        button.setMaxWidth(Double.MAX_VALUE);
        button.setOnAction(_ -> goToStep(destination));
        stepButtons.add(button);
        return button;
    }

    /// Navigation never writes; the review page owns the only destructive action.
    private void goToStep(WizardStep destination) {
        if (busy.get() || destination == step
                || destination == WizardStep.TARGET && !canChooseTarget()
                || destination == WizardStep.REVIEW && (step != WizardStep.TARGET || !canFlash())) {
            return;
        }
        boolean forward = destination.ordinal() > step.ordinal();
        finishStepTransition();
        step = destination;
        showingResult = false;
        if (step == WizardStep.REVIEW) {
            showWriteReview();
        }
        refreshState();
        if (!Platform.getPreferences().isReducedMotion()) {
            animateStepEntrance(switch (step) {
                case IMAGE -> catalogSurface;
                case TARGET -> targetBody;
                case REVIEW -> reviewBody;
            }, forward);
        }
        if (step == WizardStep.TARGET && deviceSurface.getChildren().isEmpty()) {
            chooseStorage();
        }
    }

    /// Reveals only the incoming body; layout and navigation stay at their final positions.
    private void animateStepEntrance(Node body, boolean forward) {
        transitioningBody = body;
        body.setTranslateX(forward ? 8 : -8);
        body.setOpacity(0);
        stepTransition.getKeyFrames().setAll(new KeyFrame(javafx.util.Duration.millis(150),
                new KeyValue(body.translateXProperty(), 0, Interpolator.EASE_OUT),
                new KeyValue(body.opacityProperty(), 1, Interpolator.EASE_OUT)));
        stepTransition.playFromStart();
    }

    /// Leaves the previous body ready to display again, even between animation pulses.
    private void finishStepTransition() {
        stepTransition.stop();
        if (transitioningBody != null) {
            transitioningBody.setTranslateX(0);
            transitioningBody.setOpacity(1);
            transitioningBody = null;
        }
    }

    /// Displays the exact destination and overwrite warning before enabling a write.
    private void showWriteReview() {
        FlashTarget target = Objects.requireNonNull(state.target());
        targetConfirmed.setSelected(false);
        Label title = localizedLabel("gui.dialog.confirmFlash.header");
        title.getStyleClass().add("step-title");
        Label warning = localizedLabel(target.isFastbootDevice()
                ? "gui.dialog.confirmFlash.fastbootWarning" : "gui.dialog.confirmFlash.storageWarning");
        warning.getStyleClass().add("confirmation-warning");
        warning.setWrapText(true);
        HBox writeActions = new HBox(12, targetConfirmed, flashButton);
        writeActions.setAlignment(Pos.CENTER_RIGHT);
        VBox footer = new VBox(8, warning, wizardActions(backButton(WizardStep.TARGET), writeActions));
        footer.getStyleClass().add("write-review-footer");
        reviewBody.getChildren().setAll(title, wizardPageScroll(flashConfirmationContent(target)));
        reviewPage.getChildren().setAll(reviewBody, footer);
    }


    /// Creates the flash-only surface used while a write operation is active.
    ///
    /// @return active flash surface.
    private VBox createActiveFlashBox() {
        activeFlashBox.getStyleClass().add("active-flash-box");
        activeFlashBox.setAlignment(Pos.TOP_CENTER);
        activeFlashBox.setFillWidth(true);
        activeFlashBox.setMaxWidth(Double.MAX_VALUE);
        activeFlashBox.setVisible(false);
        activeFlashBox.setManaged(false);

        GridPane summary = new GridPane();
        summary.getStyleClass().add("active-flash-summary");
        summary.setHgap(14);
        summary.setVgap(8);
        summary.setMaxWidth(Double.MAX_VALUE);
        addActiveFlashSummaryRow(summary, 0, "gui.dialog.confirmFlash.manufacturer", activeManufacturerValue);
        addActiveFlashSummaryRow(summary, 1, "gui.dialog.confirmFlash.board", activeBoardValue);
        addActiveFlashSummaryRow(summary, 2, "gui.dialog.confirmFlash.imageSource", activeImageValue);
        addActiveFlashSummaryRow(summary, 3, "gui.dialog.confirmFlash.target", activeTargetValue);

        HBox actions = new HBox(cancelFlashButton);
        actions.getStyleClass().add("active-flash-actions");
        actions.setAlignment(Pos.CENTER_RIGHT);
        actions.setMaxWidth(Double.MAX_VALUE);

        activeFlashBox.getChildren().setAll(summary, phaseProgressBox, actions);
        return activeFlashBox;
    }

    /// Adds one active-flash summary row.
    ///
    /// @param summary summary grid.
    /// @param row row index.
    /// @param titleKey localized title key.
    /// @param value summary value label.
    private static void addActiveFlashSummaryRow(GridPane summary, int row, String titleKey, Label value) {
        Label title = localizedLabel(titleKey);
        title.getStyleClass().add("active-flash-summary-title");

        value.getStyleClass().add("active-flash-summary-value");
        value.setMinWidth(0);
        value.setWrapText(true);
        value.setMaxWidth(Double.MAX_VALUE);

        summary.add(title, 0, row);
        summary.add(value, 1, row);
        GridPane.setHgrow(value, Priority.ALWAYS);
        GridPane.setFillWidth(value, true);
    }


    /// Creates a label bound to a localized message.
    ///
    /// @param key message key.
    /// @return localized label.
    private static Label localizedLabel(String key) {
        Label label = new Label();
        label.textProperty().bind(Messages.binding(key));
        return label;
    }

    /// Creates a button bound to a localized message.
    ///
    /// @param key message key.
    /// @return localized button.
    private static MFXButton localizedButton(String key) {
        MFXButton button = new MFXButton();
        button.textProperty().bind(Messages.binding(key));
        return button;
    }

    /// Creates a MaterialFX-styled selection list.
    ///
    /// @param <T> item type.
    /// @return selection list view.
    private static <T> MFXLegacyListView<T> selectionListView() {
        MFXLegacyListView<T> listView = new MFXLegacyListView<>();
        listView.getStyleClass().add("selection-list-view");
        listView.setEffect(null);
        listView.setMinSize(SELECTION_LIST_WIDTH, SELECTION_LIST_HEIGHT);
        listView.setPrefSize(SELECTION_LIST_WIDTH, SELECTION_LIST_HEIGHT);
        listView.setMaxSize(SELECTION_LIST_WIDTH, SELECTION_LIST_HEIGHT);
        return listView;
    }

    /// Creates the resizable image list used in the main window.
    static ListView<ImageEntry> catalogListView() {
        ListView<ImageEntry> listView = new ListView<>();
        listView.getStyleClass().add("catalog-list-view");
        listView.setMinSize(0, 80);
        listView.setPrefSize(SELECTION_LIST_WIDTH, SELECTION_LIST_HEIGHT);
        listView.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        return listView;
    }

    /// Wraps a selection list with a search field.
    ///
    /// Filtering keeps the item the user chose when it is still visible and clears the selection
    /// otherwise. The selection is captured before the predicate changes, because the selection
    /// model adjusts to the rebuilt item list synchronously and would otherwise report the item
    /// that happened to land on the selected index.
    ///
    /// @param header header text.
    /// @param listView selection list view.
    /// @param items source items.
    /// @param matcher item matcher receiving a normalized query.
    /// @param <T> item type.
    /// @return searchable selection content.
    static <T> Node searchableSelectionContent(
            String header,
            ListView<T> listView,
            List<T> items,
            BiPredicate<T, String> matcher) {
        TextField searchField = selectionSearchField();

        FilteredList<T> filteredItems = new FilteredList<>(FXCollections.observableArrayList(items));
        listView.setItems(filteredItems);
        Runnable refresh = () -> {
            String query = normalizeSearchQuery(searchField.getText());
            @Nullable T selected = listView.getSelectionModel().getSelectedItem();
            filteredItems.setPredicate(item -> query.isEmpty() || matcher.test(item, query));
            // Filtering never selects an item on the user's behalf: it either restores the item the
            // user chose or drops the selection, so the dialog cannot confirm a hidden item or one
            // that the rebuild pushed onto the selected index.
            if (selected != null && filteredItems.contains(selected)) {
                listView.getSelectionModel().select(selected);
            } else {
                listView.getSelectionModel().clearSelection();
            }
        };
        searchField.textProperty().addListener((_, _, _) -> refresh.run());

        BooleanBinding listEmpty = Bindings.isEmpty(filteredItems);
        StackPane listArea = selectionEmptyState(listView, listEmpty);
        Label selectHint = selectionRequiredHint(selectionCanConfirm(listView).not(), listEmpty);
        VBox content = new VBox(10, selectionHeaderRow(header, searchField), listArea, selectHint);
        content.setMinWidth(SELECTION_LIST_WIDTH);
        content.setPrefWidth(SELECTION_LIST_WIDTH);
        content.setMaxWidth(SELECTION_LIST_WIDTH);
        content.setPadding(new Insets(0.0, 0.0, SELECTION_CONTENT_BOTTOM_INSET, 0.0));
        content.getStyleClass().add("selection-content");
        VBox.setVgrow(listArea, Priority.NEVER);
        return content;
    }

    /// Returns whether the list has a selection to confirm.
    static BooleanBinding selectionCanConfirm(ListView<?> listView) {
        return listView.getSelectionModel().selectedItemProperty().isNotNull();
    }

    /// Creates the hint shown while a selection dialog has items but no confirmable selection.
    ///
    /// @param noSelection whether nothing confirmable is selected.
    /// @param noItems whether the filtered view has no items at all.
    /// @return hint label.
    private static Label selectionRequiredHint(ObservableBooleanValue noSelection, ObservableBooleanValue noItems) {
        Label hint = new Label();
        hint.textProperty().bind(Messages.binding("gui.search.selectRequired"));
        hint.getStyleClass().add("selection-required-hint");
        hint.setMinHeight(SELECTION_HINT_HEIGHT);
        hint.setPrefHeight(SELECTION_HINT_HEIGHT);
        hint.setMaxHeight(SELECTION_HINT_HEIGHT);
        hint.visibleProperty().bind(Bindings.createBooleanBinding(
                () -> noSelection.get() && !noItems.get(),
                noSelection,
                noItems));
        return hint;
    }

    /// Wraps a selection control with a hint shown while it has no items.
    ///
    /// The overlay also works with MaterialFX legacy lists, which ignore their placeholder.
    ///
    /// @param selectionView selection list view.
    /// @param empty whether the view currently has no items.
    /// @return container holding the selection view and the empty-state hint.
    private static StackPane selectionEmptyState(ListView<?> selectionView, ObservableBooleanValue empty) {
        Label title = new Label();
        title.textProperty().bind(Messages.binding("gui.search.noMatch"));
        title.getStyleClass().add("selection-empty-title");

        Label hint = new Label();
        hint.textProperty().bind(Messages.binding("gui.search.noMatchHint"));
        hint.getStyleClass().add("selection-empty-hint");

        VBox message = new VBox(6.0, title, hint);
        message.setAlignment(Pos.CENTER);
        message.setMouseTransparent(true);
        message.visibleProperty().bind(empty);

        StackPane area = new StackPane(selectionView, message);
        area.setMinSize(selectionView.getMinWidth(), selectionView.getMinHeight());
        area.setPrefSize(selectionView.getPrefWidth(), selectionView.getPrefHeight());
        area.setMaxSize(selectionView.getMaxWidth(), selectionView.getMaxHeight());
        return area;
    }

    /// Creates the search field used by selection dialogs.
    ///
    /// @return selection search field.
    private static TextField selectionSearchField() {
        TextField searchField = new TextField();
        searchField.promptTextProperty().bind(Messages.binding("gui.search.placeholder"));
        searchField.setMinWidth(320.0);
        searchField.setPrefWidth(320.0);
        searchField.setMaxWidth(320.0);
        searchField.setMinHeight(36.0);
        searchField.setPrefHeight(36.0);
        searchField.setMaxHeight(36.0);
        searchField.getStyleClass().add("selection-search");
        return searchField;
    }

    /// Creates a header row with the title on the left and search field on the right.
    ///
    /// @param header header text.
    /// @param searchField search field.
    /// @return header row.
    private static HBox selectionHeaderRow(String header, TextField searchField) {
        Label title = new Label(header);
        title.getStyleClass().add("selection-dialog-title");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox row = new HBox(16, title, spacer, searchField);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setMinWidth(SELECTION_LIST_WIDTH);
        row.setPrefWidth(SELECTION_LIST_WIDTH);
        row.setMaxWidth(SELECTION_LIST_WIDTH);
        row.getStyleClass().add("selection-dialog-header-row");
        return row;
    }

    /// Builds a single-selection catalog filter with an unrestricted first option.
    private static MFXComboBox<FilterChoice> catalogFilter(String id, String labelKey, String allKey,
            Function<String, String> displayName) {
        MFXComboBox<FilterChoice> filter = new MFXComboBox<>();
        filter.setAllowEdit(false);
        filter.getSelectionModel().setAllowsMultipleSelection(false);
        filter.setId(id);
        filter.setAccessibleText(Messages.get(labelKey));
        filter.setPrefWidth(155);
        filter.setMaxWidth(155);
        filter.getItems().add(new FilterChoice(null));
        filter.setConverter(new StringConverter<>() {
            /// Displays the filter label without changing its metadata value.
            @Override
            public String toString(@Nullable FilterChoice choice) {
                return choice == null || choice.value() == null ? Messages.get(allKey) : displayName.apply(choice.value());
            }

            /// Returns the unchanged value for this non-editable selector.
            @Override
            public FilterChoice fromString(String value) {
                for (FilterChoice choice : filter.getItems()) {
                    if (toString(choice).equals(value)) {
                        return choice;
                    }
                }
                return filter.getItems().getFirst();
            }
        });
        filter.selectFirst();
        filter.setText(Messages.get(allKey));
        return filter;
    }

    /// A null value means unrestricted; an empty board ID means the image has no known board.
    ///
    /// @param value metadata value to match, or null for all values.
    @NotNullByDefault
    record FilterChoice(@Nullable String value) {
    }

    /// Returns the active metadata filter, or null for an unrestricted selection.
    private static @Nullable String filterValue(MFXComboBox<FilterChoice> filter) {
        @Nullable FilterChoice selected = filter.getSelectedItem();
        return selected == null ? null : selected.value();
    }

    /// Keeps the active constraint visible even when a search temporarily yields no matches.
    private static void updateFilterOptions(MFXComboBox<FilterChoice> filter, Set<String> values, @Nullable String active) {
        if (active != null) {
            values.add(active);
        }
        var choices = new ArrayList<FilterChoice>();
        choices.add(new FilterChoice(null));
        values.forEach(value -> choices.add(new FilterChoice(value)));
        if (!filter.getItems().equals(choices)) {
            filter.getItems().setAll(choices);
            filter.selectItem(new FilterChoice(active));
        }
    }

    /// Wraps the image list with text search and optional hardware, supplier, variant, and writer filters.
    ///
    /// @param header header text.
    /// @param listView image list view.
    /// @param images source image entries.
    /// @param currentImage currently selected image.
    /// @param onSelection receives user selection changes, including a selection hidden by a filter.
    /// @return operating system selection content.
    static Node operatingSystemSelectionContent(
            String header,
            ListView<ImageEntry> listView,
            List<ImageEntry> images,
            @Nullable ImageEntry currentImage, Consumer<@Nullable ImageEntry> onSelection) {
        TextField searchField = selectionSearchField();
        searchField.promptTextProperty().bind(Messages.binding("gui.catalog.search"));
        var supplierFilter = catalogFilter("image-supplier-filter", "gui.image.supplier", "gui.image.allSuppliers",
                ManufacturerNames::displayName);
        var boardFilter = catalogFilter("image-board-filter", "gui.image.hardware", "gui.image.allHardware",
                MainWindow::boardDisplayName);
        var variantFilter = catalogFilter("image-variant-filter", "gui.image.variant",
                "gui.image.allVariants", Function.identity());
        CheckBox flashableOnly = new CheckBox();
        flashableOnly.getStyleClass().add("catalog-flashable-filter");
        flashableOnly.textProperty().bind(Messages.binding("gui.image.flashableOnly"));
        FlowPane filters = new FlowPane(8, 6, supplierFilter, boardFilter, variantFilter, flashableOnly);
        filters.setAlignment(Pos.CENTER_LEFT);
        filters.setMinWidth(0);
        HBox.setHgrow(filters, Priority.ALWAYS);
        Button reset = localizedButton("gui.catalog.resetFilters");
        reset.setId("catalog-reset-filters");
        reset.getStyleClass().add("header-button");
        reset.setMinWidth(Region.USE_PREF_SIZE);
        HBox filterRow = new HBox(12, filters, reset);
        filterRow.setAlignment(Pos.CENTER_LEFT);

        BooleanProperty rebuilding = new SimpleBooleanProperty();
        Consumer<@Nullable ImageEntry> refreshList = selected -> {
            if (rebuilding.get()) {
                return;
            }
            String query = normalizeSearchQuery(searchField.getText());
            @Nullable String board = filterValue(boardFilter);
            @Nullable String supplier = filterValue(supplierFilter);
            @Nullable String variant = filterValue(variantFilter);
            reset.setDisable(searchField.getText().isEmpty() && board == null && variant == null
                    && supplier == null && !flashableOnly.isSelected());
            var boards = new TreeSet<String>();
            var variants = new TreeSet<String>();
            var suppliers = new TreeSet<String>();
            var filtered = new ArrayList<ImageEntry>();
            for (ImageEntry image : images) {
                if (flashableOnly.isSelected() && !image.isFlashable()) {
                    continue;
                }
                boolean matchesImage = query.isEmpty() || imageMatches(image, query);
                boolean visible = false;
                for (ImageTarget target : image.targets()) {
                    if (!matchesImage && !imageTargetMatches(target, query)) {
                        continue;
                    }
                    boolean boardMatches = board == null || board.equals(target.board());
                    boolean variantMatches = variant == null || variant.equals(target.variant());
                    boolean supplierMatches = supplier == null || supplier.equals(target.manufacturer());
                    // Each menu ignores only its own constraint. Never combine associations from different targets.
                    if (variantMatches && supplierMatches) {
                        boards.add(target.board());
                    }
                    if (boardMatches && supplierMatches) {
                        variants.add(target.variant());
                    }
                    if (boardMatches && variantMatches) {
                        suppliers.add(target.manufacturer());
                    }
                    visible |= boardMatches && variantMatches && supplierMatches;
                }
                if (visible) {
                    filtered.add(image);
                }
            }
            // Only the initial population restores the current image. Later refreshes keep whatever
            // the user selected, so filtering never brings back an image the filter hid.
            rebuilding.set(true);
            try {
                updateFilterOptions(boardFilter, boards, board);
                updateFilterOptions(variantFilter, variants, variant);
                updateFilterOptions(supplierFilter, suppliers, supplier);
                listView.getItems().setAll(filtered);
                int index = selected == null ? -1 : filtered.indexOf(selected);
                if (index >= 0) {
                    listView.getSelectionModel().select(index);
                } else {
                    listView.getSelectionModel().clearSelection();
                }
            } finally {
                rebuilding.set(false);
            }
            if (selected != null && listView.getSelectionModel().getSelectedItem() == null) {
                onSelection.accept(null);
            }
        };

        InvalidationListener changed = _ -> refreshList.accept(listView.getSelectionModel().getSelectedItem());
        searchField.textProperty().addListener(changed);
        boardFilter.getSelectionModel().selection().addListener(changed);
        supplierFilter.getSelectionModel().selection().addListener(changed);
        variantFilter.getSelectionModel().selection().addListener(changed);
        flashableOnly.selectedProperty().addListener(changed);
        reset.setOnAction(_ -> {
            @Nullable ImageEntry selected = listView.getSelectionModel().getSelectedItem();
            rebuilding.set(true);
            try {
                searchField.clear();
                boardFilter.selectFirst();
                variantFilter.selectFirst();
                supplierFilter.selectFirst();
                flashableOnly.setSelected(false);
            } finally {
                rebuilding.set(false);
            }
            refreshList.accept(selected);
        });
        refreshList.accept(currentImage);
        listView.getSelectionModel().selectedItemProperty().addListener((_, _, selected) -> {
            if (!rebuilding.get()) {
                onSelection.accept(selected);
            }
        });

        StackPane listArea = selectionEmptyState(listView, Bindings.isEmpty(listView.getItems()));
        HBox heading = selectionHeaderRow(header, searchField);
        heading.setMinWidth(0);
        heading.setMaxWidth(Double.MAX_VALUE);
        VBox content = new VBox(8, heading, filterRow, listArea);
        VBox.setVgrow(listArea, Priority.ALWAYS);
        return content;
    }

    /// Normalizes search text for case-insensitive matching.
    ///
    /// @param text raw search text.
    /// @return normalized query.
    private static String normalizeSearchQuery(@Nullable String text) {
        return text == null ? "" : text.trim().toLowerCase(Locale.ROOT);
    }

    /// Loads the persisted GUI language preference unless a system property override is present.
    private void loadPreferredLocale() {
        if (hasLocaleSystemProperty()) {
            return;
        }

        try {
            @Nullable Locale locale = preferences.readLocale();
            if (locale != null) {
                Messages.setLocale(locale);
            }
        } catch (IOException exception) {
            LOGGER.debug("Failed to read GUI preferences.", exception);
            // The UI can still run with the default locale.
        }
    }

    /// Shows the editable GUI settings.
    private void showSettings() {
        boolean automaticUpdateChecks = true;
        UpdateChannel updateChannel = updateChecker.current().inferredChannel();
        try {
            automaticUpdateChecks = preferences.readAutomaticUpdateChecksEnabled();
            updateChannel = preferences.readUpdateChannel(updateChecker.current().inferredChannel());
        } catch (IOException exception) {
            LOGGER.warn("Failed to read application update preferences.", exception);
        }

        SettingsDialog settings = new SettingsDialog(
                Messages.locale(),
                updateChecker.current(),
                updateChecker.source(),
                automaticUpdateChecks,
                updateChannel,
                busy.getReadOnlyProperty());
        if (updateChecker.current().applicationUpdatesEnabled()) {
            settings.applicationUpdateButton().setOnAction(_ -> checkApplicationUpdate(settings));
        }
        Parent metadataActions = settings.metadataUpdateButton().getParent();
        metadataActions.disableProperty().bind(catalogTask.isNotNull());
        settings.metadataUpdateButton().setOnAction(_ -> updateRepository(settings));
        boolean accepted;
        try {
            accepted = showConfirmationDialog(
                    Messages.get("gui.settings.title"),
                    Messages.get("gui.settings.title"),
                    settings.root(),
                    "gui.settings.save",
                    "material-settings-dialog",
                    null,
                    null);
        } finally {
            metadataActions.disableProperty().unbind();
            settings.root().disableProperty().unbind();
        }
        if (!accepted) {
            return;
        }

        Locale locale = settings.selectedLocale();
        try {
            if (updateChecker.current().applicationUpdatesEnabled()) {
                preferences.writeSettings(
                        locale,
                        settings.automaticUpdateChecksEnabled(),
                        settings.selectedUpdateChannel());
            } else {
                preferences.writeLocale(locale);
            }
            if (!locale.getLanguage().equals(Messages.locale().getLanguage())) {
                Messages.setLocale(locale);
            }
            LOGGER.atInfo().log(() -> "Saved GUI settings. locale=" + locale);
        } catch (IOException exception) {
            LOGGER.warn("Failed to write GUI preferences.", exception);
            showError(Messages.get("gui.dialog.preferencesWriteFailed"), exception.getMessage());
        }
    }

    /// Returns whether locale was explicitly configured with a JVM property.
    ///
    /// @return whether the locale system property is present.
    private static boolean hasLocaleSystemProperty() {
        @Nullable String configuredLocale = System.getProperty(Messages.LOCALE_PROPERTY);
        return configuredLocale != null && !configuredLocale.isBlank();
    }

    /// Checks the configured manifest for a newer application build.
    ///
    /// @param settings active settings dialog.
    private void checkApplicationUpdate(SettingsDialog settings) {
        if (!updateChecker.current().applicationUpdatesEnabled() || busy.get() || closing) {
            return;
        }
        settings.applicationUpdateStarted();
        UpdateChannel channel = settings.selectedUpdateChannel();
        Task<UpdateCheckResult> task = new Task<>() {
            /// Reads and compares the update manifest outside the JavaFX application thread.
            ///
            /// @return update check result.
            @Override
            protected UpdateCheckResult call() throws Exception {
                updateMessage(Messages.get("gui.progress.checkingForUpdates"));
                return updateChecker.check(channel);
            }
        };

        startBackgroundTask(task, result -> {
            recordApplicationUpdateCheckSuccess(channel);
            boolean updateAvailable = result.status() == UpdateCheckResult.Status.UPDATE_AVAILABLE;
            String message = updateAvailable
                    ? Messages.get(
                            "gui.settings.updateAvailable",
                            Objects.requireNonNull(result.available()).version(),
                            result.current().version())
                    : result.status() == UpdateCheckResult.Status.NO_COMPATIBLE_UPDATE
                            ? Messages.get("gui.settings.noCompatibleUpdate",
                                    Objects.requireNonNull(result.available()).version())
                            : Messages.get("gui.settings.upToDate", result.current().version());
            settings.applicationUpdateFinished(updateAvailable, message);
            if (updateAvailable) {
                handleAvailableUpdate(Objects.requireNonNull(result.available()));
            }
        }, failure -> settings.applicationUpdateFailed(
                failure == null || failure.getMessage() == null
                        ? Messages.get("gui.settings.updateCheckFailed")
                        : failure.getMessage()));
    }

    /// Records a successful application update check without failing the completed check.
    private void recordApplicationUpdateCheckSuccess(UpdateChannel channel) {
        try {
            preferences.writeApplicationUpdateCheckedAt(channel, Instant.now());
        } catch (IOException exception) {
            LOGGER.warn("Failed to persist the application update check time.", exception);
        }
    }

    /// Returns whether the user skipped one available release.
    ///
    /// @param release available release.
    /// @return whether the release should be suppressed during automatic checks.
    private boolean isUpdateSkipped(UpdateRelease release) {
        try {
            return preferences.isUpdateSkipped(release);
        } catch (IOException exception) {
            LOGGER.warn("Failed to read the skipped application update.", exception);
            return false;
        }
    }

    /// Prompts for an available release and applies the selected action.
    ///
    /// @param release available release.
    private void handleAvailableUpdate(UpdateRelease release) {
        UpdatePackageManager packageManager = updatePackageManager;
        boolean installerAvailable = packageManager != null && packageManager.artifactFor(release) != null;
        UpdateDecision decision = showAvailableUpdateDialog(release, installerAvailable);
        if (decision == UpdateDecision.INSTALL) {
            if (packageManager == null) {
                showError(
                        Messages.get("gui.dialog.updateFailed"),
                        Messages.get("gui.dialog.updateAvailable.noPlatformInstaller"));
                return;
            }
            prepareAndInstallUpdate(packageManager, release);
            return;
        }
        if (decision == UpdateDecision.SKIP) {
            try {
                preferences.writeSkippedUpdate(release);
                LOGGER.atInfo().log(() -> "Skipped application update. channel="
                        + release.channel().token()
                        + ", version="
                        + release.version());
            } catch (IOException exception) {
                LOGGER.warn("Failed to persist the skipped application update.", exception);
                showError(Messages.get("gui.dialog.preferencesWriteFailed"), exception.getMessage());
            }
        }
    }

    /// Retrieves, verifies, and starts the installer for one release.
    ///
    /// @param packageManager update package preparation service.
    /// @param release        selected release.
    private void prepareAndInstallUpdate(UpdatePackageManager packageManager, UpdateRelease release) {
        Task<PreparedUpdate> task = new Task<>() {
            /// Prepares the selected update outside the JavaFX application thread.
            ///
            /// @return verified prepared update.
            @Override
            protected PreparedUpdate call() throws Exception {
                updateMessage(Messages.get("gui.progress.preparingApplicationUpdate"));
                PreparedUpdate prepared = packageManager.prepare(release, progress -> {
                    updateProgress(progress.currentBytes(), progress.totalBytes());
                    updateMessage(Messages.get("gui.progress.preparingApplicationUpdate"));
                });
                UpdateInstaller.launch(prepared);
                return prepared;
            }
        };
        startBackgroundTask(task, Messages.get("gui.dialog.updateFailed"), prepared -> {
            LOGGER.atInfo().log(() -> "Started application update installer. package=" + prepared.packageFile());
            Platform.exit();
        });
    }

    /// Starts a repository metadata update from the settings dialog.
    ///
    /// @param settings active settings dialog.
    private void updateRepository(SettingsDialog settings) {
        if (busy.get() || closing) {
            return;
        }
        settings.metadataUpdateStarted();
        Task<OperationResult> task = new Task<>() {
            /// Updates local repository metadata outside the JavaFX application thread.
            ///
            /// @return update result.
            @Override
            protected OperationResult call() throws Exception {
                updateMessage(Messages.get("gui.progress.updatingMetadata"));
                return services.repository().update(LoggingProgressReporter.wrap(event -> {
                    updateMessage(event.message());
                    @Nullable Long currentBytes = event.currentBytes();
                    @Nullable Long totalBytes = event.totalBytes();
                    if (currentBytes != null && totalBytes != null && totalBytes > 0L) {
                        updateProgress(currentBytes, totalBytes);
                    }
                }, LOGGER));
            }
        };

        startBackgroundTask(task, result -> {
            if (result.success()) {
                recordMetadataUpdateSuccess();
                state = new WizardState(null, null, null);
                refreshState();
            }
            loadHomeCatalog(CatalogRefresh.CACHE_ONLY);
            settings.metadataUpdateFinished(result.success(), result.message());
        }, failure -> {
            loadHomeCatalog(CatalogRefresh.CACHE_ONLY);
            settings.metadataUpdateFinished(false, failure == null || failure.getMessage() == null
                    ? Messages.get("gui.dialog.metadataUpdateFailed") : failure.getMessage());
        });
    }

    /// Records a successful metadata update without failing the completed update.
    private void recordMetadataUpdateSuccess() {
        try {
            preferences.writeMetadataUpdatedAt(Instant.now());
        } catch (IOException exception) {
            LOGGER.warn("Failed to persist the metadata update time.", exception);
        }
    }

    /// Returns whether cached metadata should be refreshed automatically.
    ///
    /// @return whether an automatic update is due.
    private boolean automaticMetadataUpdateDue() {
        try {
            return metadataUpdateDue(preferences.readMetadataUpdatedAt(), Instant.now())
                    && automaticMetadataUpdateAttempted.compareAndSet(false, true);
        } catch (IOException exception) {
            LOGGER.warn("Failed to read the metadata update time; scheduling an automatic update.", exception);
            return automaticMetadataUpdateAttempted.compareAndSet(false, true);
        }
    }

    /// Evaluates the automatic metadata update interval.
    ///
    /// @param updatedAt last successful update time, or null when unknown.
    /// @param now current time.
    /// @return whether an automatic update is due.
    static boolean metadataUpdateDue(@Nullable Instant updatedAt, Instant now) {
        return updatedAt == null
                || Duration.between(updatedAt, now).compareTo(METADATA_AUTO_UPDATE_INTERVAL) >= 0;
    }

    /// Repository policy for opening, retrying, or reloading the homepage catalog.
    @NotNullByDefault
    private enum CatalogRefresh {
        IF_STALE, FORCE, CACHE_ONLY
    }

    /// Loads the homepage independently of foreground work.
    private void loadHomeCatalog(CatalogRefresh refresh) {
        if (closing || catalogTask.get() != null) {
            return;
        }
        Task<CatalogLoadResult> task = new Task<>() {
            /// Loads the image catalog outside the JavaFX application thread.
            ///
            /// @return catalog load result.
            @Override
            protected CatalogLoadResult call() throws Exception {
                boolean hasLocalMetadata = services.repository().hasLocalMetadata();
                if (refresh == CatalogRefresh.FORCE || refresh == CatalogRefresh.IF_STALE && (!hasLocalMetadata || automaticMetadataUpdateDue())) {
                    // File identification must not read a checkout while the updater is modifying it.
                    try {
                        localCatalog = services.images().listImages();
                    } catch (IOException exception) {
                        LOGGER.warn("Could not read the existing catalog before refreshing metadata.", exception);
                    }
                    LOGGER.atInfo().log(() -> hasLocalMetadata
                            ? "Local repository metadata is stale; updating before image selection."
                            : "Local repository metadata is missing; updating before image selection.");
                    updateMessage(Messages.get("gui.progress.updatingMetadata"));
                    try {
                        OperationResult result = services.repository().update(LoggingProgressReporter.wrap(event -> {
                            updateMessage(event.message());
                            @Nullable Long currentBytes = event.currentBytes();
                            @Nullable Long totalBytes = event.totalBytes();
                            if (currentBytes != null && totalBytes != null && totalBytes > 0L) {
                                updateProgress(currentBytes, totalBytes);
                            }
                        }, LOGGER));
                        if (result.success()) {
                            recordMetadataUpdateSuccess();
                        } else if (!hasLocalMetadata) {
                            throw new IOException(result.message());
                        } else {
                            LOGGER.warn("Automatic metadata update failed; continuing with cached metadata. message={}",
                                    result.message());
                        }
                    } catch (IOException exception) {
                        if (!hasLocalMetadata) {
                            throw exception;
                        }
                        LOGGER.warn("Automatic metadata update failed; continuing with cached metadata.", exception);
                    }
                    updateProgress(ProgressBar.INDETERMINATE_PROGRESS, 1.0);
                }
                updateMessage(Messages.get("gui.progress.loadingCatalog"));
                var catalog = services.images().listImages();
                var images = catalog.browsableImages();
                localCatalog = catalog;
                return new CatalogLoadResult(images, imageCacheStatuses(images));
            }
        };

        displayedCatalog = null;
        catalogList = null;
        catalogTask.set(task);
        Label loading = new Label(Messages.get("gui.progress.loadingCatalog"));
        task.messageProperty().addListener((_, _, message) -> loading.setText(message));
        catalogSurface.getChildren().setAll(loadingView(loading));
        task.setOnSucceeded(_ -> {
            if (catalogTask.get() == task) {
                catalogTask.set(null);
                showHomeCatalog(task.getValue());
            }
        });
        task.setOnFailed(_ -> {
            if (catalogTask.get() == task) {
                catalogTask.set(null);
                Throwable failure = task.getException();
                LOGGER.warn("Could not load the homepage catalog.", failure);
                showCatalogNotice(Messages.get("gui.dialog.imageError") + ": " + failure.getLocalizedMessage());
            }
        });
        Thread.ofPlatform().daemon().name("ruyi-home-catalog").start(task);
    }

    /// Displays catalog errors and empty states without interrupting local-file work.
    private void showCatalogNotice(String message) {
        Label label = new Label(message);
        label.setWrapText(true);
        label.setMaxWidth(520);
        VBox notice = new VBox(10, label);
        notice.setAlignment(Pos.CENTER);
        Button retry = localizedButton("gui.catalog.retry");
        retry.getStyleClass().add("header-button");
        retry.setOnAction(_ -> loadHomeCatalog(CatalogRefresh.FORCE));
        notice.getChildren().add(retry);
        catalogSurface.getChildren().setAll(notice);
    }

    /// Installs the browsable image snapshot in the main window.
    ///
    /// @param catalog image entries and cache statuses loaded off the UI thread.
    void showHomeCatalog(CatalogLoadResult catalog) {
        displayedCatalog = catalog;
        var images = catalog.images();
        if (images.isEmpty()) {
            catalogList = null;
            showCatalogNotice(Messages.get("gui.image.empty"));
            return;
        }

        ListView<ImageEntry> listView = catalogListView();
        String header = Messages.get("gui.dialog.chooseOperatingSystem.header");
        catalogList = listView;
        Node content = operatingSystemSelectionContent(header, listView, images,
                state.image() != null && !state.imported() && images.contains(state.image()) ? state.image() : null,
                selected -> {
                    if (selected != null) {
                        selectCatalogImage(selected);
                    } else {
                        state = new WizardState(null, null, null);
                        refreshState();
                    }
                });
        listView.setCellFactory(_ -> new ListCell<>() {
            /// Displays the image details and its current cache and writer status.
            @Override
            protected void updateItem(@Nullable ImageEntry image, boolean empty) {
                super.updateItem(image, empty);
                getStyleClass().removeAll("flashable-image-cell", "unsupported-image-cell");
                if (empty || image == null) {
                    setGraphic(null);
                    return;
                }

                GridPane row = imageCellContent(image,
                        cacheStatus(displayedCatalog == null ? Map.of() : displayedCatalog.cacheStatuses(), image));
                // Leave room for list padding and the vertical scrollbar.
                row.prefWidthProperty().bind(listView.widthProperty().subtract(48));
                setGraphic(row);
                getStyleClass().add(image.isFlashable() ? "flashable-image-cell" : "unsupported-image-cell");
            }
        });

        catalogSurface.getChildren().setAll(content);
    }

    /// Changing the image requires an explicit physical device selection.
    ///
    /// @param image image selected from the filtered catalog.
    private void selectCatalogImage(ImageEntry image) {
        if (!image.equals(state.image()) || state.imported()) {
            deviceSurface.getChildren().clear();
            state = new WizardState(image, null, null);
        }
        refreshState();
    }

    /// Opens a local image file selection dialog.
    private void chooseLocalImage() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle(Messages.get("gui.dialog.chooseLocalImage"));
        chooser.getExtensionFilters().setAll(
                new FileChooser.ExtensionFilter(Messages.get("gui.fileChooser.imageFiles"),
                        "*.img", "*.raw", "*.bin", "*.iso", "*.gz", "*.xz", "*.zst", "*.bz2", "*.lz4", "*.zip", "*.tar"),
                new FileChooser.ExtensionFilter(Messages.get("gui.fileChooser.allFiles"), "*.*"));

        @Nullable Path currentLocalImage = state.localImage();
        if (currentLocalImage != null) {
            @Nullable Path parent = currentLocalImage.getParent();
            if (parent != null && Files.isDirectory(parent)) {
                chooser.setInitialDirectory(parent.toFile());
            }
        }

        @Nullable Window owner = ownerWindow();
        @Nullable File selected = chooser.showOpenDialog(owner);
        if (selected == null) {
            return;
        }

        identifyLocalImage(selected.toPath());
    }

    /// Accepts one regular file while idle and starts the same identification used by the file chooser.
    boolean importDroppedFiles(List<File> files) {
        if (busy.get() || closing || files.size() != 1) {
            return false;
        }
        Path source = files.getFirst().toPath();
        if (!Files.isRegularFile(source)) {
            return false;
        }
        goToStep(WizardStep.IMAGE);
        identifyLocalImage(source);
        return true;
    }

    /// Identifies a file using the local catalog only; no device is accessed.
    private void identifyLocalImage(Path source) {
        Task<LocalImageIdentification> task = new Task<>() {
            /// Checks the header for packed data only when no catalog recipe matches.
            @Override
            protected LocalImageIdentification call() throws Exception {
                updateMessage(Messages.get("gui.local.identifying"));
                @Nullable ImageCatalog snapshot = localCatalog;
                ImageCatalog catalog = snapshot != null ? snapshot : services.images().listImages();
                var matches = LocalImageMatcher.match(source, catalog, event -> {
                    updateMessage(event.message());
                    updateProgress(event.currentBytes() == null ? 0 : event.currentBytes(),
                            event.totalBytes() == null || event.totalBytes() <= 0 ? -1 : event.totalBytes());
                });
                return new LocalImageIdentification(matches, matches.isEmpty() && LocalImageMatcher.isPackedFile(source));
            }
        };
        startLocalImageTask(task, result -> showLocalImageMatches(source, result));
    }

    /// Local identification result before any image is prepared or device is selected.
    /// @param matches catalog entries matching the source by checksum.
    /// @param unmatchedArchive whether the unmatched source must be extracted before raw writing.
    @NotNullByDefault
    private record LocalImageIdentification(@Unmodifiable List<LocalImageMatch> matches, boolean unmatchedArchive) {
    }

    /// Prepares unambiguous matches, asking the user only to resolve ambiguity or authorize raw writing.
    private void showLocalImageMatches(Path source, LocalImageIdentification result) {
        var matches = result.matches();
        if (matches.isEmpty()) {
            if (result.unmatchedArchive()) {
                showInfo(Messages.get("gui.local.unrecognized"),
                        Messages.get("core.flash.packedLocalImage", source.getFileName()));
            } else if (showConfirmationDialog(Messages.get("gui.local.unrecognized"), Messages.get("gui.local.unrecognized"),
                    messageContent(Messages.get("gui.local.rawWarning", source.getFileName())),
                    "gui.local.rawWrite", "material-warning-dialog", null, null)) {
                selectRawLocalImage(source);
            }
            return;
        }
        @Nullable ImageEntry image = matches.size() == 1 ? matches.getFirst().image() : chooseLocalImageMatch(matches);
        if (image == null) {
            return;
        }
        if (!image.isFlashable()) {
            showInfo(Messages.get("gui.dialog.imageError"), Messages.get("gui.image.support.writerUnsupported"));
            return;
        }
        prepareLocalImage(image, List.of(source), false);
    }

    /// Returns the user's choice among matching catalog entries, or null on cancellation.
    private @Nullable ImageEntry chooseLocalImageMatch(List<LocalImageMatch> matches) {
        ListView<LocalImageMatch> list = selectionListView();
        Node candidates = searchableSelectionContent(Messages.get("gui.local.chooseCandidate"), list, matches,
                (match, query) -> (match.image().displayName() + " " + match.image().atom())
                        .toLowerCase(Locale.ROOT).contains(query));
        list.setCellFactory(_ -> new MFXLegacyListCell<>() {
            /// Shows the exact image, targets, strategy, and component count before confirmation.
            @Override
            protected void updateItem(@Nullable LocalImageMatch match, boolean empty) {
                super.updateItem(match, empty);
                if (empty || match == null) {
                    setText(null);
                } else {
                    ImageEntry image = match.image();
                    setText(Messages.get("gui.local.candidate", image.displayName(), image.version(), image.atom(),
                            imageHardware(image),
                            image.strategy(), image.components().size(),
                            image.isFlashable() ? "" : Messages.get("gui.image.support.writerUnsupported")));
                    setWrapText(true);
                }
            }
        });
        if (!showSearchableSelectionDialog(Messages.get("gui.local.chooseCandidate"), candidates, list, selectionCanConfirm(list))) {
            return null;
        }
        return list.getSelectionModel().getSelectedItem().image();
    }

    /// Stores an explicitly requested raw write and clears any previously selected device.
    private void selectRawLocalImage(Path source) {
        if (catalogList != null) {
            catalogList.getSelectionModel().clearSelection();
        }
        deviceSurface.getChildren().clear();
        state = new WizardState(null, source, null);
        refreshState();
    }

    /// Imports files and prepares all components before exposing the catalog flash workflow.
    private void prepareLocalImage(ImageEntry image, List<Path> sources, boolean allowDownload) {
        Task<List<RuyiDistfile>> task = new Task<>() {
            /// Verifies local files and prepares the image without opening a device.
            @Override
            protected List<RuyiDistfile> call() throws Exception {
                updateMessage(Messages.get("gui.local.preparing"));
                return services.images().prepareLocalImage(image, sources, allowDownload, event -> {
                    updateMessage(event.message());
                    updateProgress(event.currentBytes() == null ? 0 : event.currentBytes(),
                            event.totalBytes() == null || event.totalBytes() <= 0 ? -1 : event.totalBytes());
                });
            }
        };
        startLocalImageTask(task, missing -> {
            if (missing.isEmpty()) {
                selectPreparedLocalImage(image);
            } else {
                showMissingLocalFiles(image, missing);
            }
        });
    }

    /// Activates a prepared image and requires a fresh physical device selection.
    private void selectPreparedLocalImage(ImageEntry image) {
        if (catalogList != null) {
            catalogList.getSelectionModel().clearSelection();
        }
        deviceSurface.getChildren().clear();
        state = new WizardState(image, null, null, true);
        refreshCatalogCacheStatus(image);
        refreshState();
    }

    /// Offers additional local files or an explicitly authorized download for missing components.
    private void showMissingLocalFiles(ImageEntry image, List<RuyiDistfile> missing) {
        ListView<String> actions = selectionListView();
        actions.getItems().add(Messages.get("gui.local.addFiles"));
        if (missing.stream().noneMatch(RuyiDistfile::fetchRestricted)) {
            actions.getItems().add(Messages.get("gui.local.downloadMissing"));
        }
        actions.setMinHeight(96);
        actions.setPrefHeight(96);
        actions.setMaxHeight(96);
        MFXScrollPane files = new MFXScrollPane(messageContent(Messages.get("gui.local.missing",
                missing.stream().map(RuyiDistfile::name).collect(java.util.stream.Collectors.joining("\n")))));
        files.setFitToWidth(true);
        files.setPrefViewportWidth(SELECTION_LIST_WIDTH);
        files.setPrefViewportHeight(160);
        files.setMaxHeight(160);
        Node content = new VBox(12, files, actions);
        if (!showSelectionDialog(Messages.get("gui.local.incomplete"), Messages.get("gui.local.incomplete"), content, selectionCanConfirm(actions))) {
            return;
        }
        if (actions.getSelectionModel().getSelectedIndex() == 1) {
            prepareLocalImage(image, List.of(), true);
        } else {
            FileChooser chooser = new FileChooser();
            chooser.setTitle(Messages.get("gui.local.addFiles"));
            @Nullable List<File> selectedFiles = chooser.showOpenMultipleDialog(ownerWindow());
            if (selectedFiles != null && !selectedFiles.isEmpty()) {
                prepareLocalImage(image, selectedFiles.stream().map(File::toPath).toList(), false);
            }
        }
    }

    /// Runs a cancellable, non-destructive local-image operation without changing the selection on failure.
    private <T> void startLocalImageTask(Task<T> task, Consumer<T> onSuccess) {
        localImageInProgress = true;
        localImageCancellationRequested = false;
        localImageButton.textProperty().bind(Messages.binding("gui.dialog.cancel"));
        startBackgroundTask(task, result -> {
            if (!localImageCancellationRequested) {
                onSuccess.accept(result);
            }
        }, failure -> {
            if (!localImageCancellationRequested && !isInterruptionFailure(failure)) {
                showError(Messages.get("gui.dialog.imageError"),
                        failure == null ? Messages.get("gui.dialog.emptyResult") : failure.getMessage());
            }
        });
    }

    /// Enumerates eligible devices. A new scan requires a fresh explicit selection.
    private void chooseStorage() {
        if (step != WizardStep.TARGET || busy.get() || !canChooseTarget()) {
            return;
        }
        state = state.withTarget(null);
        partitionSizes = Map.of();
        deviceSurface.getChildren().setAll(loadingView(localizedLabel(requiresFastbootTarget()
                ? "gui.progress.detectingFastbootDevices" : "gui.progress.detectingDevices")));
        if (requiresFastbootTarget()) {
            Task<List<FastbootDevice>> task = new Task<>() {
                /// Loads fastboot devices outside the JavaFX application thread.
                ///
                /// @return fastboot devices.
                @Override
                protected List<FastbootDevice> call() throws Exception {
                    updateMessage(Messages.get("gui.progress.detectingFastbootDevices"));
                    return services.fastboot().listDevices();
                }
            };

            startBackgroundTask(task, this::showFastbootDevices, this::showDeviceError);
            return;
        }

        WizardState selection = state;
        Task<StorageScan> task = new Task<>() {
            /// Inspects the selected image and the available targets off the JavaFX thread.
            @Override
            protected StorageScan call() throws Exception {
                updateMessage(Messages.get("gui.progress.detectingDevices"));
                var sizes = selection.image() == null
                        ? Map.of("disk", Files.size(Objects.requireNonNull(selection.localImage())))
                        : services.images().partitionSizes(selection.image());
                return new StorageScan(services.devices().listDevices(), sizes);
            }
        };

        startBackgroundTask(task, scan -> {
            partitionSizes = scan.sizes();
            showStorageDevices(scan.devices());
        }, this::showDeviceError);
    }

    /// Storage choices and the write sizes checked for this selection.
    ///
    /// @param devices enumerated block devices.
    /// @param sizes known partition sizes in bytes.
    @NotNullByDefault
    private record StorageScan(@Unmodifiable List<BlockDevice> devices, @Unmodifiable Map<String, Long> sizes) {
    }

    /// Centers an indeterminate indicator and its current status in the page.
    private static VBox loadingView(Label status) {
        ProgressIndicator spinner = new ProgressIndicator(ProgressIndicator.INDETERMINATE_PROGRESS);
        spinner.setPrefSize(32, 32);
        spinner.setMaxSize(32, 32);
        status.setWrapText(true);
        VBox loading = new VBox(10, spinner, status);
        loading.setAlignment(Pos.CENTER);
        loading.getStyleClass().add("page-loading");
        return loading;
    }

    /// Leaves the refresh action available when enumeration fails.
    private void showDeviceError(@Nullable Throwable failure) {
        Label message = new Label(Messages.get("gui.dialog.deviceError") + ": "
                + (failure == null ? Messages.get("gui.dialog.emptyResult") : failure.getLocalizedMessage()));
        message.setWrapText(true);
        deviceSurface.getChildren().setAll(message);
    }

    /// Displays fastboot devices in the target step.
    private void showFastbootDevices(List<FastbootDevice> devices) {
        if (devices.isEmpty()) {
            showDeviceNotice("gui.dialog.noFastbootDevices", "gui.dialog.noFastbootDevices.message");
        } else {
            showDeviceList(devices, MainWindow::fastbootTargetMatches, MainWindow::fastbootTargetCellContent,
                    FlashTarget::fastbootDevice);
        }
    }

    /// Displays writable storage or a partition mapping for the chosen image.
    private void showStorageDevices(List<BlockDevice> devices) {
        var supported = supportedTargets(devices);
        if (supported.isEmpty()) {
            String key = devices.isEmpty() ? "gui.dialog.noStorageDevices" : "gui.dialog.noSupportedStorageDevices";
            showDeviceNotice(key, key + ".message");
        } else if (requiresPartitionTargets()) {
            showPartitionStorage(supported, Objects.requireNonNull(state.image()));
        } else {
            showDeviceList(supported, MainWindow::targetMatches, this::targetCellContent, FlashTarget::blockDevice);
        }
    }

    /// Explains an empty device scan beside the refresh action.
    private void showDeviceNotice(String titleKey, String detailKey) {
        Label title = localizedLabel(titleKey);
        title.getStyleClass().add("selection-title");
        Label details = localizedLabel(detailKey);
        details.getStyleClass().add("selection-detail");
        details.setWrapText(true);
        VBox notice = new VBox(6, title, details);
        notice.setMaxHeight(Region.USE_PREF_SIZE);
        notice.getStyleClass().add("target-notice");
        deviceSurface.getChildren().setAll(notice);
    }

    /// Shows one explicit choice per device; filtering out the selected row clears the destination.
    private <T> void showDeviceList(List<T> devices, BiPredicate<T, String> matches, Function<T, Node> render,
                                    Function<T, FlashTarget> toTarget) {
        VBox rows = new VBox(4);
        ToggleGroup group = new ToggleGroup();
        for (T device : devices) {
            FlashTarget target = toTarget.apply(device);
            RadioButton choice = new RadioButton();
            choice.setAccessibleText(targetLabel(target));
            choice.setUserData(target);
            choice.setToggleGroup(group);
            if (target.blockDevice() != null && insufficientCapacity(target.blockDevice(), singleImageBytes())) {
                choice.setDisable(true);
            } else {
                choice.disableProperty().bind(choice.visibleProperty().not());
            }
            choice.setMinWidth(0);
            choice.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
            choice.getStyleClass().add("target-choice");
            Node detail = render.apply(device);
            detail.setMouseTransparent(true);
            StackPane.setMargin(detail, new Insets(10, 14, 10, 44));
            StackPane row = new StackPane(choice, detail);
            row.setAlignment(Pos.CENTER_LEFT);
            row.visibleProperty().bind(choice.visibleProperty());
            row.managedProperty().bind(row.visibleProperty());
            rows.getChildren().add(row);
        }
        group.selectedToggleProperty().addListener((_, _, selected) ->
                selectTarget(selected == null ? null : (FlashTarget) selected.getUserData()));

        VBox content = new VBox(8);
        if (!requiresFastbootTarget()) {
            content.getChildren().add(imageSizeHint());
        }
        if (devices.size() > 1) {
            TextField search = selectionSearchField();
            Label noMatch = localizedLabel("gui.search.noMatch");
            noMatch.setVisible(false);
            noMatch.managedProperty().bind(noMatch.visibleProperty());
            search.textProperty().addListener((_, _, text) -> {
                String query = normalizeSearchQuery(text);
                boolean any = false;
                for (int i = 0; i < devices.size(); i++) {
                    RadioButton choice = (RadioButton) group.getToggles().get(i);
                    boolean visible = query.isEmpty() || matches.test(devices.get(i), query);
                    if (!visible && choice.isSelected()) {
                        group.selectToggle(null);
                    }
                    choice.setVisible(visible);
                    any |= visible;
                }
                noMatch.setVisible(!any);
            });
            content.getChildren().addAll(search, noMatch);
        }
        content.getChildren().add(rows);
        content.disableProperty().bind(busy);
        deviceSurface.getChildren().setAll(content);
    }


    /// Changes only the destination, never the current page.
    private void selectTarget(@Nullable FlashTarget target) {
        state = state.withTarget(target);
        refreshState();
    }


    /// Displays one destination selector per partition.
    ///
    /// @param devices target devices.
    /// @param image selected image.
    private void showPartitionStorage(List<BlockDevice> devices, ImageEntry image) {
        LinkedHashMap<String, MFXComboBox<BlockDevice>> selectors = new LinkedHashMap<>();
        GridPane grid = new GridPane();
        grid.getStyleClass().add("partition-target-grid");
        grid.setHgap(14);
        grid.setVgap(10);


        int row = 0;
        for (String partition : image.partitionMap().keySet()) {
            long required = partitionSizes.getOrDefault(partition, 0L);
            Label partitionLabel = new Label(partitionName(partition));
            partitionLabel.getStyleClass().add("partition-target-name");

            MFXComboBox<BlockDevice> selector = new MFXComboBox<>(FXCollections.observableArrayList(devices));
            selector.setAllowEdit(false);
            selector.setRowsCount(Math.min(8, devices.size()));
            selector.setPrefWidth(460);
            selector.getStyleClass().add("partition-target-selector");
            selector.setConverter(new StringConverter<>() {
                /// Converts a block device to selection text.
                ///
                /// @param target target device.
                /// @return display text.
                @Override
                public String toString(@Nullable BlockDevice target) {
                    return target == null ? "" : targetLabel(target, required);
                }

                /// Converts selection text back to a block device.
                ///
                /// @param text display text.
                /// @return matching device, or null when no device matches.
                @Override
                public @Nullable BlockDevice fromString(@Nullable String text) {
                    if (text == null) {
                        return null;
                    }
                    for (BlockDevice device : devices) {
                        if (targetLabel(device, required).equals(text)) {
                            return device;
                        }
                    }
                    return null;
                }
            });


            selectors.put(partition, selector);
            grid.add(partitionLabel, 0, row);
            grid.add(selector, 1, row);
            row++;
        }

        Label message = new Label(Messages.get("gui.dialog.choosePartitionStorageDevice.message"));
        message.setWrapText(true);
        message.getStyleClass().add("dialog-message");

        Label conflict = new Label();
        conflict.setWrapText(true);
        conflict.getStyleClass().add("confirmation-warning");
        conflict.setVisible(false);
        conflict.managedProperty().bind(conflict.visibleProperty());
        VBox content = new VBox(14, message, grid, conflict);
        if (partitionSizes.size() < image.partitionMap().size()) {
            content.getChildren().add(1, imageSizeHint());
        }
        content.disableProperty().bind(busy);
        content.getStyleClass().add("partition-target-content");

        deviceSurface.getChildren().setAll(content);
        var ready = partitionSelectorsReady(selectors);
        for (var selector : selectors.values()) {
            selector.valueProperty().addListener((_, _, _) -> {
                @Nullable FlashTarget target = ready.get() ? partitionTargetSelection(selectors) : null;
                String error = ready.get() && target == null ? Messages.get("gui.dialog.duplicateStorage") : "";
                for (var entry : selectors.entrySet()) {
                    @Nullable BlockDevice device = entry.getValue().getValue();
                    if (device != null && insufficientCapacity(device, partitionSizes.getOrDefault(entry.getKey(), 0L))) {
                        error = Messages.get("gui.target.partitionEntry", entry.getKey(), Messages.get("gui.target.tooSmall"));
                        break;
                    }
                }
                conflict.setText(error);
                conflict.setVisible(!error.isEmpty());
                selectTarget(target);
            });
        }
    }


    /// Returns whether every partition selector has a target.
    ///
    /// The partition dialog stays unconfirmable while a partition is unset, so accepting it always
    /// produces a complete target map instead of closing on an incomplete one.
    ///
    /// @param selectors partition selectors.
    /// @return binding that is true while every partition has a target.
    static BooleanBinding partitionSelectorsReady(
            @Unmodifiable Map<String, MFXComboBox<BlockDevice>> selectors) {
        return Bindings.createBooleanBinding(
                () -> selectors.values().stream().allMatch(selector -> selector.getValue() != null),
                selectors.values().stream()
                        .map(MFXComboBox::valueProperty)
                        .toArray(Observable[]::new));
    }

    /// Builds a flash target from partition selector values.
    ///
    /// @param selectors partition selectors.
    /// @return selected partition flash target, or null when selection is invalid.
    @Nullable FlashTarget partitionTargetSelection(
            @Unmodifiable Map<String, MFXComboBox<BlockDevice>> selectors) {
        LinkedHashMap<String, BlockDevice> targets = new LinkedHashMap<>();
        Set<Path> targetPaths = new HashSet<>();
        for (Map.Entry<String, MFXComboBox<BlockDevice>> entry : selectors.entrySet()) {
            String partition = entry.getKey();
            @Nullable BlockDevice target = entry.getValue().getValue();
            if (target == null || !targetWritable(target) || !targetPaths.add(target.path().toAbsolutePath().normalize())) {
                return null;
            }

            targets.put(partition, target);
        }
        return FlashTarget.blockDevices(targets);
    }

    /// Starts flashing after final confirmation.
    private void flash() {
        if (step != WizardStep.REVIEW || showingResult || !targetConfirmed.isSelected() || !canFlash()) {
            showInfo(Messages.get("gui.dialog.incompleteSelection"), Messages.get("gui.dialog.flashIncomplete"));
            return;
        }

        @Nullable ImageEntry selectedImage = state.image();
        @Nullable Path selectedLocalImage = state.localImage();
        @Nullable FlashTarget selectedTarget = state.target();
        if ((selectedImage == null) == (selectedLocalImage == null) || selectedTarget == null) {
            return;
        }

        if (selectedImage != null && !selectedImage.isFlashable()) {
            showInfo(
                    Messages.get("gui.dialog.unsupportedImage"),
                    Messages.get("gui.dialog.unsupportedImage.message"));
            return;
        }
        @Nullable String targetError = targetWriteError(selectedTarget);
        if (targetError != null) {
            showInfo(
                    Messages.get("gui.dialog.blockedStorage"),
                    targetError);
            return;
        }


        flashInProgress = true;
        long progressGeneration = beginPhaseProgress(selectedImage, selectedTarget);
        Task<OperationResult> task = new Task<>() {
            /// Runs the flash operation outside the JavaFX application thread.
            ///
            /// @return flash result.
            @Override
            protected OperationResult call() throws Exception {
                LOGGER.info("Starting GUI flash operation.");
                return services.flash().flash(
                        new FlashRequest(selectedImage, selectedLocalImage, selectedTarget, true),
                        LoggingProgressReporter.wrap(event -> {
                            updateMessage(event.message());
                            Platform.runLater(() -> updatePhaseProgress(progressGeneration, event));
                            @Nullable Long currentBytes = event.currentBytes();
                            @Nullable Long totalBytes = event.totalBytes();
                            if (currentBytes != null && totalBytes != null && totalBytes > 0L) {
                                updateProgress(currentBytes, totalBytes);
                            } else {
                                updateProgress(ProgressBar.INDETERMINATE_PROGRESS, 1.0);
                            }
                        }, LOGGER));
            }
        };

        startBackgroundTask(task, result -> showWriteResult(
                result.success() ? "gui.dialog.complete" : "gui.dialog.flashFailed", result.message()),
                failure -> showWriteResult("gui.dialog.flashFailed", failure == null
                        ? Messages.get("gui.dialog.emptyResult") : failure.getMessage()));
    }

    /// Finishes on the result page; repeating a write requires selecting a destination again.
    private void showWriteResult(String titleKey, @Nullable String detail) {
        showingResult = true;
        step = WizardStep.REVIEW;
        Label title = localizedLabel(titleKey);
        title.getStyleClass().add("step-title");
        Label message = new Label(detail);
        message.setWrapText(true);
        Button again = localizedButton("gui.wizard.newWrite");
        again.getStyleClass().add("header-button");
        again.setOnAction(_ -> goToStep(WizardStep.IMAGE));
        reviewPage.getChildren().setAll(title, wizardPageScroll(new VBox(message)), wizardActions(null, again));
        state = state.withTarget(null);
        deviceSurface.getChildren().clear();
        refreshState();
    }


    /// Image of the active download, or null when no download is running.
    private @Nullable ImageEntry downloadImage;

    /// Image of the paused download, or null when no download is paused.
    private @Nullable ImageEntry pausedImage;

    /// Downloads the selected catalog image into the local cache without a target device.
    ///
    /// Downloading ahead of time keeps the target connected only for the actual write, which
    /// matters on slow networks and for boards that must stay in fastboot mode.
    private void downloadSelectedImage() {
        @Nullable ImageEntry selected = state.image();
        if (selected == null || state.localImage() != null || busy.get()) {
            return;
        }
        if (!canDownloadSelectedImage(selected)) {
            return;
        }
        startDownload(selected);
    }

    /// Starts downloading one catalog image, replacing any other paused download.
    ///
    /// @param image image to download.
    private void startDownload(ImageEntry image) {
        pausedImage = null;
        downloadImage = image;
        downloadInProgress = true;
        downloadPaused = false;
        downloadPauseRequested = false;
        downloadCurrentBytes = -1L;
        downloadTotalBytes = -1L;
        downloadFileCount = image.distfiles().size();
        downloadFileIndex = 0;
        downloadRateMeter.reset();
        refreshDownloadControls();

        Task<Path> task = new Task<>() {
            /// Downloads the image outside the JavaFX application thread.
            ///
            /// @return local path of the downloaded image.
            @Override
            protected Path call() throws Exception {
                LOGGER.info("Starting GUI image download. atom=" + image.atom());
                return services.images().downloadImage(image, LoggingProgressReporter.wrap(event -> {
                    DownloadProgressUpdate update = downloadProgressUpdate(event);
                    if (update.indeterminate()) {
                        updateProgress(ProgressBar.INDETERMINATE_PROGRESS, 1.0);
                    } else {
                        updateProgress(update.progress(), 1.0);
                    }
                    updateMessage(update.message());
                }, LOGGER));
            }
        };

        startBackgroundTask(task, Messages.get("gui.dialog.downloadFailed"), path -> {
            if (image.equals(state.image()) && !requiresFastbootTarget() && !deviceSurface.getChildren().isEmpty()) {
                // A previous scan may have run before the partitions were unpacked.
                state = state.withTarget(null);
                deviceSurface.getChildren().clear();
                if (step == WizardStep.REVIEW) {
                    goToStep(WizardStep.TARGET);
                } else if (step == WizardStep.TARGET) {
                    chooseStorage();
                } else {
                    refreshState();
                }
            }
            showInfo(Messages.get("gui.dialog.downloadComplete"),
                    Messages.get("gui.dialog.downloadComplete.message", path.toString()));
        });
    }

    /// One display update derived from a download progress event.
    ///
    /// @param message status message to show.
    /// @param progress JavaFX progress value, or zero when the update is indeterminate.
    /// @param indeterminate whether the update has no measurable progress.
    record DownloadProgressUpdate(String message, double progress, boolean indeterminate) {
    }

    /// Records one download progress event and derives the display update for it.
    ///
    /// Only byte counters feed the byte size, transfer rate and paused state; step counters keep
    /// their percentage and sentinels such as a `1/1` completion marker stay indeterminate.
    ///
    /// @param event progress event reported by the image service.
    /// @return display update for the status bar and progress bar.
    DownloadProgressUpdate downloadProgressUpdate(ProgressEvent event) {
        @Nullable String message = event.message();
        @Nullable Integer itemIndex = event.itemIndex();
        if (itemIndex != null) {
            downloadFileIndex = itemIndex;
        }
        @Nullable Integer itemCount = event.itemCount();
        if (itemCount != null) {
            downloadFileCount = itemCount;
        }
        ProgressUnit unit = event.unit();
        @Nullable Long currentBytes = event.currentBytes();
        @Nullable Long totalBytes = event.totalBytes();
        if (unit == ProgressUnit.BYTES && currentBytes != null && totalBytes != null && totalBytes > 0L) {
            downloadCurrentBytes = currentBytes;
            downloadTotalBytes = totalBytes;
            downloadRateMeter.record(currentBytes, System.nanoTime());
            return new DownloadProgressUpdate(
                    downloadProgressMessage(
                            message,
                            downloadFileIndex,
                            downloadFileCount,
                            currentBytes,
                            totalBytes,
                            downloadRateMeter.bytesPerSecond()),
                    progressValue(currentBytes, totalBytes),
                    false);
        }
        downloadCurrentBytes = -1L;
        downloadTotalBytes = -1L;
        downloadRateMeter.reset();
        if (unit == ProgressUnit.STEPS && currentBytes != null && totalBytes != null && totalBytes > 0L) {
            return new DownloadProgressUpdate(message, progressValue(currentBytes, totalBytes), false);
        }
        return new DownloadProgressUpdate(message, 0.0, true);
    }

    /// Returns whether the selected catalog image can be downloaded now.
    ///
    /// The action also stays available when the cached distfiles look complete: a cached file may
    /// fail checksum verification, or the materialized artifact may be missing or unusable, and
    /// downloading again verifies the distfiles and rebuilds the artifact.
    ///
    /// @param image selected catalog image.
    /// @return whether the image can be downloaded now.
    private boolean canDownloadSelectedImage(ImageEntry image) {
        return imageCacheStatus(image).state() != ImageCacheStatus.State.MANUAL_REQUIRED;
    }

    /// Starts a background task with the standard failure dialog.
    ///
    /// @param task task to run.
    /// @param failureTitle title used when the task fails.
    /// @param onSuccess action executed on the JavaFX application thread when the task succeeds.
    private <T> void startBackgroundTask(Task<T> task, String failureTitle, Consumer<T> onSuccess) {
        startBackgroundTask(task, onSuccess, failure -> showError(
                failureTitle,
                failure == null ? Messages.get("gui.dialog.emptyResult") : failure.getMessage()));
    }

    /// Starts a background task and binds UI state.
    ///
    /// @param task task to run.
    /// @param onSuccess action executed on the JavaFX application thread when the task succeeds.
    /// @param onFailure action executed on the JavaFX application thread when the task fails.
    /// @throws IllegalStateException if another background task is already active.
    private <T> void startBackgroundTask(
            Task<T> task,
            Consumer<T> onSuccess,
            Consumer<@Nullable Throwable> onFailure) {
        if (busy.get()) {
            throw new IllegalStateException("A background operation is already running.");
        }
        LOGGER.debug("Starting GUI background task.");
        busy.set(true);
        cancellationRequested = false;
        refreshState();
        progressBar.setProgress(ProgressBar.INDETERMINATE_PROGRESS);
        progressBar.setVisible(!flashInProgress);
        progressBar.progressProperty().bind(task.progressProperty());
        statusLabel.textProperty().bind(task.messageProperty());

        task.setOnSucceeded(_ -> {
            @Nullable T result = task.getValue();
            if (finishBackgroundTask()) {
                return;
            }
            if (result != null) {
                LOGGER.debug("GUI background task succeeded.");
                onSuccess.accept(result);
            } else {
                LOGGER.warn("GUI background task returned null.");
                onFailure.accept(null);
            }
        });
        task.setOnFailed(_ -> {
            boolean cancelledFlash = flashInProgress && cancellationRequested;
            boolean pausedDownload = downloadPauseRequested;
            @Nullable Throwable failure = task.getException();
            if (finishBackgroundTask()) {
                return;
            }
            if (cancelledFlash && isInterruptionFailure(failure)) {
                LOGGER.info("GUI background task stopped after cancellation request.", failure);
                showFlashCancelled();
                return;
            }
            if (pausedDownload && isInterruptionFailure(failure)) {
                LOGGER.info("GUI image download paused by the user.", failure);
                showDownloadPaused();
                return;
            }
            if (failure == null) {
                LOGGER.error("GUI background task failed without an exception.");
            } else {
                LOGGER.error("GUI background task failed.", failure);
            }
            onFailure.accept(failure);
        });

        Thread thread = new Thread(task, "ruyi-imager-background");
        thread.setDaemon(!flashInProgress);
        currentBackgroundThread = thread;
        thread.start();
    }

    /// Stops update scheduling and coordinates a main-window close request with active work.
    ///
    /// This method must be called on the JavaFX application thread. When an image download is active, it asks for
    /// confirmation first; declining keeps the window open and restarts update scheduling, while accepting interrupts
    /// the download worker and stores the close action so the partial file is released before the window closes. When
    /// flashing is active, it stores the close action, requests cancellation, and returns `false`; the action runs
    /// after the flash worker and any elevated helper cleanup have completed. Flashing also asks for confirmation
    /// first; declining keeps the window open, restarts update scheduling, and leaves the flash operation running.
    ///
    /// @param closeAction action that retries closing the stage.
    /// @return whether the stage may close immediately.
    public boolean requestClose(Runnable closeAction) {
        closing = true;
        applicationUpdateTimer.stop();
        @Nullable Thread thread = currentBackgroundThread;
        if (downloadInProgress && thread != null && thread.isAlive()) {
            if (!confirmCloseDuringDownload()) {
                LOGGER.info("Main window close cancelled during an active image download.");
                closing = false;
                restartApplicationUpdateChecks();
                refreshState();
                return false;
            }
            @Nullable Thread activeThread = currentBackgroundThread;
            if (!downloadInProgress || activeThread == null || !activeThread.isAlive()) {
                LOGGER.info("Image download finished while the close confirmation was shown.");
                return true;
            }
            LOGGER.info("Deferring main window close until the image download stops.");
            if (pendingCloseAction == null) {
                pendingCloseAction = closeAction;
            }
            activeThread.interrupt();
            return false;
        }
        if (!flashInProgress || thread == null) {
            return true;
        }
        if (!thread.isAlive()) {
            LOGGER.info("Flash operation finished while a close was requested.");
            closing = false;
            restartApplicationUpdateChecks();
            refreshState();
            return false;
        }
        if (pendingCloseAction != null) {
            LOGGER.info("Main window close is already pending for the flash operation.");
            return false;
        }
        if (cancellationRequested) {
            LOGGER.info("Deferring main window close until the cancelled flash operation stops.");
            pendingCloseAction = closeAction;
            return false;
        }
        if (interruptConfirmationDialog != null) {
            LOGGER.info("A close confirmation is already shown; ignoring the repeated close request.");
            return false;
        }
        boolean exitConfirmed = confirmCloseDuringFlash();
        if (interruptConfirmationDismissed) {
            interruptConfirmationDismissed = false;
            LOGGER.info("Main window close cancelled because the flash operation stopped.");
            closing = false;
            restartApplicationUpdateChecks();
            refreshState();
            return false;
        }
        if (!exitConfirmed) {
            LOGGER.info("Main window close cancelled during an active flash operation.");
            closing = false;
            restartApplicationUpdateChecks();
            refreshState();
            return false;
        }
        @Nullable Thread activeThread = currentBackgroundThread;
        if (!flashInProgress || activeThread == null || !activeThread.isAlive()) {
            LOGGER.info("Flash operation finished while the close confirmation was shown.");
            closing = false;
            restartApplicationUpdateChecks();
            refreshState();
            return false;
        }
        LOGGER.info("Deferring main window close until the flash operation stops.");
        pendingCloseAction = closeAction;
        requestFlashCancellation();
        return false;
    }

    /// Restarts scheduled application update checks after a close request was declined.
    private void restartApplicationUpdateChecks() {
        if (closing
                || !applicationUpdateSchedulingStarted
                || !updateChecker.current().applicationUpdatesEnabled()
                || applicationUpdateTimer.getStatus() == Animation.Status.RUNNING) {
            return;
        }
        LOGGER.info("Restarting scheduled application update checks after a declined close request.");
        applicationUpdateTimer.setCycleCount(Animation.INDEFINITE);
        applicationUpdateTimer.play();
    }

    /// Asks whether to close the window while a flash operation is active.
    ///
    /// @return whether the user chose to exit and interrupt the flash operation.
    private boolean confirmCloseDuringFlash() {
        @Nullable BooleanSupplier override = closeConfirmationOverride;
        if (override != null) {
            return override.getAsBoolean();
        }
        return showInterruptConfirmation(
                Messages.get("gui.dialog.flashRunning"),
                Messages.get("gui.dialog.flashRunning"),
                messageContent(Messages.get("gui.dialog.flashRunning.message")),
                "gui.button.continueFlash",
                "gui.button.exit",
                "material-warning-dialog");
    }

    /// Asks whether to interrupt a long-running operation.
    ///
    /// The safe action is the primary button, and closing the dialog with Escape keeps the operation
    /// running, so only an explicit choice of the interrupt action returns `true`.
    ///
    /// @param title dialog title.
    /// @param header dialog header.
    /// @param content dialog content.
    /// @param keepKey message key of the action that keeps the operation running.
    /// @param interruptKey message key of the action that interrupts the operation.
    /// @param styleClass dialog style class.
    /// @return whether the user explicitly chose to interrupt the operation.
    private boolean showInterruptConfirmation(
            String title,
            String header,
            Node content,
            String keepKey,
            String interruptKey,
            String styleClass) {
        AtomicBoolean interrupted = new AtomicBoolean();
        MFXButton keepButton = dialogActionButton(keepKey, "dialog-primary-button");
        MFXButton interruptButton = dialogActionButton(interruptKey, "dialog-secondary-button");
        MFXGenericDialogBuilder dialogBuilder = MFXGenericDialogBuilder.build()
                .setHeaderText(header)
                .setContent(content)
                .setShowClose(false)
                .setShowMinimize(false)
                .setShowAlwaysOnTop(false)
                .addStyleClasses("material-dialog", styleClass)
                .addActions(interruptButton, keepButton);
        @Nullable String stylesheet = applicationStylesheet();
        if (stylesheet != null) {
            dialogBuilder.addStylesheets(stylesheet);
        }
        MFXGenericDialog dialogContent = dialogBuilder.get();
        MFXStageDialogBuilder builder = MFXStageDialogBuilder.build()
                .setContent(dialogContent)
                .setOwnerNode(root)
                .setCenterInOwnerNode(true)
                .setScrimOwner(true)
                .setScrimStrength(0.35)
                .setDraggable(true)
                .setOverlayClose(false)
                .initModality(Modality.WINDOW_MODAL)
                .setTitle(title);
        @Nullable Window owner = ownerWindow();
        if (owner != null) {
            builder.initOwner(owner);
        }
        MFXStageDialog dialog = builder.get();
        keepButton.setOnAction(_ -> dialog.close());
        interruptButton.setOnAction(_ -> {
            interrupted.set(true);
            dialog.close();
        });
        installDialogKeyHandling(dialogContent, dialog::close, keepButton::fire);
        dialog.setOnShown(_ -> requestInitialDialogFocus(content, keepButton));
        interruptConfirmationDismissed = false;
        interruptConfirmationDialog = dialog;
        interruptConfirmationContent = dialogContent;
        try {
            dialog.showAndWait();
        } finally {
            interruptConfirmationDialog = null;
            interruptConfirmationContent = null;
        }
        dialog.dispose();
        return interrupted.get();
    }

    /// Returns the content of the close confirmation currently shown for the flash.
    ///
    /// @return confirmation content node, or null when no confirmation is shown.
    @Nullable Node interruptConfirmationContent() {
        return interruptConfirmationContent;
    }

    /// Dismisses an interruption confirmation whose operation has already stopped.
    private void dismissInterruptConfirmation() {
        @Nullable MFXStageDialog dialog = interruptConfirmationDialog;
        if (dialog == null) {
            return;
        }
        LOGGER.info("Dismissing the close confirmation because the background operation stopped.");
        interruptConfirmationDismissed = true;
        interruptConfirmationDialog = null;
        dialog.close();
    }

    /// Asks whether to close the window while an image download is active.
    ///
    /// @return whether the user chose to exit and interrupt the download.
    private boolean confirmCloseDuringDownload() {
        return showMaterialDialog(
                Messages.get("gui.dialog.downloadRunning"),
                Messages.get("gui.dialog.downloadRunning"),
                messageContent(Messages.get("gui.dialog.downloadRunning.message")),
                "gui.button.exit",
                "material-confirm-dialog",
                true,
                null,
                null);
    }

    /// Stops update scheduling and an active flash worker before the JavaFX application exits.
    ///
    /// This method blocks until the worker has completed its helper cancellation and termination path. Background
    /// operations that do not write devices remain daemon tasks and are not awaited.
    /// This method must be called on the JavaFX application thread.
    public void shutdown() {
        closing = true;
        finishStepTransition();
        @Nullable Task<CatalogLoadResult> loading = catalogTask.get();
        if (loading != null) {
            catalogTask.set(null);
            loading.cancel(true);
        }
        applicationUpdateTimer.stop();
        @Nullable Thread thread = currentBackgroundThread;
        if (!flashInProgress || thread == null || !thread.isAlive()) {
            return;
        }

        LOGGER.info("Waiting for the active flash operation to stop during application shutdown.");
        thread.interrupt();
        boolean interrupted = false;
        while (thread.isAlive()) {
            try {
                thread.join();
            } catch (InterruptedException exception) {
                interrupted = true;
                thread.interrupt();
                LOGGER.debug("Interrupted while waiting for the flash worker to stop.", exception);
            }
        }
        if (interrupted) {
            Thread.currentThread().interrupt();
        }
    }

    /// Requests cancellation for the active flash operation.
    private void requestFlashCancellation() {
        if (!flashInProgress || cancellationRequested) {
            return;
        }
        @Nullable Thread thread = currentBackgroundThread;
        if (thread == null || !thread.isAlive()) {
            LOGGER.info("Ignoring GUI flash cancellation request because the background worker has already stopped.");
            cancelFlashButton.setDisable(true);
            return;
        }
        LOGGER.info("GUI flash cancellation requested.");
        cancellationRequested = true;
        cancelFlashButton.setDisable(true);
        if (statusLabel.textProperty().isBound()) {
            statusLabel.textProperty().unbind();
        }
        statusLabel.setText(Messages.get("gui.status.cancellingFlash"));

        thread.interrupt();
    }

    /// Reports cancellation on the final page after the writer has stopped.
    private void showFlashCancelled() {
        showWriteResult("gui.dialog.flashCancelled",
                Messages.get("gui.dialog.flashCancelled.message"));
    }

    /// Returns whether a background task failure was caused by interruption.
    ///
    /// @param failure task failure, or null when absent.
    /// @return whether the failure indicates the worker stopped because it was interrupted.
    private static boolean isInterruptionFailure(@Nullable Throwable failure) {
        @Nullable Throwable current = failure;
        while (current != null) {
            if (current instanceof InterruptedException
                    || current instanceof InterruptedIOException
                    || current instanceof ClosedByInterruptException) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }

    /// Clears background task UI bindings and completes a deferred window close.
    ///
    /// @return whether a deferred close action was run.
    private boolean finishBackgroundTask() {
        dismissInterruptConfirmation();
        @Nullable Runnable closeAction = pendingCloseAction;
        pendingCloseAction = null;
        statusLabel.textProperty().unbind();
        progressBar.progressProperty().unbind();
        statusLabel.setText(downloadPaused
                ? downloadPausedMessage(downloadCurrentBytes, downloadTotalBytes)
                : Messages.get("gui.status.ready"));
        progressBar.setProgress(0);
        progressBar.setVisible(false);
        resetPhaseProgress();
        boolean finishedDownload = downloadInProgress;
        flashInProgress = false;
        cancellationRequested = false;
        if (finishedDownload) {
            refreshCatalogCacheStatus(downloadImage);
            downloadInProgress = false;
            downloadPauseRequested = false;
            downloadPaused = false;
            downloadImage = null;
        }
        currentBackgroundThread = null;
        localImageInProgress = false;
        localImageButton.textProperty().bind(Messages.binding("gui.button.useLocalImage"));
        busy.set(false);
        refreshState();
        if (closeAction != null) {
            LOGGER.info("Closing main window after the background operation stopped.");
            closeAction.run();
            return true;
        }
        return false;
    }

    /// Starts a fresh visible phase-progress generation for one flash task.
    ///
    /// @param image selected catalog image, or null for a local image.
    /// @param target selected target.
    /// @return generation token for the task.
    private long beginPhaseProgress(@Nullable ImageEntry image, FlashTarget target) {
        phaseProgressGeneration++;
        clearPhaseProgressRows();
        initializePhaseProgressRows(image, target);
        return phaseProgressGeneration;
    }

    /// Creates pending progress rows for the selected flash flow.
    ///
    /// @param image selected catalog image, or null for a local image.
    /// @param target selected target.
    private void initializePhaseProgressRows(@Nullable ImageEntry image, FlashTarget target) {
        phaseProgressBox.setVisible(true);
        phaseProgressBox.setManaged(true);
        for (String stage : initialPhaseProgressStages(image, target)) {
            PhaseProgressRow row = phaseProgressRows.computeIfAbsent(stage, this::createPhaseProgressRow);
            row.message().setText(Messages.get("gui.progress.pending"));
            row.progressBar().setProgress(0.0);
            row.percent().setText("");
        }
    }

    /// Returns the progress stages to show before the first backend event arrives.
    ///
    /// @param image selected catalog image, or null for a local image.
    /// @param target selected target.
    /// @return stages to create immediately.
    static @Unmodifiable List<String> initialPhaseProgressStages(
            @Nullable ImageEntry image,
            FlashTarget target) {
        ArrayList<String> stages = new ArrayList<>();
        if (image != null) {
            stages.add("download");
            stages.add("materialize");
        }

        if (target.isFastbootDevice()) {
            stages.add("fastboot");
        } else {
            if (target.blockDevice() != null || !target.blockDevices().isEmpty()) {
                stages.add("prepare");
            }
            stages.add("flash");
            stages.add("verify");
        }

        return List.copyOf(stages);
    }

    /// Hides and invalidates phase progress rows.
    private void resetPhaseProgress() {
        phaseProgressGeneration++;
        clearPhaseProgressRows();
    }

    /// Removes all phase progress rows without changing the generation token.
    private void clearPhaseProgressRows() {
        phaseProgressRows.clear();
        phaseProgressBox.getChildren().clear();
        phaseProgressBox.setVisible(false);
        phaseProgressBox.setManaged(false);
    }

    /// Updates one phase progress row from a backend progress event.
    ///
    /// @param generation generation token for the active flash task.
    /// @param event backend progress event.
    private void updatePhaseProgress(long generation, ProgressEvent event) {
        if (generation != phaseProgressGeneration) {
            return;
        }

        phaseProgressBox.setVisible(true);
        phaseProgressBox.setManaged(true);
        PhaseProgressRow row = phaseProgressRows.computeIfAbsent(event.stage(), this::createPhaseProgressRow);
        row.message().setText(event.message());

        @Nullable Long currentBytes = event.currentBytes();
        @Nullable Long totalBytes = event.totalBytes();
        if (currentBytes != null && totalBytes != null && totalBytes > 0L) {
            double progress = progressValue(currentBytes, totalBytes);
            row.progressBar().setProgress(progress);
            row.percent().setText(percentText(progress));
        } else if (row.progressBar().getProgress() <= 0.0) {
            row.progressBar().setProgress(ProgressBar.INDETERMINATE_PROGRESS);
            row.percent().setText("");
        }
    }

    /// Creates a visual row for one progress stage.
    ///
    /// @param stage stable stage identifier.
    /// @return progress row.
    private PhaseProgressRow createPhaseProgressRow(String stage) {
        Label title = new Label();
        @Nullable String titleKey = phaseTitleKey(stage);
        if (titleKey == null) {
            title.setText(stage);
        } else {
            title.textProperty().bind(Messages.binding(titleKey));
        }
        title.getStyleClass().add("phase-progress-title");

        Label message = new Label();
        message.getStyleClass().add("phase-progress-message");
        message.setMinWidth(0);
        message.setMinHeight(Region.USE_PREF_SIZE);
        message.setMaxWidth(Double.MAX_VALUE);
        message.setWrapText(true);

        Label percent = new Label();
        percent.getStyleClass().add("phase-progress-percent");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox header = new HBox(10, title, spacer, percent);
        header.getStyleClass().add("phase-progress-header");
        header.setAlignment(Pos.CENTER_LEFT);
        header.setMaxWidth(Double.MAX_VALUE);

        MFXProgressBar rowProgressBar = new MFXProgressBar(ProgressBar.INDETERMINATE_PROGRESS);
        rowProgressBar.getStyleClass().add("phase-progress-bar");
        rowProgressBar.setMaxWidth(Double.MAX_VALUE);

        VBox container = new VBox(6, header, rowProgressBar, message);
        container.getStyleClass().add("phase-progress-row");
        container.setMaxWidth(Double.MAX_VALUE);
        phaseProgressBox.getChildren().add(container);
        return new PhaseProgressRow(message, percent, rowProgressBar);
    }

    /// Returns a bounded progress value for a byte counter pair.
    ///
    /// @param currentBytes current byte count.
    /// @param totalBytes total byte count.
    /// @return progress value in the JavaFX progress range.
    private static double progressValue(long currentBytes, long totalBytes) {
        return Math.max(0.0, Math.min(1.0, (double) currentBytes / (double) totalBytes));
    }

    /// Formats a compact percentage for a progress value.
    ///
    /// @param progress JavaFX progress value.
    /// @return percentage text.
    private static String percentText(double progress) {
        return String.format(Locale.ROOT, "%.0f%%", progress * 100.0);
    }

    /// Returns the localized title key for a progress stage.
    ///
    /// @param stage stable stage identifier.
    /// @return localized title key, or null for unknown stages.
    private static @Nullable String phaseTitleKey(String stage) {
        return switch (stage) {
            case "repo" -> "gui.progress.stage.repo";
            case "download" -> "gui.progress.stage.download";
            case "materialize" -> "gui.progress.stage.materialize";
            case "prepare" -> "gui.progress.stage.prepare";
            case "flash" -> "gui.progress.stage.flash";
            case "verify" -> "gui.progress.stage.verify";
            case "fastboot" -> "gui.progress.stage.fastboot";
            default -> null;
        };
    }

    /// Refreshes labels and enabled states from the current selections.
    private void refreshState() {
        @Nullable FlashTarget target = state.target();
        if (!hasImageSource() && !flashInProgress) {
            step = WizardStep.IMAGE;
        }
        osValue.setText(state.image() != null ? state.image().displayName() + " " + state.image().version()
                : state.localImage() != null ? localImageLabel() : "");
        storageValue.setText(target == null ? "" : target.blockDevice() != null ? target.blockDevice().displayName()
                : target.fastbootDevice() != null ? target.fastbootDevice().serial()
                : Messages.get("gui.wizard.partitions", target.blockDevices().size()));
        targetTitle.setText(Messages.get(requiresFastbootTarget() ? "gui.dialog.chooseFastbootDevice.header"
                : requiresPartitionTargets() ? "gui.dialog.choosePartitionStorageDevice.header"
                : "gui.dialog.chooseStorageDevice.header"));
        refreshActiveFlashSummary(target);
        imagePage.setVisible(step == WizardStep.IMAGE && !flashInProgress);
        targetPage.setVisible(step == WizardStep.TARGET && !flashInProgress);
        reviewPage.setVisible(step == WizardStep.REVIEW && !flashInProgress);
        activeFlashBox.setVisible(flashInProgress);
        WizardStep current = flashInProgress ? WizardStep.REVIEW : step;
        for (WizardStep entry : WizardStep.values()) {
            Button button = stepButtons.get(entry.ordinal());
            button.setDisable(busy.get() || entry.ordinal() > current.ordinal());
            button.pseudoClassStateChanged(javafx.css.PseudoClass.getPseudoClass("current"), entry == current);
        }
        refreshDevices.setDisable(busy.get());
        reviewButton.setDisable(!canFlash());

        settingsButton.setDisable(busy.get());
        catalogSurface.setDisable(busy.get());
        @Nullable ImageEntry selectedImage = state.image();
        downloadOsButton.setVisible(selectedImage != null && !state.imported());
        downloadOsButton.setDisable(busy.get()
                || selectedImage == null || state.imported()
                || !canDownloadSelectedImage(selectedImage));
        localImageButton.setDisable(localImageInProgress ? localImageCancellationRequested : busy.get());
        storageButton.setDisable(busy.get() || !canChooseTarget());
        targetConfirmed.setDisable(busy.get());
        flashButton.setDisable(step != WizardStep.REVIEW || showingResult || !targetConfirmed.isSelected() || !canFlash());
        cancelFlashButton.setDisable(!flashInProgress || cancellationRequested);
        refreshDownloadControls();
    }

    /// Updates the pause and resume action for the current download state.
    private void refreshDownloadControls() {
        boolean visible = downloadInProgress || downloadPaused;
        pauseDownloadButton.setVisible(visible);
        pauseDownloadButton.setManaged(visible);
        boolean otherTaskRunning = busy.get() && !downloadInProgress;
        pauseDownloadButton.setDisable(downloadPauseRequested && !downloadPaused || otherTaskRunning);
        pauseDownloadButton.setText(Messages.get(
                downloadPaused ? "gui.button.resumeDownload" : "gui.button.pauseDownload"));
    }

    /// Pauses a running image download or resumes a paused one.
    private void toggleDownloadPause() {
        if (downloadPaused) {
            resumePausedDownload();
            return;
        }
        requestDownloadPause();
    }

    /// Requests a pause of the running image download; the partial file is kept for resuming.
    private void requestDownloadPause() {
        if (!downloadInProgress || downloadPauseRequested) {
            return;
        }
        @Nullable Thread thread = currentBackgroundThread;
        if (thread == null || !thread.isAlive()) {
            return;
        }
        LOGGER.info("GUI image download pause requested.");
        pausedImage = downloadImage;
        downloadPauseRequested = true;
        refreshDownloadControls();
        if (statusLabel.textProperty().isBound()) {
            statusLabel.textProperty().unbind();
        }
        statusLabel.setText(Messages.get("gui.status.pausingDownload"));
        thread.interrupt();
    }

    /// Resumes the last paused image download from its partial file.
    private void resumePausedDownload() {
        @Nullable ImageEntry image = pausedImage;
        if (!downloadPaused || busy.get() || image == null) {
            return;
        }
        LOGGER.info("Resuming the paused GUI image download. atom=" + image.atom());
        downloadPaused = false;
        refreshDownloadControls();
        startDownload(image);
    }

    /// Shows the paused download state after the interrupted worker has stopped.
    private void showDownloadPaused() {
        downloadPaused = true;
        downloadInProgress = false;
        downloadPauseRequested = false;
        if (statusLabel.textProperty().isBound()) {
            statusLabel.textProperty().unbind();
        }
        statusLabel.setText(downloadPausedMessage(downloadCurrentBytes, downloadTotalBytes));
        refreshDownloadControls();
    }

    /// Formats the status text shown while an image download is paused.
    ///
    /// @param currentBytes downloaded bytes, or a negative value when unknown.
    /// @param totalBytes total byte count, or a negative value when unknown.
    /// @return localized paused status text.
    static String downloadPausedMessage(long currentBytes, long totalBytes) {
        if (currentBytes < 0L || totalBytes <= 0L) {
            return Messages.get("gui.status.downloadPausedUnknown");
        }
        return Messages.get("gui.status.downloadPaused",
                sizeLabel(currentBytes),
                percentText(progressValue(currentBytes, totalBytes)));
    }


    /// Formats the aggregate status text of an image download.
    ///
    /// @param message message of the current distfile.
    /// @param fileIndex one-based index of the current distfile.
    /// @param fileCount number of distfiles in the image.
    /// @param currentBytes downloaded bytes of the whole image.
    /// @param totalBytes declared size of the whole image.
    /// @param bytesPerSecond average transfer rate, or zero when unknown.
    /// @return localized status text.
    static String downloadProgressMessage(
            String message,
            int fileIndex,
            int fileCount,
            long currentBytes,
            long totalBytes,
            double bytesPerSecond) {
        String rate = bytesPerSecond <= 0.0
                ? Messages.get("gui.status.downloadRateUnknown")
                : Messages.get("gui.status.downloadRate", sizeLabel((long) bytesPerSecond));
        String eta = bytesPerSecond <= 0.0
                ? Messages.get("gui.status.downloadEtaUnknown")
                : etaText(Math.max(0L, totalBytes - currentBytes) / bytesPerSecond);
        if (fileCount <= 1) {
            return Messages.get("gui.status.downloadProgressSingle",
                    message, sizeLabel(currentBytes), sizeLabel(totalBytes), rate, eta);
        }
        return Messages.get("gui.status.downloadProgress",
                message, fileIndex, fileCount, sizeLabel(currentBytes), sizeLabel(totalBytes), rate, eta);
    }

    /// Formats a remaining-time value with hours, minutes and seconds.
    ///
    /// @param seconds remaining time in seconds.
    /// @return localized remaining-time text.
    static String etaText(double seconds) {
        long total = Math.max(0L, Math.round(seconds));
        if (total < 60L) {
            return Messages.get("gui.status.downloadEtaSeconds", total);
        }
        if (total < 3600L) {
            return Messages.get("gui.status.downloadEtaMinutes", total / 60L, total % 60L);
        }
        return Messages.get("gui.status.downloadEtaHours",
                total / 3600L, total % 3600L / 60L, total % 60L);
    }

    /// Refreshes the compact selection summary shown while flashing.
    ///
    /// @param target selected target, or null when incomplete.
    private void refreshActiveFlashSummary(@Nullable FlashTarget target) {
        activeManufacturerValue.setText(manufacturerLabel());
        activeBoardValue.setText(boardLabel());
        activeImageValue.setText(imageSourceLabel());
        activeTargetValue.setText(target == null ? targetNoneLabel() : targetLabel(target));
    }

    /// Download-only catalog entries cannot advance to device selection.
    private boolean canChooseTarget() {
        return hasImageSource() && (state.image() == null || state.image().isFlashable());
    }

    /// Returns whether the current state can start a flash operation.
    ///
    /// @return whether flashing can start.
    private boolean canFlash() {
        if (busy.get() || !hasImageSource()) {
            return false;
        }

        @Nullable FlashTarget target = state.target();
        if (target == null) {
            return false;
        }

        @Nullable ImageEntry image = state.image();
        if (image != null && !image.isFlashable()) {
            return false;
        }
        if (requiresFastbootTarget()) {
            return target.isFastbootDevice();
        }

        if (GuiSelectionRules.requiresPartitionTargets(image)) {
            return partitionTargetsReady(image, target, partitionSizes);
        }

        @Nullable BlockDevice blockDevice = target.blockDevice();
        return blockDevice != null && targetWritable(blockDevice)
                && !insufficientCapacity(blockDevice, singleImageBytes());
    }

    /// Returns whether exactly one image source is selected.
    ///
    /// @return whether an image source is selected.
    private boolean hasImageSource() {
        return (state.image() == null) != (state.localImage() == null);
    }

    /// Returns whether the selected catalog image requires a fastboot target.
    ///
    /// @return whether target selection should use fastboot devices.
    private boolean requiresFastbootTarget() {
        @Nullable ImageEntry image = state.image();
        return image != null && ProvisionStrategies.isFastboot(image.strategy());
    }

    /// Returns whether the selected catalog image requires partition-specific block targets.
    ///
    /// @return whether target selection should use multiple storage devices.
    private boolean requiresPartitionTargets() {
        return GuiSelectionRules.requiresPartitionTargets(state.image());
    }

    /// Returns the localized empty target label for the current strategy.
    ///
    /// @return empty target label.
    private String targetNoneLabel() {
        if (requiresFastbootTarget()) {
            return Messages.get("gui.value.fastboot.none");
        }
        if (requiresPartitionTargets()) {
            return Messages.get("gui.value.partitionStorage.none");
        }
        return Messages.get("gui.value.storage.none");
    }

    /// Returns a writable target error for a flash target.
    ///
    /// @param target selected target.
    /// @return localized error text, or null when the target is writable.
    private static @Nullable String targetWriteError(FlashTarget target) {
        @Nullable BlockDevice blockDevice = target.blockDevice();
        if (blockDevice != null && !targetWritable(blockDevice)) {
            return Messages.get("gui.dialog.blockedStorage.message", targetSafetyLabel(blockDevice));
        }

        for (Map.Entry<String, BlockDevice> entry : target.blockDevices().entrySet()) {
            if (!targetWritable(entry.getValue())) {
                return Messages.get(
                        "gui.dialog.blockedPartitionStorage.message",
                        entry.getKey(),
                        targetSafetyLabel(entry.getValue()));
            }
        }
        return null;
    }

    /// Builds the final destructive-operation confirmation content.
    ///
    /// @param target selected target device.
    /// @return confirmation content.
    private Node flashConfirmationContent(FlashTarget target) {
        Label sourceTitle = localizedLabel("gui.step.os");
        sourceTitle.getStyleClass().add("review-section-title");
        Label source = new Label();
        source.setWrapText(true);
        source.getStyleClass().add("review-identity");
        VBox sourceSection = new VBox(6, sourceTitle, source);
        @Nullable ImageEntry image = state.image();
        if (image != null) {
            source.setText(image.displayName() + " " + image.version());
            GridPane metadata = new GridPane();
            metadata.setHgap(14);
            metadata.setVgap(4);
            addReviewRow(metadata, 0, Messages.get("gui.dialog.confirmFlash.board"), boardLabel());
            addReviewRow(metadata, 1, Messages.get("gui.dialog.confirmFlash.manufacturer"), manufacturerLabel());
            sourceSection.getChildren().add(metadata);
        } else {
            source.setText(Objects.requireNonNull(state.localImage()).toAbsolutePath().toString());
        }

        Label targetHeading = localizedLabel("gui.dialog.confirmFlash.target");
        targetHeading.getStyleClass().add("review-section-title");
        VBox destination = new VBox(6, targetHeading);
        destination.getStyleClass().add("review-destination");
        if (target.blockDevice() != null) {
            sourceSection.getChildren().add(imageSizeHint());
            destination.getChildren().add(targetCellContent(target.blockDevice()));
        } else if (target.fastbootDevice() != null) {
            destination.getChildren().add(fastbootTargetCellContent(target.fastbootDevice()));
        } else {
            GridPane mappings = new GridPane();
            mappings.setHgap(14);
            mappings.setVgap(6);
            target.blockDevices().forEach((partition, device) ->
                    addReviewRow(mappings, mappings.getRowCount(), partitionName(partition),
                            targetLabel(device, partitionSizes.getOrDefault(partition, 0L))));
            if (partitionSizes.size() < target.blockDevices().size()) {
                sourceSection.getChildren().add(imageSizeHint());
            }
            destination.getChildren().add(mappings);
        }

        VBox content = new VBox(16, sourceSection, destination);
        content.setMinHeight(Region.USE_PREF_SIZE);
        return content;
    }


    /// Adds one row to a confirmation summary grid.
    ///
    /// @param summary target summary grid.
    /// @param row row index.
    /// @param name localized field name or partition identifier.
    /// @param valueText row value.
    private static void addReviewRow(GridPane summary, int row, String name, String valueText) {
        Label keyLabel = new Label(name);
        keyLabel.setWrapText(true);
        keyLabel.getStyleClass().add("confirmation-key");

        Label valueLabel = new Label(valueText);
        valueLabel.setMinWidth(0);
        valueLabel.setWrapText(true);
        valueLabel.getStyleClass().add("confirmation-value");
        GridPane.setHgrow(valueLabel, Priority.ALWAYS);

        summary.add(keyLabel, 0, row);
        summary.add(valueLabel, 1, row);
    }

    /// Formats the suppliers associated with the selected image target.
    ///
    /// @return supplier summary.
    private String manufacturerLabel() {
        if (state.localImage() != null) {
            return Messages.get("gui.value.skippedLocal");
        }
        @Nullable ImageEntry image = state.image();
        return image == null
                ? Messages.get("gui.value.manufacturer.none")
                : imageSuppliers(image);
    }

    /// Formats the board step label.
    ///
    /// @return board step label.
    private String boardLabel() {
        if (state.localImage() != null) {
            return Messages.get("gui.value.skippedLocal");
        }
        @Nullable ImageEntry image = state.image();
        return image == null ? Messages.get("gui.value.os.none") : imageHardware(image);
    }

    /// Lists the hardware and non-generic variants declared for the selected artifact.
    private static String imageHardware(ImageEntry image) {
        return String.join(", ", image.targets().stream().map(target ->
                boardDisplayName(target.board()) + (target.variant().isBlank() || target.variant().equals("generic")
                        ? "" : " (" + target.variant() + ")")).distinct().sorted().toList());
    }

    /// Labels catalog groups without implying that an unspecified board is compatible with every image.
    private static String boardDisplayName(String board) {
        if (board.isEmpty()) {
            return Messages.get("gui.value.board.unspecified");
        }
        return board.startsWith("cpu:") ? Messages.get("gui.value.board.processor", board.substring(4)) : board;
    }

    /// Formats the selected local image option.
    ///
    /// @return local image option label.
    private String localImageLabel() {
        @Nullable Path localImage = state.localImage();
        if (localImage == null) {
            return Messages.get("gui.value.local.none");
        }

        @Nullable Path fileName = localImage.getFileName();
        return Messages.get("gui.value.local.selected", fileName == null ? localImage : fileName);
    }

    /// Formats the selected image source.
    ///
    /// @return source label.
    private String imageSourceLabel() {
        @Nullable ImageEntry image = state.image();
        if (image != null) {
            return imageLabel(image, imageCacheStatus(image));
        }

        @Nullable Path localImage = state.localImage();
        if (localImage != null) {
            @Nullable Path fileName = localImage.getFileName();
            return Messages.get("gui.value.local.source", fileName == null ? localImage : fileName);
        }

        return Messages.get("gui.value.os.none");
    }


    /// Returns whether an image entry matches a search query.
    ///
    /// @param image image entry.
    /// @param query normalized query.
    /// @return whether the image matches.
    private static boolean imageMatches(ImageEntry image, String query) {
        return textMatches(image.displayName(), query)
                || textMatches(image.name(), query)
                || textMatches(image.slug(), query)
                || textMatches(image.strategy(), query)
                || textMatches(image.atom(), query)
                || textMatches(imageSupportLabel(image), query);
    }

    /// Matches search terms that describe one specific hardware association.
    private static boolean imageTargetMatches(ImageTarget target, String query) {
        return textMatches(target.manufacturer(), query)
                || textMatches(ManufacturerNames.displayName(target.manufacturer()), query)
                || textMatches(boardDisplayName(target.board()), query)
                || textMatches(target.variant(), query);
    }

    /// Returns whether a target device matches a search query.
    ///
    /// @param target target device.
    /// @param query normalized query.
    /// @return whether the target matches.
    private static boolean targetMatches(BlockDevice target, String query) {
        return textMatches(target.displayName(), query)
                || textMatches(targetPathText(target), query)
                || textMatches(targetSizeLabel(target), query)
                || textMatches(targetSafetyLabel(target), query)
                || textMatches(target.model(), query)
                || textMatches(target.busType(), query);
    }

    /// Returns whether a fastboot target matches a search query.
    ///
    /// @param target target device.
    /// @param query normalized query.
    /// @return whether the target matches.
    private static boolean fastbootTargetMatches(FastbootDevice target, String query) {
        return textMatches(target.displayName(), query)
                || textMatches(target.serial(), query)
                || textMatches(target.state(), query);
    }

    /// Returns whether text contains a normalized search query.
    ///
    /// @param text text to search.
    /// @param query normalized query.
    /// @return whether the text matches.
    private static boolean textMatches(@Nullable String text, String query) {
        return text != null && text.toLowerCase(Locale.ROOT).contains(query);
    }

    /// Refreshes the affected row after a download or import without resetting catalog filters.
    private void refreshCatalogCacheStatus(@Nullable ImageEntry image) {
        if (image == null || displayedCatalog == null || catalogList == null) {
            return;
        }
        var statuses = new LinkedHashMap<>(displayedCatalog.cacheStatuses());
        statuses.put(image.atom(), imageCacheStatus(image));
        displayedCatalog = new CatalogLoadResult(displayedCatalog.images(), Map.copyOf(statuses));
        catalogList.refresh();
    }

    /// Reads cache statuses for a list of images.
    ///
    /// @param images image entries.
    /// @return cache status map keyed by image atom.
    private @Unmodifiable Map<String, ImageCacheStatus> imageCacheStatuses(List<ImageEntry> images) {
        LinkedHashMap<String, ImageCacheStatus> result = new LinkedHashMap<>();
        for (ImageEntry image : images) {
            result.put(image.atom(), imageCacheStatus(image));
        }
        return Map.copyOf(result);
    }

    /// Reads the cache status for one image.
    ///
    /// @param image image entry.
    /// @return cache status, or unknown when status inspection fails.
    private ImageCacheStatus imageCacheStatus(ImageEntry image) {
        try {
            return services.images().cacheStatus(image);
        } catch (IOException _) {
            return ImageCacheStatus.unknown(image.distfiles().size());
        }
    }

    /// Returns a cached status for one image.
    ///
    /// @param cacheStatuses cache status map keyed by image atom.
    /// @param image image entry.
    /// @return cache status.
    private static ImageCacheStatus cacheStatus(
            Map<String, ImageCacheStatus> cacheStatuses,
            ImageEntry image) {
        @Nullable ImageCacheStatus cacheStatus = cacheStatuses.get(image.atom());
        return cacheStatus == null ? ImageCacheStatus.unknown(image.distfiles().size()) : cacheStatus;
    }


    /// Creates rich content for one image list cell.
    ///
    /// @param image image entry.
    /// @param cacheStatus image cache status.
    /// @return cell content.
    private static GridPane imageCellContent(ImageEntry image, ImageCacheStatus cacheStatus) {
        GridPane row = new GridPane();
        row.setAlignment(Pos.CENTER_LEFT);
        row.setHgap(12);
        for (int share : new int[]{49, 30, 21}) {
            ColumnConstraints column = new ColumnConstraints();
            column.setPercentWidth(share);
            row.getColumnConstraints().add(column);
        }
        row.add(catalogCellText(image.displayName(), image.atom()), 0, 0);
        row.add(catalogCellText(imageHardware(image), imageSuppliers(image)), 1, 0);
        Label support = statusPill(imageSupportLabel(image),
                image.isFlashable() ? "status-supported" : "status-blocked");
        Label cache = statusPill(imageCacheStatusLabel(cacheStatus), imageCacheStatusStyle(cacheStatus));
        VBox status = new VBox(3, support, cache);
        status.setAlignment(Pos.CENTER_RIGHT);
        row.add(status, 2, 0);
        row.setMouseTransparent(true);
        return row;
    }

    /// Pairs a scannable image attribute with its secondary identifier.
    private static VBox catalogCellText(String value, String detail) {
        Label title = new Label(value);
        title.setWrapText(true);
        title.getStyleClass().add("selection-title");
        Label secondary = new Label(detail);
        secondary.setWrapText(true);
        secondary.getStyleClass().add("selection-detail");
        VBox text = new VBox(3, title, secondary);
        text.setMinWidth(0);
        return text;
    }

    /// Creates rich content for one target list cell.
    ///
    /// @param target target device.
    /// @return cell content.
    private Node targetCellContent(BlockDevice target) {
        Label title = new Label(target.displayName());
        title.setWrapText(true);
        title.getStyleClass().add("selection-title");

        Label details = new Label(targetDetailsLabel(target));
        details.setWrapText(true);
        details.getStyleClass().add("selection-detail");

        long required = singleImageBytes();
        String style = insufficientCapacity(target, required) ? "status-blocked"
                : required > 0 ? "status-supported" : "status-neutral";
        Label status = statusPill(targetStatus(target, required), style);
        return deviceRow(title, details, status);
    }

    /// Creates rich content for one fastboot target list cell.
    ///
    /// @param target target device.
    /// @return cell content.
    private static Node fastbootTargetCellContent(FastbootDevice target) {
        Label title = new Label(target.displayName());
        title.setWrapText(true);
        title.getStyleClass().add("selection-title");

        Label details = new Label(Messages.get("gui.fastboot.details", target.serial(), target.state()));
        details.setWrapText(true);
        details.getStyleClass().add("selection-detail");

        Label status = statusPill(Messages.get("gui.fastboot.ready"), "status-supported");
        return deviceRow(title, details, status);
    }

    /// Keeps the device identity and state together above its path or serial.
    private static Node deviceRow(Label title, Label details, Label status) {
        HBox heading = new HBox(8, title, status);
        heading.setAlignment(Pos.CENTER_LEFT);
        VBox row = new VBox(4, heading, details);
        row.setMinWidth(0);
        return row;
    }

    /// Creates a compact status label.
    ///
    /// @param text label text.
    /// @param styleClass state-specific style class.
    /// @return status label.
    private static Label statusPill(String text, String styleClass) {
        Label label = new Label(text);
        label.setWrapText(true);
        label.getStyleClass().add("status-pill");
        label.getStyleClass().add(styleClass);
        return label;
    }

    /// Formats an image for list and summary display.
    ///
    /// @param image image entry.
    /// @param cacheStatus image cache status.
    /// @return display text.
    private String imageLabel(ImageEntry image, ImageCacheStatus cacheStatus) {
        return Messages.get(
                "gui.image.summary",
                image.displayName(),
                imageHardware(image),
                image.strategy(),
                imageSupportLabel(image),
                imageCacheStatusLabel(cacheStatus));
    }

    /// Formats the suppliers associated with the image.
    ///
    /// @param image image entry.
    /// @return distinct localized supplier names.
    private static String imageSuppliers(ImageEntry image) {
        return String.join(", ", image.targets().stream()
                .map(ImageTarget::manufacturer)
                .map(ManufacturerNames::displayName)
                .distinct()
                .sorted()
                .toList());
    }

    /// Formats the current flash support state for an image.
    ///
    /// @param image image entry.
    /// @return localized support label.
    private static String imageSupportLabel(ImageEntry image) {
        if (image.isFlashable()) {
            if (ProvisionStrategies.isFastboot(image.strategy())) {
                return Messages.get("gui.image.support.fastbootFlashable");
            }
            if (image.partitionMap().size() > 1) {
                return Messages.get("gui.image.support.partitionFlashable");
            }
            return Messages.get("gui.image.support.flashable");
        }
        if (image.support() == StrategySupport.UNKNOWN) {
            return Messages.get("gui.image.support.unknown");
        }
        if (ProvisionStrategies.isFastboot(image.strategy())) {
            return Messages.get("gui.image.support.noPartitions");
        }
        if (!ProvisionStrategies.isDD(image.strategy())) {
            return Messages.get("gui.image.support.writerUnsupported");
        }
        return Messages.get("gui.image.support.noPartitions");
    }

    /// Formats an image cache state.
    ///
    /// @param cacheStatus image cache status.
    /// @return localized cache label.
    private static String imageCacheStatusLabel(ImageCacheStatus cacheStatus) {
        return switch (cacheStatus.state()) {
            case COMPLETE -> Messages.get("gui.image.cache.cached");
            case PARTIAL -> Messages.get(
                    "gui.image.cache.partial",
                    cacheStatus.cachedDistfiles(),
                    cacheStatus.totalDistfiles());
            case EMPTY -> Messages.get("gui.image.cache.downloadRequired");
            case MANUAL_REQUIRED -> Messages.get("gui.image.cache.manualRequired");
            case UNKNOWN -> Messages.get("gui.image.cache.unknown");
        };
    }

    /// Chooses a style class for an image cache state.
    ///
    /// @param cacheStatus image cache status.
    /// @return style class.
    private static String imageCacheStatusStyle(ImageCacheStatus cacheStatus) {
        return switch (cacheStatus.state()) {
            case COMPLETE -> "status-supported";
            case PARTIAL -> "status-warning";
            case EMPTY, UNKNOWN -> "status-neutral";
            case MANUAL_REQUIRED -> "status-blocked";
        };
    }

    /// Formats a target for list and summary display.
    ///
    /// @param target target device.
    /// @return display text.
    private String targetLabel(FlashTarget target) {
        @Nullable BlockDevice blockDevice = target.blockDevice();
        if (blockDevice != null) {
            return targetLabel(blockDevice, singleImageBytes());
        }

        if (!target.blockDevices().isEmpty()) {
            return partitionTargetLabel(target.blockDevices());
        }

        @Nullable FastbootDevice fastbootDevice = target.fastbootDevice();
        if (fastbootDevice != null) {
            return fastbootTargetLabel(fastbootDevice);
        }

        return "";
    }

    /// Formats partition target mappings for summary display.
    ///
    /// @param targets partition targets.
    /// @return display text.
    private String partitionTargetLabel(@Unmodifiable Map<String, BlockDevice> targets) {
        ArrayList<String> entries = new ArrayList<>(targets.size());
        for (Map.Entry<String, BlockDevice> entry : targets.entrySet()) {
            entries.add(Messages.get("gui.target.partitionEntry", entry.getKey(),
                    targetLabel(entry.getValue(), partitionSizes.getOrDefault(entry.getKey(), 0L))));
        }
        return String.join(System.lineSeparator(), entries);
    }

    /// Formats a block target for list and summary display.
    ///
    /// @param target target device.
    /// @param required required size in bytes, or zero if unknown.
    /// @return display text.
    private static String targetLabel(BlockDevice target, long required) {
        String status = targetStatus(target, required);
        if (target.mounted() && !target.mountPoints().isEmpty()) {
            return Messages.get(
                    "gui.target.summaryMounted",
                    target.displayName(),
                    targetPathText(target),
                    targetSizeLabel(target),
                    mountPointsLabel(target),
                    status);
        }

        return Messages.get(
                "gui.target.summary",
                target.displayName(),
                targetPathText(target),
                targetSizeLabel(target),
                status);
    }

    /// Returns the single DD image size, or zero if it has not been unpacked yet.
    private long singleImageBytes() {
        return !requiresPartitionTargets() && partitionSizes.size() == 1
                ? partitionSizes.values().iterator().next() : 0L;
    }

    /// Shows the write size beside the partition it belongs to.
    private String partitionName(String partition) {
        @Nullable Long size = partitionSizes.get(partition);
        return size == null ? partition : partition + " (" + sizeLabel(size) + ")";
    }

    /// Distinguishes a download estimate from the space needed on the device.
    private Label imageSizeHint() {
        long required = singleImageBytes();
        @Nullable ImageEntry image = state.image();
        long download = image == null ? 0L : ImageProgressAggregator.declaredBytes(image);
        String text = required > 0 ? Messages.get("gui.target.imageSize", sizeLabel(required))
                : download > 0 ? Messages.get("gui.target.downloadSize", sizeLabel(download))
                : Messages.get("gui.target.pendingSize");
        Label hint = new Label(text);
        hint.getStyleClass().add("selection-detail");
        hint.setWrapText(true);
        return hint;
    }

    /// Describes whether this device can hold the selected image.
    private static String targetStatus(BlockDevice target, long required) {
        if (insufficientCapacity(target, required)) {
            return Messages.get("gui.target.tooSmall");
        }
        String safety = targetSafetyLabel(target);
        return safety.isEmpty() ? Messages.get(required > 0 ? "gui.target.ready" : "gui.target.pending") : safety;
    }

    /// Formats a fastboot target for list and summary display.
    ///
    /// @param target target device.
    /// @return display text.
    private static String fastbootTargetLabel(FastbootDevice target) {
        return Messages.get("gui.fastboot.summary", target.serial(), target.state());
    }

    /// Formats a target size.
    ///
    /// @param target target device.
    /// @return human-readable target size.
    private static String targetSizeLabel(BlockDevice target) {
        long size = target.sizeBytes();
        return size <= 0L ? Messages.get("gui.target.sizeUnknown") : sizeLabel(size);
    }

    /// Formats a byte count for display.
    ///
    /// @param bytes byte count.
    /// @return human-readable size.
    static String sizeLabel(long bytes) {
        double value = bytes;
        int unitIndex = 0;
        while (value >= 1024.0 && unitIndex < SIZE_UNITS.size() - 1) {
            value /= 1024.0;
            unitIndex++;
        }
        if (unitIndex == 0) {
            return String.format(Locale.ROOT, "%d %s", bytes, SIZE_UNITS.get(unitIndex));
        }
        return String.format(Locale.ROOT, "%.1f %s", value, SIZE_UNITS.get(unitIndex));
    }

    /// Converts a target path to display text.
    ///
    /// @param target target device.
    /// @return printable target path.
    private static String targetPathText(BlockDevice target) {
        String text = target.path().toString();
        if (text.startsWith("\\\\.\\PHYSICALDRIVE") && text.endsWith("\\")) {
            return text.substring(0, text.length() - 1);
        }
        return text;
    }

    /// Formats target details for list display.
    ///
    /// @param target target device.
    /// @return target details.
    private static String targetDetailsLabel(BlockDevice target) {
        if (target.mounted() && !target.mountPoints().isEmpty()) {
            return Messages.get(
                    "gui.target.detailsMounted",
                    targetPathText(target),
                    targetSizeLabel(target),
                    mountPointsLabel(target));
        }
        return Messages.get("gui.target.details", targetPathText(target), targetSizeLabel(target));
    }

    /// Formats known mount points for one target.
    ///
    /// @param target target device.
    /// @return mount point label.
    private static String mountPointsLabel(BlockDevice target) {
        return String.join(", ", target.mountPoints());
    }

    /// Formats target safety flags.
    ///
    /// @param target target device.
    /// @return safety label, or empty string when no warning applies.
    private static String targetSafetyLabel(BlockDevice target) {
        ArrayList<String> flags = new ArrayList<>(3);
        if (target.system()) {
            flags.add(Messages.get("gui.target.system"));
        }
        if (target.mounted()) {
            if (target.mountPoints().isEmpty()) {
                flags.add(Messages.get(targetPreparablyMounted(target)
                        ? "gui.target.mountedWillDismount"
                        : "gui.target.mounted"));
            } else {
                flags.add(Messages.get(targetPreparablyMounted(target)
                        ? "gui.target.mountedWithPointsWillDismount"
                        : "gui.target.mountedWithPoints", mountPointsLabel(target)));
            }
        }
        if (target.readOnly()) {
            flags.add(Messages.get("gui.target.readOnly"));
        }
        if (flags.isEmpty()) {
            return "";
        }

        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < flags.size(); i++) {
            if (i > 0) {
                builder.append(", ");
            }
            builder.append(flags.get(i));
        }
        if (targetWritable(target)) {
            return builder.toString();
        }
        return Messages.get("gui.target.blocked", builder);
    }

    /// Shows an informational dialog.
    ///
    /// @param title dialog title.
    /// @param message dialog message.
    private void showInfo(String title, String message) {
        showMessageDialog(title, message, "material-info-dialog");
    }

    /// Shows an error dialog.
    ///
    /// @param title dialog title.
    /// @param message dialog message.
    private void showError(String title, @Nullable String message) {
        String text = message == null || message.isBlank() ? Messages.get("gui.dialog.unknownFailure") : message;
        @Nullable String logFile = RuyiLogging.currentLogFileText();
        if (logFile != null) {
            text = text + System.lineSeparator() + System.lineSeparator() + Messages.get("gui.dialog.logFile", logFile);
        }
        showMessageDialog(
                title,
                text,
                "material-error-dialog");
    }

    /// Shows a MaterialFX message dialog on the JavaFX application thread.
    ///
    /// @param title dialog title.
    /// @param message dialog message.
    /// @param styleClass dialog style class.
    private void showMessageDialog(String title, String message, String styleClass) {
        Runnable action = () -> showMaterialDialog(
                title,
                title,
                messageContent(message),
                "gui.dialog.ok",
                styleClass,
                false,
                null,
                null);

        if (Platform.isFxApplicationThread()) {
            action.run();
        } else {
            Platform.runLater(action);
        }
    }

    /// Shows a MaterialFX selection dialog.
    ///
    /// @param title dialog title.
    /// @param header dialog header.
    /// @param content dialog content.
    /// @param canConfirm whether the dialog can be confirmed, or null when the content has no
    ///        selection to satisfy.
    /// @return whether the user accepted the dialog.
    private boolean showSelectionDialog(
            String title,
            String header,
            Node content,
            @Nullable ObservableBooleanValue canConfirm) {
        return showConfirmationDialog(
                title,
                header,
                content,
                "gui.dialog.select",
                "material-selection-dialog",
                null,
                canConfirm);
    }

    /// Shows a MaterialFX selection dialog whose header is rendered inside the content area.
    ///
    /// @param title dialog title.
    /// @param content dialog content.
    /// @param selectionView list view whose items confirm the dialog on double-click.
    /// @param canConfirm whether the dialog can be confirmed with the current selection.
    /// @return whether the user accepted the dialog.
    private boolean showSearchableSelectionDialog(
            String title,
            Node content,
            Control selectionView,
            @Nullable ObservableBooleanValue canConfirm) {
        return showConfirmationDialog(
                title,
                "",
                content,
                "gui.dialog.select",
                "material-search-selection-dialog",
                selectionView,
                canConfirm);
    }

    /// Shows a MaterialFX confirmation dialog with custom content.
    ///
    /// @param title dialog title.
    /// @param header dialog header.
    /// @param content dialog content.
    /// @param confirmKey confirm button message key.
    /// @param styleClass dialog style class.
    /// @param doubleClickSelectionView list view that confirms the dialog when an item is
    ///        double-clicked, or null to keep confirmation on the confirm button only.
    /// @param canConfirm whether the dialog can be confirmed with the current selection, or null
    ///        when the dialog has no selection to satisfy.
    /// @return whether the user accepted the dialog.
    private boolean showConfirmationDialog(
            String title,
            String header,
            Node content,
            String confirmKey,
            String styleClass,
            @Nullable Control doubleClickSelectionView,
            @Nullable ObservableBooleanValue canConfirm) {
        return showMaterialDialog(
                title,
                header,
                content,
                confirmKey,
                styleClass,
                true,
                doubleClickSelectionView,
                canConfirm);
    }

    /// Shows the available application update actions.
    ///
    /// @param release            available release.
    /// @param installerAvailable whether this platform has a published installer.
    /// @return selected update action.
    private UpdateDecision showAvailableUpdateDialog(UpdateRelease release, boolean installerAvailable) {
        AtomicReference<UpdateDecision> decision = new AtomicReference<>(UpdateDecision.LATER);
        Label message = messageContent(Messages.get(
                installerAvailable
                        ? "gui.dialog.updateAvailable.message"
                        : "gui.dialog.updateAvailable.noInstaller",
                release.version(),
                updateChecker.current().version(),
                Messages.get("gui.settings.updateChannel." + release.channel().token())));
        MFXButton skipButton = dialogActionButton("gui.dialog.updateAvailable.skip", "dialog-secondary-button");
        MFXButton laterButton = dialogActionButton("gui.dialog.updateAvailable.later", "dialog-secondary-button");
        @Nullable MFXButton installButton = installerAvailable
                ? dialogActionButton("gui.dialog.updateAvailable.install", "dialog-primary-button")
                : null;
        MFXGenericDialogBuilder dialogBuilder = MFXGenericDialogBuilder.build()
                .setHeaderText(Messages.get("gui.dialog.updateAvailable"))
                .setContent(message)
                .setShowClose(false)
                .setShowMinimize(false)
                .setShowAlwaysOnTop(false)
                .addStyleClasses("material-dialog", "material-update-dialog");
        @Nullable String stylesheet = applicationStylesheet();
        if (stylesheet != null) {
            dialogBuilder.addStylesheets(stylesheet);
        }
        if (installButton == null) {
            dialogBuilder.addActions(skipButton, laterButton);
        } else {
            dialogBuilder.addActions(skipButton, laterButton, installButton);
        }

        MFXStageDialogBuilder stageBuilder = MFXStageDialogBuilder.build()
                .setContent(dialogBuilder.get())
                .setOwnerNode(root)
                .setCenterInOwnerNode(true)
                .setScrimOwner(true)
                .setScrimStrength(0.35)
                .setDraggable(true)
                .setOverlayClose(false)
                .initModality(Modality.WINDOW_MODAL)
                .setTitle(Messages.get("gui.dialog.updateAvailable"));
        @Nullable Window owner = ownerWindow();
        if (owner != null) {
            stageBuilder.initOwner(owner);
        }

        MFXStageDialog dialog = stageBuilder.get();
        skipButton.setOnAction(_ -> {
            decision.set(UpdateDecision.SKIP);
            dialog.close();
        });
        laterButton.setOnAction(_ -> dialog.close());
        if (installButton != null) {
            installButton.setOnAction(_ -> {
                decision.set(UpdateDecision.INSTALL);
                dialog.close();
            });
        }
        dialog.showAndWait();
        dialog.dispose();
        return decision.get();
    }

    /// Shows a modal dialog with an optional cancel action.
    ///
    /// @param title dialog title.
    /// @param header dialog header.
    /// @param content dialog content.
    /// @param confirmKey message key of the confirm action.
    /// @param styleClass dialog style class.
    /// @param showCancel whether to show the cancel action.
    /// @param doubleClickSelectionView selection view that accepts the dialog on double click, or null.
    /// @param canConfirm whether the confirm action is enabled, or null when it is always enabled.
    /// @return whether the confirm action was chosen.
    private boolean showMaterialDialog(
            String title,
            String header,
            Node content,
            String confirmKey,
            String styleClass,
            boolean showCancel,
            @Nullable Control doubleClickSelectionView,
            @Nullable ObservableBooleanValue canConfirm) {
        AtomicBoolean accepted = new AtomicBoolean();
        @Nullable MFXButton cancelButton = showCancel
                ? dialogActionButton("gui.dialog.cancel", "dialog-secondary-button")
                : null;
        MFXButton confirmButton = dialogActionButton(confirmKey, "dialog-primary-button");
        MFXGenericDialogBuilder dialogBuilder = MFXGenericDialogBuilder.build()
                .setHeaderText(header)
                .setContent(content)
                .setShowClose(false)
                .setShowMinimize(false)
                .setShowAlwaysOnTop(false)
                .addStyleClasses("material-dialog", styleClass);
        @Nullable String stylesheet = applicationStylesheet();
        if (stylesheet != null) {
            dialogBuilder.addStylesheets(stylesheet);
        }
        if (cancelButton == null) {
            dialogBuilder.addActions(confirmButton);
        } else {
            dialogBuilder.addActions(cancelButton, confirmButton);
        }
        MFXGenericDialog dialogContent = dialogBuilder.get();
        MFXStageDialogBuilder builder = MFXStageDialogBuilder.build()
                .setContent(dialogContent)
                .setOwnerNode(root)
                .setCenterInOwnerNode(true)
                .setScrimOwner(true)
                .setScrimStrength(0.35)
                .setDraggable(true)
                .setOverlayClose(false)
                .initModality(Modality.WINDOW_MODAL)
                .setTitle(title);
        @Nullable Window owner = ownerWindow();
        if (owner != null) {
            builder.initOwner(owner);
        }

        MFXStageDialog dialog = builder.get();
        if (cancelButton != null) {
            cancelButton.setOnAction(_ -> dialog.close());
        }
        if (canConfirm != null) {
            confirmButton.disableProperty().bind(Bindings.not(canConfirm));
        }
        confirmButton.setOnAction(_ -> {
            accepted.set(true);
            dialog.close();
        });
        if (doubleClickSelectionView != null) {
            installDoubleClickAccept(doubleClickSelectionView, () -> {
                if (canConfirm == null || canConfirm.get()) {
                    accepted.set(true);
                    dialog.close();
                }
            });
        }
        installDialogKeyHandling(dialogContent, dialog::close, () -> {
            if (!confirmButton.isDisabled()) {
                accepted.set(true);
                dialog.close();
            }
        });
        dialog.setOnShown(_ -> requestInitialDialogFocus(content, confirmButton));
        dialog.showAndWait();
        dialog.dispose();
        return accepted.get();
    }

    /// Installs the Escape and Enter shortcuts of a dialog.
    ///
    /// Enter activates the focused button when it is one, so pressing Enter on a focused cancel
    /// button cancels the dialog instead of confirming it, and pressing Enter on a focused confirm
    /// button confirms it. Every other focused control, such as a text field or a list view, falls
    /// back to the dialog's primary action. The activation is performed here rather than left to the
    /// focused button because JavaFX only maps Enter to buttons on some platforms. Escape always
    /// cancels.
    ///
    /// @param content node that receives the keyboard events.
    /// @param cancel action performed when Escape is pressed.
    /// @param confirm action performed when Enter is pressed and the focus is not a button.
    static void installDialogKeyHandling(Node content, Runnable cancel, Runnable confirm) {
        content.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            switch (event.getCode()) {
                case ESCAPE -> {
                    event.consume();
                    cancel.run();
                }
                case ENTER -> {
                    event.consume();
                    @Nullable Node focusOwner = focusedNode(content);
                    if (focusOwner instanceof ButtonBase button) {
                        button.fire();
                    } else {
                        confirm.run();
                    }
                }
                default -> {
                }
            }
        });
    }

    /// Returns the node that currently owns keyboard focus inside a dialog.
    ///
    /// @param content dialog content.
    /// @return focused node, or null when the content is not attached or nothing holds focus.
    static @Nullable Node focusedNode(Node content) {
        @Nullable Scene scene = content.getScene();
        return scene == null ? null : scene.getFocusOwner();
    }

    /// Moves keyboard focus into a dialog when it is shown.
    ///
    /// @param content dialog content.
    /// @param fallback node that receives the focus when the content has no search field.
    private static void requestInitialDialogFocus(Node content, Node fallback) {
        @Nullable Node searchField = content.lookup(".selection-search");
        (searchField == null ? fallback : searchField).requestFocus();
    }

    /// Accepts a selection dialog when one of its items is double-clicked.
    ///
    /// The dialog buttons keep their behavior; double-clicking a selectable cell only performs the
    /// same confirmation as the primary action button. The handler is registered as an event
    /// filter so that list skins which consume mouse clicks cannot swallow the gesture.
    ///
    /// @param selectionView selection list view.
    /// @param accept action that accepts and closes the dialog.
    private static void installDoubleClickAccept(Control selectionView, Runnable accept) {
        selectionView.addEventFilter(MouseEvent.MOUSE_CLICKED, event -> {
            if (event.getButton() == MouseButton.PRIMARY
                    && event.getClickCount() == 2
                    && selectableCell(event.getTarget()) != null) {
                accept.run();
            }
        });
    }

    /// Finds the selectable list cell that contains a mouse event target.
    ///
    /// @param target mouse event target.
    /// @return containing selection cell, or null when the event did not hit a selectable item.
    private static @Nullable Cell<?> selectableCell(@Nullable Object target) {
        Node node = target instanceof Node eventNode ? eventNode : null;
        while (node != null) {
            if (node instanceof Cell<?> cell) {
                return cell.isEmpty() ? null : cell;
            }
            node = node.getParent();
        }
        return null;
    }

    /// Creates a MaterialFX dialog button.
    ///
    /// @param key message key.
    /// @param styleClass button style class.
    /// @return dialog action button.
    private static MFXButton dialogActionButton(String key, String styleClass) {
        MFXButton button = localizedButton(key);
        button.getStyleClass().add("dialog-button");
        button.getStyleClass().add(styleClass);
        return button;
    }

    /// Creates wrapped message content for MaterialFX dialogs.
    ///
    /// @param message message text.
    /// @return message content label.
    private static Label messageContent(String message) {
        Label label = new Label(message);
        label.setWrapText(true);
        label.getStyleClass().add("dialog-message");
        return label;
    }

    /// Returns the current window owner.
    ///
    /// @return owner window, or null before the root is attached to a scene.
    private @Nullable Window ownerWindow() {
        return root.getScene() == null ? null : root.getScene().getWindow();
    }

    /// Returns the application stylesheet URL for independent dialog scenes.
    ///
    /// @return stylesheet URL, or null when the resource is unavailable.
    private static @Nullable String applicationStylesheet() {
        URL stylesheet = MainWindow.class.getResource("/org/glavo/ruyi/imager/gui/application.css");
        return stylesheet == null ? null : stylesheet.toExternalForm();
    }

    /// Actions available from the application update prompt.
    private enum UpdateDecision {
        /// Download, verify, and start the installer.
        INSTALL,

        /// Suppress this exact release during automatic checks.
        SKIP,

        /// Dismiss the prompt without persisting a decision.
        LATER
    }

    /// Result of loading the image catalog for the image picker.
    ///
    /// @param images browsable catalog entries.
    /// @param cacheStatuses cache statuses keyed by image atom.
    @NotNullByDefault
    record CatalogLoadResult(@Unmodifiable List<ImageEntry> images,
                                     @Unmodifiable Map<String, ImageCacheStatus> cacheStatuses) {
    }

    /// Holds the current guided workflow selections.
    ///
    /// @param image selected operating system image.
    /// @param localImage selected local image file.
    /// @param target selected target device.
    /// @param imported whether the selected catalog entry was prepared from local files.
    @NotNullByDefault
    private record WizardState(
            @Nullable ImageEntry image,
            @Nullable Path localImage,
            @Nullable FlashTarget target,
            boolean imported) {
        /// Creates a selection without an imported catalog entry.
        private WizardState(@Nullable ImageEntry image, @Nullable Path localImage, @Nullable FlashTarget target) {
            this(image, localImage, target, false);
        }

        /// Replaces the destination without changing how the source was selected.
        private WizardState withTarget(@Nullable FlashTarget target) {
            return new WizardState(image, localImage, target, imported);
        }
    }

    /// Pages of the user-driven flashing workflow.
    @NotNullByDefault
    private enum WizardStep { IMAGE, TARGET, REVIEW }

    /// JavaFX controls for one flash phase progress row.
    ///
    /// @param message latest stage message label.
    /// @param percent compact percentage label.
    /// @param progressBar stage progress bar.
    @NotNullByDefault
    private record PhaseProgressRow(
            Label message,
            Label percent,
            MFXProgressBar progressBar) {
    }
}
