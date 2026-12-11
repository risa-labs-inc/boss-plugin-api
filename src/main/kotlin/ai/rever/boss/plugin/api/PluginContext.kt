package ai.rever.boss.plugin.api

import ai.rever.boss.plugin.browser.BrowserService
import kotlinx.coroutines.CoroutineScope

/**
 * Marker interface for plugin sandbox.
 *
 * This interface is defined here to avoid circular dependencies.
 * The actual implementation is in the plugin-sandbox module.
 *
 * Plugins can use this to record errors, heartbeats, and check health status.
 */
interface PluginSandboxRef {
    /**
     * Unique identifier of the plugin running in this sandbox.
     */
    val pluginId: String

    /**
     * Record that the plugin is alive and responsive.
     */
    fun recordHeartbeat()

    /**
     * Record that a successful operation completed.
     */
    fun recordSuccess()

    /**
     * Record an error that occurred in the plugin.
     */
    fun recordError(error: Throwable)
}

/**
 * Context provided to plugins for registration and runtime access.
 *
 * This interface abstracts the host application's services that plugins need.
 * Plugins should depend on this interface rather than concrete implementations.
 */
@HostImplemented
interface PluginContext {
    /**
     * Registry for panel registration.
     * Plugins use this to register their panel components.
     */
    val panelRegistry: PanelRegistry

    /**
     * Registry for tab type registration.
     * Plugins use this to register custom tab types.
     */
    val tabRegistry: TabRegistry

    /**
     * Coroutine scope tied to the plugin's lifecycle.
     * Use this for long-running operations that should be cancelled when the plugin is disposed.
     */
    val pluginScope: CoroutineScope

    /**
     * Optional reference to the plugin's sandbox for health reporting.
     *
     * Returns null if sandboxing is not enabled for this context.
     * Plugins can use this to record heartbeats and errors for health monitoring.
     */
    val sandbox: PluginSandboxRef?
        get() = null

    /**
     * Optional browser service for plugins that need embedded browser capabilities.
     *
     * Returns null if browser service is not available (e.g., JxBrowser not licensed
     * or browser engine failed to initialize).
     *
     * Plugins can use this to create browser instances for displaying web content.
     */
    val browserService: BrowserService?
        get() = null

    /**
     * The plugin's manifest, providing access to configuration declared in plugin.json.
     *
     * Returns null for built-in plugins that don't have a manifest file.
     * External plugins will always have their manifest available here.
     */
    val manifest: PluginManifest?
        get() = null

    // ============================================================
    // SERVICE PROVIDERS FOR DYNAMIC PLUGINS
    // These allow dynamic plugins to access host services without
    // requiring explicit injection at registration time.
    // ============================================================

    /**
     * Optional performance data provider for plugins that display performance metrics.
     *
     * Returns null if performance monitoring is not available.
     * Dynamic plugins can use this instead of static property injection.
     */
    val performanceDataProvider: PerformanceDataProvider?
        get() = null

    /**
     * Optional download data provider for plugins that display download status.
     *
     * Returns null if download management is not available.
     * Dynamic plugins can use this instead of explicit parameter injection.
     */
    val downloadDataProvider: DownloadDataProvider?
        get() = null

    /**
     * Optional download center for reporting long-running transfers (plugin
     * jars, large assets) to the host's status bar and its download dialog.
     *
     * Distinct from [downloadDataProvider], which is the browser's file
     * downloads: this one is where a plugin reports work it is doing itself, so
     * the user sees one progress item and one Cancel for every transfer in the app.
     *
     * Gate with manifest `minBossVersion` for the host release that implements it
     * (**9.4.35**); the types themselves ship with the api jar, so they follow
     * `minApiVersion` as usual. `minApiVersion` alone is not enough for THIS
     * property, and the failure is not null: [PluginContext] is host-compiled and
     * served parent-first, so on an older host the property does not exist and
     * reading it throws `NoSuchMethodError` - which the host's
     * `BinaryCompatibilityValidator` turns into a refusal to load the plugin at all,
     * since it member-checks every `ai.rever.boss.plugin.*` class in the jar.
     *
     * A plugin that must also run BELOW either floor cannot express that with a null
     * check. It has to keep the reference out of its `ai.rever.boss.plugin.*` classes
     * entirely - the validator skips other packages - and reach it from a class in
     * another package inside a `catch (LinkageError)`, guarding the call site too
     * (verifying that method is what throws, and that throw lands on the caller).
     * Which references have to move depends on which floor is being undercut: this
     * property below `minBossVersion 9.4.35`, and the five types as well below
     * `minApiVersion 1.0.85`, since an older installed api jar does not carry them.
     * See AGENTS.md's evolution rules.
     */
    val downloadCenterProvider: DownloadCenterProvider?
        get() = null

    /**
     * Optional bookmark data provider for plugins that manage bookmarks.
     *
     * Returns null if bookmark management is not available.
     * Dynamic plugins can use this instead of CompositionLocal access.
     */
    val bookmarkDataProvider: BookmarkDataProvider?
        get() = null

    /**
     * Optional workspace data provider for plugins that access workspace information.
     *
     * Returns null if workspace management is not available.
     */
    val workspaceDataProvider: WorkspaceDataProvider?
        get() = null

    /**
     * Optional split view operations for plugins that need to open tabs/workspaces.
     *
     * Returns null if split view operations are not available.
     */
    val splitViewOperations: SplitViewOperations?
        get() = null

    /**
     * Optional Git data provider for plugins that display git information.
     *
     * Returns null if git operations are not available.
     * Dynamic plugins can use this to access commit log, file status, etc.
     */
    val gitDataProvider: GitDataProvider?
        get() = null

    /**
     * Optional project content search/replace provider (1.0.87).
     *
     * Returns null on hosts that predate it - a search tab must hide itself
     * rather than offer a dead field.
     *
     * Both floors apply, and naming only one of them ships a plugin that the
     * validator rejects. This is a host-compiled member of [PluginContext]
     * (parent-first), so consuming plugins gate on the first minBossVersion
     * that implements it - below that, the validator rejects the whole
     * plugin. AND the [ProjectSearchProvider] type itself resolves from the
     * installed api jar, so minApiVersion 1.0.87 as well: the ApiClassLoader
     * loads the newest INSTALLED jar, which is not pinned to the host release,
     * so minBossVersion alone can still yield class-not-found. See the
     * [downloadCenterProvider] note for the shape of both floors.
     */
    val projectSearchProvider: ProjectSearchProvider?
        get() = null

    /**
     * Optional file system data provider for plugins that browse files.
     *
     * Returns null if file system operations are not available.
     * Dynamic plugins can use this for the codebase panel.
     */
    val fileSystemDataProvider: FileSystemDataProvider?
        get() = null

    /**
     * Optional secret data provider for plugins that manage secrets.
     *
     * Returns null if secret management is not available.
     * Dynamic plugins can use this for secret-manager and user-secret-list panels.
     */
    val secretDataProvider: SecretDataProvider?
        get() = null

    /**
     * Optional run configuration data provider for plugins that execute code.
     *
     * Returns null if run configuration is not available.
     * Dynamic plugins can use this for the run-configurations panel.
     */
    val runConfigurationDataProvider: RunConfigurationDataProvider?
        get() = null

    /**
     * Optional active tabs provider for plugins that display tab overview.
     *
     * Returns null if active tabs data is not available.
     * Dynamic plugins can use this for the topofmind panel.
     */
    val activeTabsProvider: ActiveTabsProvider?
        get() = null

    /**
     * Get the current window ID.
     *
     * Returns null if window ID is not available.
     * Dynamic plugins need this for window-scoped operations.
     */
    val windowId: String?
        get() = null

    /**
     * Get the currently selected project path.
     *
     * Returns null if no project is selected.
     * Dynamic plugins need this for project-specific operations.
     */
    val projectPath: String?
        get() = null

    /**
     * Optional authentication data provider for plugins that need auth state.
     *
     * Returns null if authentication services are not available.
     * Dynamic plugins can use this to check user roles and permissions.
     */
    val authDataProvider: AuthDataProvider?
        get() = null

    /**
     * Optional user management provider for admin plugins.
     *
     * Returns null if user management is not available or user is not admin.
     * Dynamic plugins can use this for the admin-role-management panel.
     */
    val userManagementProvider: UserManagementProvider?
        get() = null

    /**
     * Optional role management provider for admin plugins.
     *
     * Returns null if role management is not available or user is not admin.
     * Dynamic plugins can use this for the role-creation panel.
     */
    val roleManagementProvider: RoleManagementProvider?
        get() = null

    /**
     * Optional generic Supabase data provider for plugins.
     *
     * Returns null if Supabase is not available.
     * Plugins can use this to execute Postgrest select queries and RPC calls
     * without importing the Supabase SDK.
     */
    val supabaseDataProvider: SupabaseDataProvider?
        get() = null

    /**
     * Optional panel event provider for plugins that need to trigger panel events.
     *
     * Returns null if panel event functionality is not available.
     */
    val panelEventProvider: PanelEventProvider?
        get() = null

    /**
     * Optional settings provider for plugins that need to open settings.
     *
     * Returns null if settings functionality is not available.
     */
    val settingsProvider: SettingsProvider?
        get() = null

    /**
     * Optional context menu provider for plugins that need context menu functionality.
     *
     * Returns null if context menu functionality is not available.
     * Dynamic plugins can use this to display context menus with the host app's styling.
     */
    val contextMenuProvider: ContextMenuProvider?
        get() = null

    /**
     * Optional log data provider for plugins that display captured logs.
     *
     * Returns null if log capture is not available.
     * Dynamic plugins can use this for the console panel instead of
     * accessing GlobalLogCapture directly (which doesn't work due to
     * classloader isolation in dynamic plugins).
     */
    val logDataProvider: LogDataProvider?
        get() = null

    /**
     * Optional Plugin Store API key provider for plugins that manage API keys.
     *
     * Returns null if plugin store API key management is not available.
     * Dynamic plugins can use this for creating CI/CD publishing keys.
     */
    val pluginStoreApiKeyProvider: PluginStoreApiKeyProvider?
        get() = null

    /**
     * Optional factory for creating tab update providers.
     *
     * Returns null if tab update functionality is not available.
     * Dynamic tab plugins can use this to update their tab's title, favicon,
     * and other metadata displayed in the tab bar.
     */
    val tabUpdateProviderFactory: TabUpdateProviderFactory?
        get() = null

    /**
     * Optional dashboard content provider for browser plugins.
     *
     * Returns null if dashboard content is not available.
     * Browser plugins can use this to display the host's dashboard
     * for about:blank pages instead of implementing their own.
     */
    val dashboardContentProvider: DashboardContentProvider?
        get() = null

    /**
     * Optional zoom settings provider for browser plugins.
     *
     * Returns null if zoom settings persistence is not available.
     * Browser plugins can use this to persist per-domain zoom levels.
     */
    val zoomSettingsProvider: ZoomSettingsProvider?
        get() = null

    /**
     * Optional URL history provider for browser plugins.
     *
     * Returns null if URL history is not available.
     * Browser plugins can use this for URL bar autocomplete suggestions.
     */
    val urlHistoryProvider: UrlHistoryProvider?
        get() = null

    /**
     * Optional screen capture provider for browser plugins.
     *
     * Returns null if screen capture functionality is not available.
     * Browser plugins can use this for:
     * - Getting internal browser tabs to display in screen capture picker
     * - Checking/requesting macOS screen capture permission
     *
     * The actual screen capture flow (StartCaptureSessionCallback, picker UI)
     * is handled by the plugin itself.
     */
    val screenCaptureProvider: ScreenCaptureProvider?
        get() = null

    /**
     * Optional editor content provider for code editor tab plugins.
     *
     * Returns null if editor functionality is not available.
     * Dynamic editor plugins can use this to render code editor content.
     */
    val editorContentProvider: EditorContentProvider?
        get() = null

    // ============================================================
    // PHASE 4: CORE MISSING APIs
    // Event-driven architecture, user feedback, and plugin storage
    // ============================================================

    /**
     * Optional notification provider for displaying toasts/notifications.
     *
     * Returns null if notification functionality is not available.
     * Dynamic plugins can use this to show user feedback without
     * implementing their own notification UI.
     */
    val notificationProvider: NotificationProvider?
        get() = null

    /**
     * Optional application event bus for state change notifications.
     *
     * Returns null if event bus is not available.
     * Dynamic plugins can use this to react to application events
     * (file changes, project selection, etc.) without polling.
     */
    val applicationEventBus: ApplicationEventBus?
        get() = null

    /**
     * Optional WebRTC peer provider for low-latency co-browse transport.
     *
     * Returns null if the host can't run a WebRTC peer. When present, a sharing
     * plugin can establish a peer-to-peer data channel to a remote viewer
     * (signaling still rides the plugin's own channel), avoiding a relay hop and
     * TCP head-of-line blocking for input/DOM streaming.
     */
    val coBrowseRtcProvider: CoBrowseRtcProvider?
        get() = null

    /**
     * Optional plugin storage factory for persistent data.
     *
     * Returns null if plugin storage is not available.
     * Dynamic plugins can use this to save preferences and state
     * that persists across application restarts.
     */
    val pluginStorageFactory: PluginStorageFactory?
        get() = null

    /**
     * Optional generic dialog provider for common dialogs.
     *
     * Returns null if dialog functionality is not available.
     * Dynamic plugins can use this for text input, confirmation,
     * and choice dialogs with consistent styling.
     */
    val genericDialogProvider: GenericDialogProvider?
        get() = null

    /**
     * Optional provider for the people the current user shares an organisation
     * with.
     *
     * Returns null when organisation data is not available, which is the normal
     * state on a host with no organisation plugin loaded, so a recipient picker
     * must degrade to "no teammates to show" rather than treating null as an
     * error.
     *
     * Prefer this over [userManagementProvider] for anything a regular user
     * does: that one is the admin directory and carries roles. Prefer it over
     * [supabaseDataProvider] so each sharing feature stops hand-rolling the same
     * co-membership join.
     *
     * This member requires a BossConsole release containing this version of
     * [PluginContext], which is [HostImplemented]. Consumers must gate direct
     * access with `minBossVersion`; installing a newer API jar alone cannot add
     * the getter to an older host's parent-first copy. The nullable default
     * applies only once the getter exists on the host.
     */
    val organisationMembersProvider: OrganisationMembersProvider?
        get() = null

    /**
     * Optional navigation resolver provider for PSI-based code navigation.
     *
     * Returns null if navigation services are not available.
     * Dynamic editor plugins can use this to resolve Cmd+Click navigation
     * targets using the host's PSI infrastructure.
     */
    val navigationResolverProvider: NavigationResolverProvider?
        get() = null

    /**
     * Optional semantic token provider for PSI-based semantic highlighting.
     *
     * Returns null if semantic highlighting is not available.
     * Dynamic editor plugins can use this to get semantic tokens
     * (function calls, property accesses, etc.) from the host's PSI analysis.
     */
    val semanticTokenProvider: SemanticTokenProvider?
        get() = null

    /**
     * Optional navigation target provider for cursor positioning after file navigation.
     *
     * Returns null if navigation target functionality is not available.
     * Dynamic editor plugins can use this to listen for navigation events
     * and position their cursor at the target location (e.g., after Cmd+Click
     * go-to-definition or clicking a usage in the usages popup).
     */
    val navigationTargetProvider: NavigationTargetProvider?
        get() = null

    /**
     * Optional clipboard provider for reading/writing system clipboard.
     *
     * Returns null if clipboard access is not available.
     * Dynamic plugins can use this instead of AWT clipboard which
     * doesn't work under classloader isolation.
     */
    val clipboardProvider: ClipboardProvider?
        get() = null

    /**
     * Optional file picker provider for open/save file dialogs.
     *
     * Returns null if file picker is not available.
     * Dynamic plugins can use this for file open and save operations.
     */
    val filePickerProvider: FilePickerProvider?
        get() = null

    /**
     * Optional keyboard shortcut provider for querying key bindings.
     *
     * Returns null if keyboard shortcut information is not available.
     * Dynamic plugins can use this to display shortcut information.
     */
    val keyboardShortcutProvider: KeyboardShortcutProvider?
        get() = null

    /**
     * Optional cache provider for managing plugin cached data.
     *
     * Returns null if cache management is not available.
     * Dynamic plugins can use this to manage their own cache directories.
     */
    val cacheProvider: CacheProvider?
        get() = null

    /**
     * Optional background task provider for structured task management.
     *
     * Returns null if task management is not available.
     * Dynamic plugins can use this for named, trackable background tasks.
     */
    val backgroundTaskProvider: BackgroundTaskProvider?
        get() = null

    /**
     * Optional diagnostic provider for plugin diagnostic reporting.
     *
     * Returns null if diagnostic reporting is not available.
     * Dynamic plugins can use this to report and query diagnostic info.
     */
    val diagnosticProvider: DiagnosticProvider?
        get() = null

    /**
     * Optional directory picker provider for file browser plugins.
     *
     * Returns null if directory picker functionality is not available.
     * Dynamic plugins can use this for the codebase panel's "Open Project" feature.
     */
    val directoryPickerProvider: DirectoryPickerProvider?
        get() = null

    /**
     * Optional project data provider for managing recent projects.
     *
     * Returns null if project management is not available.
     * Dynamic plugins can use this to track and select projects.
     */
    val projectDataProvider: ProjectDataProvider?
        get() = null

    /**
     * Optional access to configured provider connections (Settings → AI Providers, or the
     * owning plugin's UI such as Secret Manager → AI), credentials and generation defaults.
     *
     * Returns null when LLM access isn't available. Plugins that offer AI
     * features (e.g. the Jupyter notebook) use this to reuse the configured keys
     * instead of managing their own; hide unavailable AI affordances when this provider
     * is null. A null [LlmProvider.activeConfig] means no ready-to-use default, not that
     * every connection is unavailable: consumers owning a model picker should check
     * [LlmProvider.configuredProviders] and supply their own selection.
     *
     * Host-implemented, but the host only relays: the value is the
     * [LlmProviderSettingsAPI] registered by the plugin that owns provider
     * configuration, so this is null whenever that plugin isn't installed or
     * hasn't finished registering. Gate with manifest `minBossVersion` (host
     * relay) — the [LlmProvider]/[LlmConfig] types themselves ship with the api
     * jar and gate with `minApiVersion`.
     */
    val llmProvider: LlmProvider?
        get() = null

    /**
     * Optional exchange of the signed-in BOSS session for a short-lived
     * credential from a broker the host knows about.
     *
     * This is how a provider that has no API key to paste is reached: the user is
     * already signed in, and an organisation-run gateway mints a scoped key for
     * that identity. The plugin never sees the session token, only the credential
     * it bought - see [BrokeredCredentialProvider], which also explains why a
     * broker is named by id and not by URL.
     *
     * Null on a host with no brokers configured, which is the common case. Gate
     * with manifest `minBossVersion` for the host release that implements it; the
     * types themselves ship with the api jar.
     */
    val brokeredCredentialProvider: BrokeredCredentialProvider?
        get() = null

    /**
     * Optional declaration that BOSS is being shown to a remote viewer.
     *
     * While any handle from [RemoteViewProvider.beginRemoteView] is open the host avoids
     * OS-owned UI such as native menus, which a remote viewer cannot see or click.
     *
     * Gate with manifest `minBossVersion` for the host release that implements it (the release
     * carrying BossConsole #1880); the [RemoteViewProvider] type itself follows `minApiVersion`.
     * `minApiVersion` alone is not enough: on an older host this property does not exist, and the
     * host's `BinaryCompatibilityValidator` refuses to load the plugin rather than returning null.
     * A plugin that must also run below that floor follows the [downloadCenterProvider] note: keep
     * the reference out of its `ai.rever.boss.plugin.*` classes, behind `catch (LinkageError)`.
     * Null on a host that has the surface but no provider; treat that as "nothing to declare".
     */
    val remoteViewProvider: RemoteViewProvider?
        get() = null

    // ============================================================
    // SEARCH PROVIDER REGISTRATION
    // Enables plugins to contribute to global search results
    // ============================================================

    /**
     * Register a search provider for global search.
     *
     * Plugins can implement SearchProvider to contribute results to the
     * application's global search (Spotlight). Results from all registered
     * providers are aggregated and displayed together.
     *
     * Example usage:
     * ```kotlin
     * class MyPlugin : DynamicPlugin {
     *     override fun register(context: PluginContext) {
     *         context.registerSearchProvider(MySearchProvider())
     *     }
     * }
     * ```
     *
     * @param provider The search provider to register
     */
    fun registerSearchProvider(provider: SearchProvider) {}

    /**
     * Unregister a search provider.
     *
     * Should be called when the plugin is disposed to clean up.
     *
     * @param providerId The ID of the provider to unregister
     */
    fun unregisterSearchProvider(providerId: String) {}

    // ============================================================
    // MCP TOOL PROVIDER REGISTRATION
    // Enables plugins to contribute tools to the `boss` MCP server.
    // Tools are live only while the plugin is active — the host removes
    // them automatically when the plugin is disabled or unloaded.
    // ============================================================

    /**
     * Register a provider of MCP tools.
     *
     * Plugins implement [McpToolProvider] to expose typed tools to in-terminal
     * agents (surfaced as `mcp__boss__<name>`). Register in `register()`; the
     * host unregisters automatically on disable/unload, so the tool set always
     * tracks the set of active plugins.
     *
     * Example usage:
     * ```kotlin
     * override fun register(context: PluginContext) {
     *     context.registerMcpToolProvider(MyToolProvider())
     * }
     * ```
     *
     * @param provider The tool provider to register
     */
    fun registerMcpToolProvider(provider: McpToolProvider) {}

    /**
     * Unregister an MCP tool provider by id.
     *
     * Optional — the host also unregisters on disable/unload — but plugins may
     * call it from `dispose()` for symmetry.
     *
     * @param providerId The [McpToolProvider.providerId] to unregister
     */
    fun unregisterMcpToolProvider(providerId: String) {}

    /**
     * Registers an [McpToolExecutionObserver] for best-effort execution display/tracing.
     * Observation previews are sanitized and may be omitted; this is not a complete audit log.
     *
     * Compatibility: [PluginContext] is [HostImplemented]. Consumers must gate these
     * registration members with the `minBossVersion` of the host release that introduces
     * them, and the observation types with the `minApiVersion` that publishes them.
     * Installing a newer API jar does not add members to an older host's pinned context.
     * The default `false` only detects missing capability when the member itself exists.
     * To support hosts below that floor in one plugin build, isolate all gated references
     * outside `ai.rever.boss.plugin.*` and guard entry to that adapter with `LinkageError`
     * handling; a null check or catch inside the plugin contract package is insufficient.
     *
     * Lifecycle and Identity:
     * - Plugin-facing observer IDs are host-scoped to the specific [PluginContext] instance.
     * - Unregistering or unloading the plugin explicitly suppresses future callback admission.
     * - Callbacks already admitted/in-flight may finish.
     * - Duplicate registrations with the same observer ID may be ignored or overwritten by the host.
     * - Disabling/reloading a plugin clears existing registrations and requires re-registration.
     *
     * @param observer The observer to register.
     * @return `true` if the host accepted and registered the observer, or `false` if observation
     *         capability is unavailable on a host exposing this member. Plugins should use
     *         a `false` return to present an informative unsupported-host state.
     */
    fun registerMcpToolExecutionObserver(observer: McpToolExecutionObserver): Boolean = false

    /**
     * Unregister an MCP tool execution observer by its plugin-facing id. Unknown ids are
     * harmless. The host-version gate on [registerMcpToolExecutionObserver] also applies here.
     */
    fun unregisterMcpToolExecutionObserver(observerId: String) {}

    /**
     * Optional read-side registry of all plugin-contributed MCP tools.
     *
     * Returns null if MCP tooling is unavailable. Used by the MCP server bridge
     * (the terminal-tab plugin) to mirror tools onto the live MCP server and to
     * route tool calls; ordinary plugins do not need this.
     */
    val mcpToolRegistry: McpToolRegistry?
        get() = null

    // ============================================================
    // UI EXTENSION REGISTRIES
    // Enables plugins to extend host chrome (panel top-bar menus,
    // settings pages, deep-link actions, keyboard shortcuts, status
    // bar) without host code changes. All registrations are removed
    // automatically when the plugin is disabled or unloaded. All
    // register/unregister methods default to no-ops so plugins built
    // against them degrade gracefully on older hosts (gate on
    // minBossVersion for the host release that renders them).
    // ============================================================

    /**
     * Contribute menu items to the shared top bar of sidebar panels
     * (kebab + right-click menu). See [PanelMenuContribution] for the
     * cross-plugin targeting story.
     */
    fun registerPanelMenuContribution(contribution: PanelMenuContribution) {}

    /** Unregister a panel menu contribution by [PanelMenuContribution.contributionId]. */
    fun unregisterPanelMenuContribution(contributionId: String) {}

    /**
     * Register a settings page rendered inside the host settings window
     * under a "Plugins" divider. See [SettingsPageProvider].
     */
    fun registerSettingsPage(provider: SettingsPageProvider) {}

    /** Unregister a settings page by [SettingsPageProvider.pageId]. */
    fun unregisterSettingsPage(pageId: String) {}

    /**
     * Register a handler for `boss://plugin?id=<handlerId>&action=…` deep
     * links. See [DeepLinkActionHandler].
     */
    fun registerDeepLinkActionHandler(handler: DeepLinkActionHandler) {}

    /** Unregister a deep-link action handler by [DeepLinkActionHandler.handlerId]. */
    fun unregisterDeepLinkActionHandler(handlerId: String) {}

    /**
     * Register global keyboard actions (GLOBAL context only). See
     * [ShortcutActionProvider] for binding-conflict rules.
     */
    fun registerShortcutActionProvider(provider: ShortcutActionProvider) {}

    /** Unregister a shortcut provider by [ShortcutActionProvider.providerId]. */
    fun unregisterShortcutActionProvider(providerId: String) {}

    /**
     * Register a widget in the host status (bottom) bar. See
     * [StatusBarItemProvider].
     */
    fun registerStatusBarItem(provider: StatusBarItemProvider) {}

    /** Unregister a status-bar item by [StatusBarItemProvider.itemId]. */
    fun unregisterStatusBarItem(itemId: String) {}

    // ============================================================
    // PLUGIN-TO-PLUGIN API ACCESS
    // These methods enable plugins to expose and consume APIs from
    // other plugins, supporting a decentralized plugin architecture.
    // ============================================================

    /**
     * Get a plugin API by its interface type.
     *
     * This allows plugins to access APIs exposed by other plugins without
     * direct compile-time dependencies. The API must have been registered
     * using [registerPluginAPI] by another plugin.
     *
     * Example usage:
     * ```kotlin
     * val editorApi = context.getPluginAPI(EditorPluginAPI::class.java)
     * editorApi?.openFile("/path/to/file.kt")
     * ```
     *
     * @param apiClass The interface class of the API to retrieve
     * @return The API implementation, or null if not registered
     */
    fun <T : Any> getPluginAPI(apiClass: Class<T>): T? = null

    /**
     * Register a plugin API for other plugins to consume.
     *
     * Plugins can expose their capabilities by registering API interfaces.
     * The API will be registered under all interfaces implemented by the
     * provided object.
     *
     * Example usage:
     * ```kotlin
     * class MyEditorAPI : EditorPluginAPI {
     *     override fun openFile(path: String) { ... }
     * }
     *
     * override fun register(context: PluginContext) {
     *     context.registerPluginAPI(MyEditorAPI())
     * }
     * ```
     *
     * @param api The API implementation to register
     */
    fun registerPluginAPI(api: Any) {}
}

/**
 * Interface for plugin modules.
 *
 * Each plugin module should expose an object implementing this interface
 * to allow the host application to register the plugin.
 */
interface Plugin {
    /**
     * Unique identifier for this plugin.
     */
    val pluginId: String

    /**
     * Human-readable name for this plugin.
     */
    val displayName: String

    /**
     * Register this plugin's panels and tab types with the host application.
     *
     * @param context The plugin context providing access to registries
     */
    fun register(context: PluginContext)

    /**
     * Called when the plugin is being disposed.
     * Override to clean up any resources.
     */
    fun dispose() {}
}
