// Admin.js du cahier des charges : accès par raccourci clavier, connexion en deux étapes (mot de passe + code reçu par email),
// envoi de fichiers, ajout / modification des contenus et de l'équipe, historique, déconnexion.
// Toute la sécurité est dans le backend (Siteback) : ce service ne fait qu'appeler ses API.
import { siteback } from './http'
import { AdminSession } from './AdminSession'
import { uploadFile } from './Upload'
import { ContentService, type Content } from './Content'
import { EquipeService, type Equipe } from './Equipe'
import { NavbarService, type Navbar } from './Navbar'
import { CharteGraphiqueService, type CharteGraphique } from './CharteGraphique'
import { LangueService, type Langue } from './Langue'
import type { Status } from './Status'

export type EtatConnexion = 'CONNECTE' | 'EN_ATTENTE' | null
export interface SessionAdmin { etat: EtatConnexion; email?: string; expiration?: string }

export interface Trace {
  id: number; date: string; pageModif: string; idContentOrEquipe: number | null; description: string | null
  admin: { id: number; email: string } | null; status: Status
}
export interface FiltresTraces { pageModif?: string; status?: string; email?: string; debut?: string; fin?: string }

/** Pages modifiables depuis l'administration (= nom de la table enregistré dans page_modif) */
export type PageAdmin = 't_content' | 't_equipe' | 't_navbar' | 't_charte_graphique' | 't_langue'
export type StatutModif = 'AJOUT' | 'MODIFICATION' | 'SUPPRESSION'
/** Contenu d'une trace : id de la ligne (id_content_or_equipe) et description */
export interface TraceContent { id: number | null; description: string }

const MODIFICATEURS = ['Control', 'Shift', 'Alt', 'Meta']
let dernierEnvoi = 0

export const AdminService = {
  // ─── verifieAccesAdmin ───

  /** commandeSurClavier : touche + modificateurs → "Ctrl+Shift+G" (null sans Ctrl / Alt / ⌘) */
  commandeSurClavier(e: KeyboardEvent): string | null {
    if (!(e.ctrlKey || e.altKey || e.metaKey) || MODIFICATEURS.includes(e.key)) return null
    const touche = e.code?.startsWith('Key') ? e.code.slice(3) : e.code?.startsWith('Digit') ? e.code.slice(5) : e.key
    return [e.ctrlKey && 'Ctrl', e.altKey && 'Alt', e.shiftKey && 'Shift', e.metaKey && 'Meta', touche.toUpperCase()]
      .filter(Boolean).join('+')
  },

  /** Le backend compare la commande avec t_acces_admin (la bonne commande n'est jamais envoyée au navigateur) */
  async verifieAccesAdmin(commande: string): Promise<boolean> {
    const r = await siteback.call<{ acces: boolean }>('/admin/acces', { method: 'POST', body: { commande } })
    return !!r?.acces
  },

  /** Écoute le clavier sur tout le site ; le bon raccourci ouvre /admin */
  ecouterClavier() {
    window.addEventListener('keydown', async (e) => {
      const commande = AdminService.commandeSurClavier(e)
      if (!commande || Date.now() - dernierEnvoi < 400) return
      dernierEnvoi = Date.now()
      try {
        if (await AdminService.verifieAccesAdmin(commande)) {
          AdminSession.setUnlocked(true)
          await navigateTo('/admin')
        }
      } catch { /* backend indisponible : rien */ }
    })
  },

  // ─── loginAdmin ───

  /** Étape 1 — envoieEmail : vérifie email + mot de passe ; le backend envoie un code à 6 chiffres à cet admin et renvoie la clé de l'onglet */
  async envoieEmail(email: string, mdp: string) {
    const r = await siteback.call<{ cle: string }>('/admin/login', { method: 'POST', body: { email, mdp } })
    AdminSession.setCle(r.cle)
  },

  /** Étape 2 — verifierCode : le code tapé ouvre la session (8 h). Erreurs : 400 code faux, 410 expiré, 429 trop d'essais */
  async verifierCode(code: string): Promise<SessionAdmin> {
    const r = await siteback.call<{ email: string }>('/admin/verifier', { method: 'POST', body: { code } })
    return { etat: 'CONNECTE', email: r.email }
  },

  /** Nouveau code par email (au plus une fois par minute) */
  async renvoyerCode() {
    await siteback.call('/admin/renvoyer-code', { method: 'POST' })
  },

  /** verificationDansBaseSiConfirmationEmail : état de la connexion de cet onglet (CONNECTE, EN_ATTENTE du code, ou rien) */
  async verificationDansBaseSiConfirmationEmail(): Promise<SessionAdmin> {
    if (!AdminSession.getCle()) return { etat: null }
    try {
      return await siteback.call<SessionAdmin>('/admin/session')
    } catch {
      AdminSession.setCle(null)
      return { etat: null }
    }
  },

  async logout() {
    try { await siteback.call('/admin/logout', { method: 'POST' }) } catch { /* déjà déconnecté */ }
    AdminSession.setCle(null)
    AdminSession.setUnlocked(false)
  },

  // ─── upload ───

  /** Page HTML : upload/navbar/{langue}/{contentNom}.html */
  upload: (file: File, langue: string, contentNom: string) => uploadFile(file, 'navbar', langue, contentNom),
  uploadImage: (file: File) => uploadFile(file, 'images'),
  uploadDocument: (file: File) => uploadFile(file, 'icon'),

  // ─── modifOrAddContentOrEquipe ───

  /** GetPage : tables modifiables, demandées au backend (GET /admin/pages) */
  GetPages: () => siteback.call<PageAdmin[]>('/admin/pages'),

  /** GetPage : nom de la table (page_modif) et action — ajout (sans id) ou modification (avec id) */
  GetPage(page: PageAdmin, element: { id?: number | null }): { pageModif: PageAdmin; status: StatutModif } {
    return { pageModif: page, status: element?.id ? 'MODIFICATION' : 'AJOUT' }
  },

  /** addTracesContent : ligne dans t_trace_modif_admin (POST /admin/traces) */
  addTracesContent: (pageModif: PageAdmin | 'fichier', traceContent: TraceContent, status: StatutModif) =>
    siteback.call<Trace>('/admin/traces', {
      method: 'POST',
      body: { pageModif, idContentOrEquipe: traceContent.id, status, description: traceContent.description }
    }),

  /** VerifiIFcontentOrEquipe : enregistre dans la bonne table (le backend ajoute la trace) */
  VerifiIFcontentOrEquipe(page: PageAdmin, element: any) {
    switch (page) {
      case 't_equipe': return EquipeService.Set(element as Equipe)
      case 't_content': return ContentService.Set(element as Content)
      case 't_navbar': return NavbarService.Set(element as Navbar)
      case 't_charte_graphique': return CharteGraphiqueService.Set(element as CharteGraphique)
      case 't_langue': return LangueService.set(element as Langue)
    }
  },

  /**
   * Ajout (sans id) ou modification (avec id), puis trace :
   *   GetPage → VerifiIFcontentOrEquipe (Equipe.js / Content.js…) → addTracesContent
   * Pour un contenu, le HTML est d'abord écrit dans le fichier de la langue.
   */
  async modifOrAddContentOrEquipe(page: PageAdmin, element: any, page_html?: { html: string; langue: string }) {
    const { pageModif, status } = AdminService.GetPage(page, element)
    if (page === 't_content' && page_html && element.route !== '/playground') {
      const nomFichier = String(element.route).replace(/^\/|\/$/g, '').replace(/\//g, '-') || 'page'
      const ancien = ContentService.GetFileExact(element, page_html.langue)
      const path = await ContentService.WriteFile(nomFichier, page_html.html, page_html.langue, ancien)
      ContentService.SetFile(element, page_html.langue, path)
    }
    const saved: any = await AdminService.VerifiIFcontentOrEquipe(pageModif, element)
    const nom = saved?.nom ?? element?.nom ?? saved?.file ?? element?.file ?? ''
    const langue = page_html ? ` [${page_html.langue}]` : ''
    await AdminService.addTracesContent(pageModif, {
      id: saved?.id ?? element?.id ?? null,
      description: `${status === 'AJOUT' ? 'Ajout' : 'Modification'} dans ${pageModif}${nom ? ' : ' + nom : ''}${langue}`
    }, status)
    return saved
  },

  async supprimer(page: PageAdmin, element: { id: number; nom?: string; file?: string }) {
    switch (page) {
      case 't_equipe': await EquipeService.Delete(element.id); break
      case 't_content': await ContentService.Delete(element.id); break
      case 't_navbar': await NavbarService.Delete(element.id); break
      case 't_charte_graphique': await CharteGraphiqueService.Delete(element.id); break
      case 't_langue': await LangueService.Delete(element.id); break
    }
    const nom = element.nom ?? element.file ?? ''
    await AdminService.addTracesContent(page, { id: element.id, description: `Suppression dans ${page}${nom ? ' : ' + nom : ''}` }, 'SUPPRESSION')
  },

  // ─── Historique (t_trace_modif_admin) ───

  async GetTraces(filtres: FiltresTraces = {}): Promise<Trace[]> {
    const query = Object.fromEntries(Object.entries(filtres).filter(([, v]) => v))
    const page = await siteback.call<{ content: Trace[] }>('/admin/traces', { query: { ...query, size: 200 } })
    return page?.content ?? []
  },

  /** Contenu ou membre modifié, retrouvé grâce à page_modif + id_content_or_equipe */
  GetElementOfTrace: (id: number) => siteback.call<Record<string, unknown> | null>(`/admin/traces/${id}/element`)
}
