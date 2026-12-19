package app.arifnurrohim.diskusage;

import android.Manifest;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.Settings;
import android.view.MotionEvent;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.PopupMenu;
import android.widget.ProgressBar;
import android.widget.TextView;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class MainActivity extends BaseActivity {

    private static final int TAB_MAP = 0;
    private static final int TAB_FILES = 1;
    private static final int TAB_FOLDERS = 2;
    private static final int TAB_TYPES = 3;
    private static final int REQUEST_STORAGE = 1001;

    private final int[] navItems = {R.id.nav_map, R.id.nav_files, R.id.nav_folders, R.id.nav_types};
    private final int[] navIcons = {R.id.nav_map_icon, R.id.nav_files_icon, R.id.nav_folders_icon, R.id.nav_types_icon};
    private final int[] navLabels = {R.id.nav_map_label, R.id.nav_files_label, R.id.nav_folders_label, R.id.nav_types_label};
    private final int[] tabViews = {R.id.view_map, R.id.view_files, R.id.view_folders, R.id.view_types};

    private int activeTab = TAB_FILES;
    private int appliedTheme;
    private boolean scanning;
    private boolean scanAfterPermission;
    private boolean autoScanScheduled;

    private Scanner scanner;
    private Thread scanThread;
    private Scanner.Result result;
    private Node mapCurrent;
    private Node folderCurrent;
    private Category typeFilter;
    private String filesQuery = "";
    private String foldersQuery = "";
    private boolean suppressClick;
    private long lastScanAt;

    private TreemapView treemap;
    private ListView filesList;
    private ListView foldersList;
    private EditText filesSearch;
    private EditText foldersSearch;
    private ListView typesList;
    private FileAdapter fileAdapter;
    private FolderContentAdapter folderAdapter;
    private TypeAdapter typeAdapter;

    private TextView topStorageText;
    private TextView summaryText;
    private ProgressBar summaryProgress;
    private TextView lastScanText;
    private TextView mapBreadcrumb;
    private ImageView mapUp;
    private TextView filesSort;
    private TextView filesCount;
    private TextView foldersBreadcrumb;
    private ImageView foldersUp;
    private TextView foldersEmpty;
    private TextView typesTotal;
    private TextView selectionText;
    private TextView selectionAll;
    private LinearLayout selectionBar;
    private LinearLayout scanOverlay;
    private TextView scanTitle;
    private TextView scanDetail;
    private TextView scanCounts;
    private LinearLayout emptyState;
    private TextView emptyTitle;
    private TextView emptySubtitle;
    private TextView emptyAction;
    private LinearLayout scanFab;
    private TextView scanFabText;

    private final List<StorageUtil.Storage> storages = new ArrayList<>();
    private final Set<String> selectedStorages = new LinkedHashSet<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        appliedTheme = Prefs.themeRes(this);
        setContentView(R.layout.activity_main);
        applyWindowInsets();

        bindViews();
        setupTabs();

        storages.addAll(StorageUtil.list(this));
        selectedStorages.addAll(Prefs.selectedStorages(this));
        validateStorageSelection();

        if (Prefs.keepScreenOn(this)) {
            getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        }

        treemap.setListener(new TreemapView.Listener() {
            @Override
            public void onDirectory(Node node) {
                mapCurrent = node;
                treemap.setCurrent(node);
                updateMapBreadcrumb();
            }

            @Override
            public void onFile(Node node) {
                showFileDialog(node);
            }
        });

        scanFab.setOnClickListener(v -> startScan());
        findViewById(R.id.top_settings).setOnClickListener(v ->
                startActivity(new Intent(this, SettingsActivity.class)));
        findViewById(R.id.top_storage).setOnClickListener(v -> showStorageDialog());
        findViewById(R.id.scan_cancel).setOnClickListener(v -> cancelScan());
        mapUp.setOnClickListener(v -> mapUp());
        foldersUp.setOnClickListener(v -> foldersUp());

        selectionDelete();
        selectionAll.setOnClickListener(v -> {
            int count = selectionCount();
            int selectable = selectionSelectableCount();
            if (count > 0 && count == selectable) {
                clearSelection();
            } else {
                selectAll();
            }
        });
        fileAdapter.setListener(this::updateSelectionBar);
        folderAdapter.setListener(this::updateSelectionBar);
        filesSearch.addTextChangedListener(new SimpleTextWatcher() {
            @Override
            public void afterTextChanged(String text) {
                filesQuery = text.trim();
                refreshFiles();
            }
        });
        foldersSearch.addTextChangedListener(new SimpleTextWatcher() {
            @Override
            public void afterTextChanged(String text) {
                foldersQuery = text.trim();
                refreshFolders();
            }
        });
        filesList.setOnItemClickListener((parent, view, position, id) -> {
            if (suppressClick) {
                suppressClick = false;
                return;
            }
            openFile(fileAdapter.getItem(position));
        });
        filesList.setOnItemLongClickListener((parent, view, position, id) -> {
            showFileDialog(fileAdapter.getItem(position));
            return true;
        });
        foldersList.setOnItemClickListener((parent, view, position, id) -> {
            if (suppressClick) {
                suppressClick = false;
                return;
            }
            Node node = folderAdapter.getItem(position);
            if (node.directory) {
                loadFolderChildrenAsync(node);
                folderCurrent = node;
                refreshFolders();
            } else {
                openFile(node);
            }
        });
        foldersList.setOnItemLongClickListener((parent, view, position, id) -> {
            Node node = folderAdapter.getItem(position);
            if (node.directory) {
                return false;
            }
            showFileDialog(node);
            return true;
        });
        filesSort.setOnClickListener(this::showSortMenu);
        findViewById(R.id.types_show_all).setOnClickListener(v -> {
            typeFilter = null;
            setActiveTab(TAB_FILES);
            refreshFiles();
            filesList.setSelection(0);
        });
        typesList.setOnItemClickListener((parent, view, position, id) -> {
            typeFilter = typeAdapter.getItem(position).category;
            setActiveTab(TAB_FILES);
            refreshFiles();
            filesList.setSelection(0);
        });

        summaryProgress.getProgressDrawable().setTint(Colors.accent(this));

        updateStorageSummary();
        updateFilesSortLabel();
        setActiveTab(TAB_FILES);
        applyMapSetting();
        refreshAll();

        loadCachedScan();
        if (!hasAccess()) {
            showPermissionIntro();
        } else {
            scheduleAutoScan();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (appliedTheme != Prefs.themeRes(this)) {
            recreate();
            return;
        }
        storages.clear();
        storages.addAll(StorageUtil.list(this));
        validateStorageSelection();
        updateStorageSummary();
        applyMapSetting();
        refreshFiles();
        refreshFolders();
        if (scanAfterPermission && hasAccess()) {
            scanAfterPermission = false;
            scheduleAutoScan();
        }
    }

    @Override
    protected void onDestroy() {
        if (scanner != null) {
            scanner.cancel();
        }
        super.onDestroy();
    }

    private void bindViews() {
        topStorageText = findViewById(R.id.top_storage_text);
        summaryText = findViewById(R.id.summary_text);
        summaryProgress = findViewById(R.id.summary_progress);
        lastScanText = findViewById(R.id.last_scan_text);
        mapBreadcrumb = findViewById(R.id.map_breadcrumb);
        mapUp = findViewById(R.id.map_up);
        filesSort = findViewById(R.id.files_sort);
        filesCount = findViewById(R.id.files_count);
        foldersBreadcrumb = findViewById(R.id.folders_breadcrumb);
        foldersUp = findViewById(R.id.folders_up);
        foldersEmpty = findViewById(R.id.folders_empty);
        typesTotal = findViewById(R.id.types_total);
        selectionText = findViewById(R.id.selection_text);
        selectionAll = findViewById(R.id.selection_all);
        selectionBar = findViewById(R.id.selection_bar);
        scanOverlay = findViewById(R.id.scan_overlay);
        scanTitle = findViewById(R.id.scan_title);
        scanDetail = findViewById(R.id.scan_detail);
        scanCounts = findViewById(R.id.scan_counts);
        emptyState = findViewById(R.id.empty_state);
        emptyTitle = findViewById(R.id.empty_title);
        emptySubtitle = findViewById(R.id.empty_subtitle);
        emptyAction = findViewById(R.id.empty_action);
        scanFab = findViewById(R.id.scan_fab);
        scanFabText = findViewById(R.id.scan_fab_text);

        treemap = findViewById(R.id.map_view);
        filesList = findViewById(R.id.files_list);
        foldersList = findViewById(R.id.folders_list);
        filesSearch = findViewById(R.id.files_search);
        foldersSearch = findViewById(R.id.folders_search);
        typesList = findViewById(R.id.types_list);

        fileAdapter = new FileAdapter(this);
        folderAdapter = new FolderContentAdapter(this);
        typeAdapter = new TypeAdapter(this);
        filesList.setAdapter(fileAdapter);
        foldersList.setAdapter(folderAdapter);
        typesList.setAdapter(typeAdapter);
        setupWhitelistSwipe(filesList, fileAdapter::getItem);
        setupWhitelistSwipe(foldersList, folderAdapter::getItem);
    }

    private void setupTabs() {
        for (int i = 0; i < navItems.length; i++) {
            final int tab = i;
            findViewById(navItems[i]).setOnClickListener(v -> setActiveTab(tab));
        }
    }

    private void applyMapSetting() {
        boolean enabled = Prefs.mapEnabled(this);
        findViewById(R.id.nav_map).setVisibility(enabled ? View.VISIBLE : View.GONE);
        if (!enabled && activeTab == TAB_MAP) {
            setActiveTab(TAB_FILES);
        }
    }

    private void setActiveTab(int tab) {
        if (tab == TAB_MAP && !Prefs.mapEnabled(this)) {
            tab = TAB_FILES;
        }
        activeTab = tab;
        int accent = Colors.accent(this);
        int dim = Colors.textDim(this);
        for (int i = 0; i < navItems.length; i++) {
            boolean selected = i == tab;
            findViewById(tabViews[i]).setVisibility(selected ? View.VISIBLE : View.GONE);
            ImageView icon = findViewById(navIcons[i]);
            icon.setColorFilter(selected ? accent : dim);
            icon.setBackgroundResource(selected ? R.drawable.bg_nav_selected : 0);
            TextView label = findViewById(navLabels[i]);
            label.setTextColor(selected ? accent : dim);
        }
        if (tab == TAB_MAP) {
            treemap.setCurrent(mapCurrent == null ? result == null ? null : result.root : mapCurrent);
            updateMapBreadcrumb();
        } else if (tab == TAB_FOLDERS) {
            refreshFolders();
        } else if (tab == TAB_TYPES) {
            refreshTypes();
        }
        updateSelectionBar();
    }

    private boolean hasAccess() {
        if (Prefs.enableRoot(this)) {
            return true;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            return Environment.isExternalStorageManager();
        }
        return checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED;
    }

    private void showPermissionIntro() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.permission_title)
                .setMessage(R.string.permission_message)
                .setPositiveButton(R.string.grant_access, (dialog, which) -> requestAccess())
                .setNegativeButton(R.string.not_now, null)
                .show();
        showEmptyState(R.string.permission_title, R.string.permission_short, R.string.grant_access,
                this::requestAccess);
    }

    private void requestAccess() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            scanAfterPermission = true;
            Intent intent = new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                    Uri.parse("package:" + getPackageName()));
            try {
                startActivity(intent);
            } catch (Exception e) {
                try {
                    startActivity(new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION));
                } catch (Exception ignored) {
                    toast(R.string.no_settings);
                }
            }
        } else {
            requestPermissions(new String[]{
                    Manifest.permission.READ_EXTERNAL_STORAGE,
                    Manifest.permission.WRITE_EXTERNAL_STORAGE}, REQUEST_STORAGE);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_STORAGE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                scheduleAutoScan();
            } else {
                toast(R.string.permission_denied);
            }
        }
    }

    private void scheduleAutoScan() {
        if (autoScanScheduled || !hasAccess() || !Prefs.scanOnLaunch(this)) {
            return;
        }
        autoScanScheduled = true;
        getWindow().getDecorView().postDelayed(() -> {
            if (!isFinishing() && hasAccess() && !scanning) {
                startScan();
            }
        }, 300);
    }

    private void validateStorageSelection() {
        if (storages.isEmpty()) {
            return;
        }
        selectedStorages.removeIf(path -> findStorage(path) == null);
        if (selectedStorages.isEmpty()) {
            selectedStorages.add(storages.get(0).path);
        }
    }

    private StorageUtil.Storage findStorage(String path) {
        for (StorageUtil.Storage storage : storages) {
            if (storage.path.equals(path)) {
                return storage;
            }
        }
        return null;
    }

    private List<StorageUtil.Storage> selectedStorageList() {
        List<StorageUtil.Storage> list = new ArrayList<>();
        for (StorageUtil.Storage storage : storages) {
            if (selectedStorages.contains(storage.path)) {
                list.add(storage);
            }
        }
        if (list.isEmpty() && !storages.isEmpty()) {
            list.add(storages.get(0));
        }
        return list;
    }

    private void showStorageDialog() {
        storages.clear();
        storages.addAll(StorageUtil.list(this));
        validateStorageSelection();
        if (storages.isEmpty()) {
            toast(R.string.no_storage);
            return;
        }
        final String[] labels = new String[storages.size()];
        final boolean[] checked = new boolean[storages.size()];
        for (int i = 0; i < storages.size(); i++) {
            StorageUtil.Storage storage = storages.get(i);
            labels[i] = storage.label + "\n" + storage.path;
            checked[i] = selectedStorages.contains(storage.path);
            if (selectedStorages.isEmpty() && i == 0) {
                checked[i] = true;
            }
        }
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(R.string.select_storages)
                .setMultiChoiceItems(labels, checked, (d, which, isChecked) -> checked[which] = isChecked)
                .setPositiveButton(R.string.apply, null)
                .setNegativeButton(R.string.cancel, null)
                .create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            Set<String> picked = new LinkedHashSet<>();
            for (int i = 0; i < checked.length; i++) {
                if (checked[i]) {
                    picked.add(storages.get(i).path);
                }
            }
            if (picked.isEmpty()) {
                toast(R.string.pick_one_storage);
                return;
            }
            selectedStorages.clear();
            selectedStorages.addAll(picked);
            Prefs.setSelectedStorages(this, selectedStorages);
            updateStorageSummary();
            dialog.dismiss();
            if (result != null) {
                startScan();
            }
        }));
        dialog.show();
    }

    private void updateStorageSummary() {
        List<StorageUtil.Storage> selected = selectedStorageList();
        if (selected.isEmpty()) {
            summaryText.setText(R.string.no_storage);
            topStorageText.setText(R.string.storage_none);
            return;
        }
        StorageUtil.Storage primary = selected.get(0);
        long total = StorageUtil.totalBytes(primary.path);
        long free = StorageUtil.freeBytes(primary.path);
        long used = Math.max(0L, total - free);
        String label = selected.size() > 1
                ? getString(R.string.storages_count, selected.size())
                : primary.label;
        topStorageText.setText(label);
        summaryText.setText(getString(R.string.summary_format,
                primary.label, FormatUtil.size(this, free), FormatUtil.size(this, total),
                FormatUtil.percent(used, total)));
        summaryProgress.setProgress(total <= 0 ? 0 : (int) Math.round(used * 1000.0 / total));
    }

    private void startScan() {
        if (scanning) {
            return;
        }
        if (!hasAccess()) {
            requestAccess();
            return;
        }
        List<StorageUtil.Storage> selected = selectedStorageList();
        if (selected.isEmpty()) {
            toast(R.string.no_storage);
            return;
        }
        Set<Category> enabled = new LinkedHashSet<>();
        for (Category category : Category.values()) {
            if (Prefs.isCategoryEnabled(this, category)) {
                enabled.add(category);
            }
        }
        scanning = true;
        emptyState.setVisibility(View.GONE);
        scanOverlay.setVisibility(View.VISIBLE);
        scanTitle.setText(R.string.scanning);
        scanDetail.setText("");
        scanCounts.setText(R.string.scan_starting);
        scanFabText.setText(R.string.scanning);
        getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        Scanner.Listener listener = new Scanner.Listener() {
            @Override
            public void onProgress(long files, long bytes, String currentPath) {
                runOnUiThread(() -> {
                    if (!scanning) {
                        return;
                    }
                    scanDetail.setText(currentPath);
                    scanCounts.setText(getString(R.string.scan_progress,
                            FormatUtil.count((int) files), FormatUtil.size(MainActivity.this, bytes)));
                });
            }

            @Override
            public void onFinished(Scanner.Result scanResult) {
                runOnUiThread(() -> finishScan(scanResult));
            }

            @Override
            public void onError(Throwable error) {
                runOnUiThread(() -> {
                    scanning = false;
                    scanOverlay.setVisibility(View.GONE);
                    scanFabText.setText(R.string.scan);
                    getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                    String message = error.getMessage() == null
                            ? getString(R.string.error_unknown) : error.getMessage();
                    toast(getString(R.string.scan_failed, message));
                    updateEmptyState();
                });
            }
        };

        scanner = new Scanner(this, selected, Prefs.scanHiddenFiles(this), Prefs.scanHiddenFolders(this),
                enabled, Prefs.excludedFolders(this), Prefs.includedFolders(this), listener);
        scanThread = new Thread(scanner::scan, "disk-usage-scan");
        scanThread.start();
    }

    private void cancelScan() {
        if (scanner != null) {
            scanner.cancel();
            scanTitle.setText(R.string.stopping);
        }
    }

    private void finishScan(Scanner.Result scanResult) {
        if (scanResult == null) {
            return;
        }
        scanning = false;
        scanner = null;
        scanOverlay.setVisibility(View.GONE);
        scanFabText.setText(R.string.rescan);
        if (!Prefs.keepScreenOn(this)) {
            getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        }
        result = scanResult;
        mapCurrent = result.root;
        folderCurrent = result.root;
        treemap.setRoot(result.root);
        lastScanAt = System.currentTimeMillis();
        Prefs.recordScan(this, result.fileCount, result.folderCount);
        updateLastScanLabel();
        refreshAll();
        updateStorageSummary();
        if (!result.cancelled) {
            saveCachedScan();
        }
        if (result.cancelled) {
            toast(R.string.scan_cancelled);
        } else if (result.fileCount == 0) {
            toast(R.string.nothing_found);
        }
    }

    private void loadCachedScan() {
        new Thread(() -> {
            final ScanCache.Cached cached = ScanCache.load(getApplicationContext());
            if (cached == null) {
                return;
            }
            runOnUiThread(() -> {
                if (isFinishing() || result != null || scanning) {
                    return;
                }
                Set<String> cachedPaths = new HashSet<>();
                for (Node node : cached.result.storageRoots) {
                    cachedPaths.add(node.path);
                }
                if (!cachedPaths.equals(selectedStorages)) {
                    ScanCache.clear(getApplicationContext());
                    if (hasAccess()) {
                        startScan();
                    }
                    return;
                }
                result = cached.result;
                lastScanAt = cached.savedAt;
                mapCurrent = result.root;
                folderCurrent = result.root;
                treemap.setRoot(result.root);
                scanFabText.setText(R.string.rescan);
                updateLastScanLabel();
                refreshAll();
                updateStorageSummary();
            });
        }, "scan-cache-load").start();
    }

    private void saveCachedScan() {
        if (result == null) {
            return;
        }
        final Scanner.Result snapshot = result;
        final long savedAt = lastScanAt > 0 ? lastScanAt : System.currentTimeMillis();
        new Thread(() -> ScanCache.save(getApplicationContext(), snapshot, savedAt),
                "scan-cache-save").start();
    }

    private void updateLastScanLabel() {
        if (lastScanText == null) {
            return;
        }
        if (lastScanAt <= 0) {
            lastScanText.setVisibility(View.GONE);
            return;
        }
        lastScanText.setText(getString(R.string.last_scan, FormatUtil.date(lastScanAt)));
        lastScanText.setVisibility(View.VISIBLE);
    }

    private void updateEmptyState() {
        if (!hasAccess()) {
            showEmptyState(R.string.permission_title, R.string.permission_short, R.string.grant_access,
                    this::requestAccess);
            return;
        }
        if (result == null) {
            showEmptyState(R.string.empty_title, R.string.empty_subtitle, R.string.scan,
                    this::startScan);
            return;
        }
        if (result.fileCount == 0) {
            showEmptyState(R.string.no_files_title, R.string.no_files_subtitle, R.string.rescan,
                    this::startScan);
            return;
        }
        emptyState.setVisibility(View.GONE);
    }

    private void showEmptyState(int title, int subtitle, int action, Runnable onClick) {
        emptyTitle.setText(title);
        emptySubtitle.setText(subtitle);
        emptyAction.setText(action);
        emptyAction.setOnClickListener(v -> onClick.run());
        emptyState.setVisibility(View.VISIBLE);
    }

    private void refreshAll() {
        updateEmptyState();
        if (result == null) {
            fileAdapter.setItems(Collections.emptyList());
            folderAdapter.setItems(Collections.emptyList());
            typeAdapter.setItems(Collections.emptyList());
            filesCount.setText("");
            typesTotal.setText("");
            selectionBar.setVisibility(View.GONE);
            return;
        }
        if (mapCurrent == null || !isAttached(mapCurrent)) {
            mapCurrent = result.root;
        }
        if (folderCurrent == null || !isAttached(folderCurrent)) {
            folderCurrent = result.root;
        }
        treemap.setCurrent(mapCurrent);
        refreshFiles();
        refreshFolders();
        refreshTypes();
        updateMapBreadcrumb();
        updateSelectionBar();
    }

    private boolean isAttached(Node node) {
        Node cursor = node;
        while (cursor != null) {
            if (cursor == result.root) {
                return true;
            }
            cursor = cursor.parent;
        }
        return false;
    }

    private Comparator<Node> comparator() {
        final int field = Prefs.sortField(this);
        final boolean ascending = Prefs.sortAscending(this);
        return (a, b) -> {
            int value;
            if (field == Prefs.SORT_NAME) {
                value = a.name.compareToIgnoreCase(b.name);
            } else if (field == Prefs.SORT_DATE) {
                value = Long.compare(a.modified, b.modified);
            } else {
                value = Long.compare(a.size, b.size);
            }
            return ascending ? value : -value;
        };
    }

    private void refreshFiles() {
        if (result == null) {
            return;
        }
        Set<String> hidden = Prefs.whitelistedFiles(this);
        List<Node> files = new ArrayList<>();
        long filteredBytes = 0L;
        String query = filesQuery.toLowerCase();
        for (Node file : result.allFiles) {
            if (hidden.contains(file.path)) {
                continue;
            }
            if (typeFilter != null && file.category != typeFilter) {
                continue;
            }
            if (!query.isEmpty()
                    && !file.name.toLowerCase().contains(query)
                    && !file.path.toLowerCase().contains(query)) {
                continue;
            }
            files.add(file);
            filteredBytes += file.size;
        }
        Collections.sort(files, comparator());
        fileAdapter.setItems(files);
        fileAdapter.retainExisting();
        if (typeFilter != null) {
            filesCount.setText(getString(R.string.files_summary_filtered,
                    getString(typeFilter.labelRes),
                    FormatUtil.count(files.size()),
                    FormatUtil.size(this, filteredBytes)));
        } else {
            filesCount.setText(getString(R.string.files_summary,
                    FormatUtil.count(files.size()), FormatUtil.size(this, filteredBytes)));
        }
        updateFilesSortLabel();
    }

    private void setupWhitelistSwipe(ListView list, java.util.function.IntFunction<Node> provider) {
        list.setOnTouchListener(new View.OnTouchListener() {
            private float downX;
            private float downY;
            private int downPosition = -1;
            private View downChild;

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        downX = event.getX();
                        downY = event.getY();
                        downPosition = list.pointToPosition((int) downX, (int) downY);
                        downChild = downPosition < 0 ? null
                                : list.getChildAt(downPosition - list.getFirstVisiblePosition());
                        suppressClick = false;
                        return false;
                    case MotionEvent.ACTION_MOVE:
                        if (downChild != null && downPosition >= 0
                                && downPosition < list.getAdapter().getCount()
                                && !provider.apply(downPosition).directory) {
                            float moveX = event.getX() - downX;
                            float moveY = event.getY() - downY;
                            if (Math.abs(moveX) > Math.abs(moveY)) {
                                downChild.setTranslationX(moveX);
                            }
                        }
                        return false;
                    case MotionEvent.ACTION_UP:
                        int position = downPosition;
                        View child = downChild;
                        downPosition = -1;
                        downChild = null;
                        float dx = event.getX() - downX;
                        float dy = event.getY() - downY;
                        boolean swiped = position >= 0 && position < list.getAdapter().getCount()
                                && Math.abs(dx) > dp(72) && Math.abs(dx) > Math.abs(dy) * 1.5f;
                        Node node = swiped ? provider.apply(position) : null;
                        if (node != null && node.directory) {
                            node = null;
                            swiped = false;
                        }
                        if (child == null) {
                            if (node != null) {
                                suppressClick = true;
                                whitelistNode(node);
                            }
                            return false;
                        }
                        final Node target = node;
                        if (target != null) {
                            suppressClick = true;
                            float endX = (dx >= 0 ? 1 : -1) * list.getWidth();
                            child.animate()
                                    .translationX(endX)
                                    .alpha(0f)
                                    .setDuration(180)
                                    .withEndAction(() -> {
                                        child.setTranslationX(0f);
                                        child.setAlpha(1f);
                                        whitelistNode(target);
                                    })
                                    .start();
                        } else {
                            child.animate().translationX(0f).setDuration(120).start();
                        }
                        return false;
                    case MotionEvent.ACTION_CANCEL:
                        if (downChild != null) {
                            downChild.animate().translationX(0f).setDuration(120).start();
                        }
                        downPosition = -1;
                        downChild = null;
                        return false;
                    default:
                        return false;
                }
            }
        });
    }

    private void whitelistNode(Node node) {
        Prefs.addWhitelistedFile(this, node.path);
        refreshFiles();
        refreshFolders();
        toast(getString(R.string.whitelist_added, node.name));
    }

    private void refreshFolders() {
        if (result == null || folderCurrent == null) {
            folderAdapter.setItems(Collections.emptyList());
            foldersBreadcrumb.setText("");
            foldersUp.setVisibility(View.GONE);
            foldersEmpty.setVisibility(View.GONE);
            return;
        }
        Set<String> hidden = Prefs.whitelistedFiles(this);
        List<Node> dirs = new ArrayList<>();
        List<Node> files = new ArrayList<>();
        String query = foldersQuery.toLowerCase();
        if (folderCurrent.children != null) {
            for (Node child : folderCurrent.children) {
                if (child.directory) {
                    if ((child.size > 0 || (Prefs.enableRoot(this) && "/".equals(child.path)))
                            && matches(child, query)) {
                        dirs.add(child);
                    }
                } else if (!hidden.contains(child.path)
                        && (typeFilter == null || child.category == typeFilter)
                        && matches(child, query)) {
                    files.add(child);
                }
            }
        }
        Collections.sort(dirs, comparator());
        Collections.sort(files, comparator());
        List<Node> items = new ArrayList<>(dirs);
        items.addAll(files);
        folderAdapter.setItems(items);
        folderAdapter.retainExisting();
        String label = pathLabel(folderCurrent);
        if (typeFilter != null) {
            label = getString(R.string.folder_path_filtered, label, getString(typeFilter.labelRes));
        }
        foldersBreadcrumb.setText(label);
        foldersUp.setVisibility(folderCurrent == result.root ? View.GONE : View.VISIBLE);
        foldersEmpty.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private static boolean matches(Node node, String query) {
        if (query.isEmpty()) {
            return true;
        }
        return node.name.toLowerCase().contains(query)
                || node.path.toLowerCase().contains(query);
    }

    private void loadFolderChildrenAsync(Node node) {
        if (result == null || node.children != null || !Prefs.enableRoot(this)) {
            return;
        }
        if (!RootFile.available(this)) {
            toast(R.string.root_unavailable);
            return;
        }
        node.children = new ArrayList<>();
        final File folder = new File(node.path);
        new Thread(() -> {
            final List<RootFile.Entry> entries = RootFile.list(this, folder);
            runOnUiThread(() -> {
                if (isFinishing() || result == null) {
                    return;
                }
                long bytes = 0L;
                int count = 0;
                for (RootFile.Entry entry : entries) {
                    if (!Prefs.scanHiddenFiles(this) && entry.name.startsWith(".")) {
                        continue;
                    }
                    if (!Prefs.scanHiddenFolders(this) && entry.directory && entry.name.startsWith(".")) {
                        continue;
                    }
                    Node child = new Node(entry.name, entry.path, entry.directory);
                    child.size = entry.size;
                    child.modified = entry.modified;
                    if (entry.directory) {
                        child.fileCount = 0;
                        result.folderCount++;
                    } else {
                        child.fileCount = 1;
                        child.category = Category.of(entry.name);
                        if (result.allFiles.add(child)) {
                            bytes += child.size;
                            count++;
                        }
                    }
                    node.addChild(child);
                }
                for (Node cursor = node; cursor != null; cursor = cursor.parent) {
                    cursor.size += bytes;
                    cursor.fileCount += count;
                }
                result.fileCount += count;
                result.totalBytes += bytes;
                refreshFolders();
                updateStorageSummary();
            });
        }, "folder-load").start();
    }

    private String pathLabel(Node node) {
        if (result == null || node == null || node == result.root) {
            return getString(R.string.all_storage);
        }
        List<String> parts = new ArrayList<>();
        Node cursor = node;
        while (cursor != null && cursor != result.root) {
            parts.add(cursor.displayName());
            cursor = cursor.parent;
        }
        Collections.reverse(parts);
        StringBuilder builder = new StringBuilder();
        for (String part : parts) {
            if (builder.length() > 0) {
                builder.append(" / ");
            }
            builder.append(part);
        }
        return builder.toString();
    }

    private void updateMapBreadcrumb() {
        mapBreadcrumb.setText(result == null ? getString(R.string.all_storage) : pathLabel(mapCurrent));
        mapUp.setVisibility(result != null && mapCurrent != null && mapCurrent != result.root
                ? View.VISIBLE : View.GONE);
    }

    private void mapUp() {
        if (mapCurrent != null && mapCurrent != result.root) {
            mapCurrent = mapCurrent.parent;
            treemap.setCurrent(mapCurrent);
            updateMapBreadcrumb();
        }
    }

    private void foldersUp() {
        if (folderCurrent != null && folderCurrent != result.root) {
            folderCurrent = folderCurrent.parent;
            refreshFolders();
        }
    }

    private void refreshTypes() {
        if (result == null) {
            typeAdapter.setItems(Collections.emptyList());
            typesTotal.setText("");
            return;
        }
        Category[] categories = Category.values();
        long[] sizes = new long[categories.length];
        int[] counts = new int[categories.length];
        long total = 0L;
        for (Node file : result.allFiles) {
            int index = file.category.ordinal();
            sizes[index] += file.size;
            counts[index]++;
            total += file.size;
        }
        List<TypeAdapter.Stat> stats = new ArrayList<>();
        for (Category category : categories) {
            int index = category.ordinal();
            if (sizes[index] > 0) {
                float fraction = total <= 0 ? 0f : (float) ((double) sizes[index] / total);
                stats.add(new TypeAdapter.Stat(category, sizes[index], counts[index], fraction));
            }
        }
        Collections.sort(stats, (a, b) -> Long.compare(b.size, a.size));
        typeAdapter.setItems(stats);
        typesTotal.setText(getString(R.string.types_summary,
                FormatUtil.count(stats.size()), FormatUtil.size(this, total)));
    }

    private void updateFilesSortLabel() {
        String name;
        int field = Prefs.sortField(this);
        if (field == Prefs.SORT_NAME) {
            name = getString(R.string.sort_name);
        } else if (field == Prefs.SORT_DATE) {
            name = getString(R.string.sort_date);
        } else {
            name = getString(R.string.sort_size);
        }
        filesSort.setText(name + (Prefs.sortAscending(this) ? " ↑" : " ↓"));
    }

    private void showSortMenu(View anchor) {
        PopupMenu popup = new PopupMenu(this, anchor);
        popup.getMenu().add(1, 1, 0, R.string.sort_size).setCheckable(true);
        popup.getMenu().add(1, 2, 1, R.string.sort_name).setCheckable(true);
        popup.getMenu().add(1, 3, 2, R.string.sort_date).setCheckable(true);
        popup.getMenu().add(2, 4, 3, Prefs.sortAscending(this) ? R.string.sort_ascending : R.string.sort_descending);
        int field = Prefs.sortField(this) + 1;
        popup.getMenu().setGroupCheckable(1, true, true);
        popup.getMenu().findItem(field).setChecked(true);
        popup.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == 4) {
                Prefs.setSortAscending(this, !Prefs.sortAscending(this));
            } else {
                Prefs.setSortField(this, item.getItemId() - 1);
            }
            refreshFiles();
            refreshFolders();
            return true;
        });
        popup.show();
    }

    private boolean selectionTab() {
        return activeTab == TAB_FILES || activeTab == TAB_FOLDERS;
    }

    private int selectionCount() {
        if (activeTab == TAB_FILES) {
            return fileAdapter.selectedCount();
        }
        if (activeTab == TAB_FOLDERS) {
            return folderAdapter.selectedCount();
        }
        return 0;
    }

    private int selectionSelectableCount() {
        if (activeTab == TAB_FILES) {
            return fileAdapter.getCount();
        }
        if (activeTab == TAB_FOLDERS) {
            return folderAdapter.selectableCount();
        }
        return 0;
    }

    private long selectionBytes() {
        if (activeTab == TAB_FILES) {
            return fileAdapter.selectedBytes();
        }
        if (activeTab == TAB_FOLDERS) {
            return folderAdapter.selectedBytes();
        }
        return 0L;
    }

    private List<Node> selectionNodes() {
        if (activeTab == TAB_FILES) {
            return fileAdapter.selectedNodes();
        }
        if (activeTab == TAB_FOLDERS) {
            return folderAdapter.selectedNodes();
        }
        return Collections.emptyList();
    }

    private void selectAll() {
        if (activeTab == TAB_FILES) {
            fileAdapter.selectAll();
        } else if (activeTab == TAB_FOLDERS) {
            folderAdapter.selectAll();
        }
    }

    private void clearSelection() {
        if (activeTab == TAB_FILES) {
            fileAdapter.clearSelection();
        } else if (activeTab == TAB_FOLDERS) {
            folderAdapter.clearSelection();
        }
    }

    private void updateSelectionBar() {
        int count = selectionTab() ? selectionCount() : 0;
        boolean showBar = count > 0;
        selectionBar.setVisibility(showBar ? View.VISIBLE : View.GONE);
        scanFab.setVisibility(showBar ? View.GONE : View.VISIBLE);
        if (count <= 0) {
            return;
        }
        selectionText.setText(getString(R.string.selection_format,
                FormatUtil.count(count), FormatUtil.size(this, selectionBytes())));
        boolean all = count == selectionSelectableCount();
        selectionAll.setText(all ? R.string.clear_selection : R.string.select_all);
    }

    private void selectionDelete() {
        findViewById(R.id.selection_delete).setOnClickListener(v ->
                deleteNodes(selectionNodes()));
    }

    private void showFileDialog(Node node) {
        String message = node.path + "\n\n"
                + FormatUtil.size(this, node.size)
                + " · " + getString(node.category.labelRes)
                + "\n" + getString(R.string.modified, FormatUtil.date(node.modified));
        new AlertDialog.Builder(this)
                .setTitle(node.name)
                .setMessage(message)
                .setPositiveButton(R.string.open, (dialog, which) -> openFile(node))
                .setNeutralButton(R.string.delete, (dialog, which) ->
                        deleteNodes(Collections.singletonList(node)))
                .setNegativeButton(R.string.close, null)
                .show();
    }

    private static String openWithKey(String path, String mime) {
        int slash = path.lastIndexOf('/');
        int dot = path.lastIndexOf('.');
        if (dot > slash && dot < path.length() - 1) {
            return "ext:" + path.substring(dot + 1).toLowerCase();
        }
        return "mime:" + mime;
    }

    private void openFile(Node node) {
        String mime = FileContentProvider.mimeFor(node.path);
        String key = openWithKey(node.path, mime);
        String packageName = Prefs.openWithPackage(this, key);
        if (packageName != null) {
            if (launchWith(node, mime, packageName)) {
                return;
            }
            Prefs.setOpenWithPackage(this, key, null);
        }
        showAppChooser(node, mime, key);
    }

    private boolean launchWith(Node node, String mime, String packageName) {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(FileContentProvider.uriFor(node.path), mime);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            intent.setPackage(packageName);
            startActivity(intent);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private void showAppChooser(Node node, String mime, String key) {
        Intent probe = new Intent(Intent.ACTION_VIEW);
        probe.setDataAndType(FileContentProvider.uriFor(node.path), mime);
        List<ResolveInfo> resolved = getPackageManager()
                .queryIntentActivities(probe, PackageManager.MATCH_DEFAULT_ONLY);
        List<String> packages = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();
        for (ResolveInfo info : resolved) {
            if (info.activityInfo == null || !seen.add(info.activityInfo.packageName)) {
                continue;
            }
            packages.add(info.activityInfo.packageName);
            labels.add(String.valueOf(info.loadLabel(getPackageManager())));
        }
        if (packages.isEmpty()) {
            toast(R.string.no_app_for_file);
            return;
        }
        if (packages.size() == 1) {
            Prefs.setOpenWithPackage(this, key, packages.get(0));
            if (!launchWith(node, mime, packages.get(0))) {
                toast(R.string.no_app_for_file);
            }
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.open_with)
                .setItems(labels.toArray(new String[0]), (dialog, which) -> {
                    String chosen = packages.get(which);
                    Prefs.setOpenWithPackage(this, key, chosen);
                    if (!launchWith(node, mime, chosen)) {
                        toast(R.string.no_app_for_file);
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void deleteNodes(List<Node> nodes) {
        if (nodes == null || nodes.isEmpty()) {
            return;
        }
        long bytes = 0L;
        for (Node node : nodes) {
            bytes += node.size;
        }
        if (!Prefs.confirmDelete(this)) {
            performDelete(nodes);
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.delete_title)
                .setMessage(getString(R.string.delete_confirm,
                        FormatUtil.count(nodes.size()), FormatUtil.size(this, bytes)))
                .setPositiveButton(R.string.delete, (dialog, which) -> performDelete(nodes))
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void performDelete(List<Node> nodes) {
        int deleted = 0;
        long freed = 0L;
        for (Node node : nodes) {
            if (RootFile.delete(this, node.path)) {
                deleted++;
                freed += node.size;
                result.allFiles.remove(node);
                node.removeFromParent();
            }
        }
        Prefs.recordRecovered(this, freed);
        result.totalBytes = result.root.size;
        result.fileCount = result.root.fileCount;
        fileAdapter.clearSelection();
        folderAdapter.clearSelection();
        refreshAll();
        updateStorageSummary();
        saveCachedScan();
        if (deleted == 0) {
            toast(R.string.delete_failed);
        } else {
            toast(getString(R.string.deleted_format,
                    FormatUtil.count(deleted), FormatUtil.size(this, freed)));
        }
    }

    @Override
    public void onBackPressed() {
        if (activeTab == TAB_MAP && result != null && mapCurrent != null && mapCurrent != result.root) {
            mapUp();
            return;
        }
        if (activeTab == TAB_FOLDERS && result != null && folderCurrent != null && folderCurrent != result.root) {
            foldersUp();
            return;
        }
        super.onBackPressed();
    }
}
