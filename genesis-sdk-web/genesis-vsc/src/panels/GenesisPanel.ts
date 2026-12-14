import * as vscode from 'vscode';
import * as fs from 'fs';
import * as path from 'path';
import { GenesisApiService } from '../services/GenesisApiService';
import { WebviewMessageRouter } from '../services/WebviewMessageRouter';
import type { RecentResetScope } from '../services/core/recent/RecentStorageService';
import type { ConfigResetScope } from '../services/core/config/ConfigStorageService';

export class GenesisPanel {
    private static instance: GenesisPanel | undefined;
    

    private static readonly WEBVIEW_DIST_PATH = ['packages', 'webview', 'dist'];
    private static readonly ICON_PATH = ['resources', 'genesis-icon.png'];

    private static shutdownTimer: NodeJS.Timeout | undefined;

    private static readonly SHUTDOWN_DELAY_MS = 5 * 60 * 1000;

    private panel: vscode.WebviewPanel;
    private shutdownTimer: NodeJS.Timeout | null = null;
    
    // Le routeur qui s'occupe de tous les messages métier
    private messageRouter: WebviewMessageRouter;

    private constructor(
        panel: vscode.WebviewPanel,
        private readonly context: vscode.ExtensionContext,
        private readonly genesisApi: GenesisApiService
    ) {
        this.panel = panel;
        
        // 1. Initialisation du routeur de messages
        this.messageRouter = new WebviewMessageRouter(this.panel, this.genesisApi, this.context);
        
        // 2. Chargement de l'interface et du thème
        this.loadHtml();
        this.watchConfiguration();
        
        // 3. Enregistrement des événements de la webview
        this.panel.onDidDispose(() => {
            GenesisPanel.instance = undefined;
            this.scheduleShutdown();
        });

        this.registerMessageHandler();
    }

    static show(context: vscode.ExtensionContext, genesisApi: GenesisApiService): void {
        GenesisPanel.cancelShutdown();
        if (GenesisPanel.instance) {
            GenesisPanel.instance.panel.reveal();
            return;
        }

        const panel = vscode.window.createWebviewPanel(
            'genesisWebview',
            'Genesis',
            vscode.ViewColumn.Active,
            {
                enableScripts: true,
                // UTILISATION DE LA VARIABLE CENTRALISÉE
                localResourceRoots: [vscode.Uri.joinPath(context.extensionUri, ...GenesisPanel.WEBVIEW_DIST_PATH)],
                retainContextWhenHidden: true
            }
        );

        // Icône du panel
        panel.iconPath = vscode.Uri.joinPath(context.extensionUri, ...GenesisPanel.ICON_PATH);


        GenesisPanel.instance = new GenesisPanel(panel, context, genesisApi);
    }

    private loadHtml(): void {
        // UTILISATION DE LA VARIABLE CENTRALISÉE
        const webviewDist = vscode.Uri.joinPath(this.context.extensionUri, ...GenesisPanel.WEBVIEW_DIST_PATH);
        
        const htmlPath = path.join(webviewDist.fsPath, 'index.html');
        let html = fs.readFileSync(htmlPath, 'utf8');
        
        const baseUri = this.panel.webview.asWebviewUri(webviewDist);
        
        // Remplace les chemins relatifs ou absolus des assets par l'URI sécurisée de la webview
        html = html.replace(/(?:\.\/|\/)assets\//g, `${baseUri}/assets/`);
        
        this.panel.webview.html = html;
    }

    private getThemeConfig(): { theme: string; colorMode: string } {
        const config = vscode.workspace.getConfiguration('genesis');
        return {
            theme: config.get<string>('theme', 'genesis'),
            colorMode: config.get<string>('colorMode', 'auto')
        };
    }

    private watchConfiguration(): void {
        vscode.workspace.onDidChangeConfiguration((event) => {
            if (event.affectsConfiguration('genesis.theme') || event.affectsConfiguration('genesis.colorMode')) {
                this.panel.webview.postMessage({ type: 'themeChanged', payload: this.getThemeConfig() });
            }
        });
    }

    private scheduleShutdown(): void {
        // GenesisPanel.cancelShutdown();
        // console.log('[Genesis] Arrêt de l\'API programmé dans 5 minutes...');
        // GenesisPanel.shutdownTimer = setTimeout(() => {
        //     GenesisPanel.shutdownTimer = undefined;
        //     this.genesisApi.stop();
        // }, GenesisPanel.SHUTDOWN_DELAY_MS);
    }

    private static cancelShutdown(): void {
        if (GenesisPanel.shutdownTimer) {
            clearTimeout(GenesisPanel.shutdownTimer);
            GenesisPanel.shutdownTimer = undefined;
        }
    }

    private registerMessageHandler(): void {
        this.panel.webview.onDidReceiveMessage(async (message) => {
            
            // ── 1. Message de Cycle de Vie (Géré UNIQUEMENT par le Panel) ──
            if (message.type === 'ready') {
                GenesisPanel.cancelShutdown();

                if (!this.genesisApi.isRunning()) {
                    console.log('[Genesis] Démarrage de l\'API à la demande...');
                    try {
                        await this.genesisApi.start(this.context);
                    } catch (err) {
                        console.error('[Genesis] Échec du démarrage de l\'API, passage en mode dégradé (Mock).', err);
                    }
                }

                this.panel.webview.postMessage({
                    type: 'init',
                    payload: {
                        port: this.genesisApi.getPort(),
                        theme: this.getThemeConfig(),
                        isOffline: !this.genesisApi.getStatus().ready
                    }
                });
                return; // IMPORTANT : on s'arrête ici, on ne passe pas au routeur
            }

            if (message.type === 'SET_THEME_MODE') {
                await this.handleSetThemeMode(message.payload);
                return;
            }

            // ── 2. Messages Métier (Délégués au Routeur) ────────────────────
            await this.messageRouter.route(message);
        });
    };

    /**
     * Notifie la webview qu'un reset de récents a eu lieu pour rafraîchir l'UI.
     */
    static notifyRecentReset(scope: RecentResetScope): void {
        GenesisPanel.instance?.panel.webview.postMessage({
            type: 'recentReset',
            payload: { scope }
        });
    }

    static notifyConfigReset(scope: ConfigResetScope): void {
        GenesisPanel.instance?.panel.webview.postMessage({
            type: 'configReset',
            payload: { scope }
        });
    }

    private async handleSetThemeMode(payload: { colorMode?: 'light' | 'dark' | 'auto' }): Promise<void> {
        const colorMode = payload?.colorMode;

        // Validation
        if (colorMode !== 'light' && colorMode !== 'dark' && colorMode !== 'auto') {
            console.warn('[Genesis] SET_THEME_MODE : colorMode invalide', colorMode);
            return;
        }

        const config = vscode.workspace.getConfiguration('genesis');
        const current = config.get<string>('colorMode');

        // Évite un write inutile
        if (current !== colorMode) {
            await config.update('colorMode', colorMode, vscode.ConfigurationTarget.Global);
        }

        // ✅ Confirmation DIRECTE à la webview
        //    (ne dépend pas de watchConfiguration, qui peut ne pas se déclencher
        //    si la valeur est identique)
        this.panel.webview.postMessage({
            type: 'themeChanged',
            payload: this.getThemeConfig()
        });
    }
}