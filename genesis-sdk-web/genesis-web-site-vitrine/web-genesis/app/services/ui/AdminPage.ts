// Page d'administration : accès (raccourci clavier), connexion par mot de passe + code reçu par email, modifications, historique, déconnexion.
// Toute la logique de la page est ici ; admin.vue ne contient que l'affichage.
import { AdminService, type PageAdmin, type Trace, type FiltresTraces } from '~/services/Admin'
import { AdminSession } from '~/services/AdminSession'
import { EquipeService, type Equipe } from '~/services/Equipe'
import { NavbarService, type Navbar } from '~/services/Navbar'
import { ContentService, homeFile, type Content } from '~/services/Content'
import { CharteGraphiqueService, type CharteGraphique } from '~/services/CharteGraphique'
import { LangueService, LANGUE_PAR_DEFAUT, type Langue } from '~/services/Langue'
import { StatusService, STATUTS_MODIF, type Status } from '~/services/Status'
import { useTheme } from './Theme'

export type Vue = 'chargement' | 'login' | 'code' | 'connecte'
export type Tab = 'content' | 'navbar' | 'equipe' | 'charte' | 'langue' | 'accueil' | 'historique'

/** Entrées de la sidebar de l'administration (icônes : tracés SVG 24×24, dessinés au trait) */
export const TABS: { key: Tab; label: string; description: string; icone: string }[] = [
  { key: 'accueil', label: 'Accueil', description: 'Texte de la page d’accueil, une version par langue.',
    icone: 'M3 11l9-8 9 8v10a1 1 0 0 1-1 1h-5v-7H9v7H4a1 1 0 0 1-1-1z' },
  { key: 'content', label: 'Pages', description: 'Les pages des menus Docs, Ecosystem et About.',
    icone: 'M14 3H6a1 1 0 0 0-1 1v16a1 1 0 0 0 1 1h12a1 1 0 0 0 1-1V8zM14 3v5h5M9 13h6M9 17h6' },
  { key: 'navbar', label: 'Navbar', description: 'Les entrées de la barre de navigation et leur ordre.',
    icone: 'M4 6h16M4 12h16M4 18h10' },
  { key: 'equipe', label: 'Équipe', description: 'Les membres affichés sur la page Équipe.',
    icone: 'M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2M9 11a4 4 0 1 0 0-8 4 4 0 0 0 0 8zM22 21v-2a4 4 0 0 0-3-3.9M16 3.1a4 4 0 0 1 0 7.8' },
  { key: 'charte', label: 'Charte graphique', description: 'Les versions de la charte graphique (PDF).',
    icone: 'M12 22a10 10 0 1 1 10-10c0 2.5-2 3-3.5 3H16a2 2 0 0 0-1.5 3.3A2.2 2.2 0 0 1 12 22zM7.5 10.5h.01M12 7.5h.01M16.5 10.5h.01' },
  { key: 'langue', label: 'Langues', description: 'Les langues proposées aux visiteurs.',
    icone: 'M12 22a10 10 0 1 0 0-20 10 10 0 0 0 0 20zM2 12h20M12 2a15 15 0 0 1 0 20M12 2a15 15 0 0 0 0 20' },
  { key: 'historique', label: 'Historique', description: 'Qui a modifié quoi, et quand.',
    icone: 'M3 12a9 9 0 1 0 3-6.7L3 8M3 3v5h5M12 7v5l3 3' }
]
/** Sections de la sidebar */
const GROUPES_ADMIN: { titre: string; tabs: Tab[] }[] = [
  { titre: 'Contenu', tabs: ['accueil', 'content', 'navbar'] },
  { titre: 'Site', tabs: ['equipe', 'charte', 'langue'] },
  { titre: 'Suivi', tabs: ['historique'] }
]
/** Icônes de la sidebar et de la barre du haut */
export const ICONES_ADMIN = {
  site: 'M14 3h7v7M10 14 21 3M19 14v6a1 1 0 0 1-1 1H4a1 1 0 0 1-1-1V6a1 1 0 0 1 1-1h6',
  deconnexion: 'M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4M16 17l5-5-5-5M21 12H9',
  menu: 'M3 6h18M3 12h18M3 18h18',
  fermer: 'M6 6l12 12M18 6 6 18',
  ajouter: 'M12 5v14M5 12h14',
  modifier: 'M12 20h9M16.5 3.5a2.1 2.1 0 0 1 3 3L7 19l-4 1 1-4z',
  supprimer: 'M3 6h18M8 6V4h8v2M19 6l-1 14H6L5 6',
  voir: 'M2 12s3.5-7 10-7 10 7 10 7-3.5 7-10 7S2 12 2 12zM12 15a3 3 0 1 0 0-6 3 3 0 0 0 0 6z',
  lien: 'M14 3h7v7M10 14 21 3M19 14v6a1 1 0 0 1-1 1H4a1 1 0 0 1-1-1V6a1 1 0 0 1 1-1h6',
  recherche: 'M11 19a8 8 0 1 0 0-16 8 8 0 0 0 0 16zM21 21l-4.3-4.3'
}

// ─── Cartes des listes (moodboard « card listing ») ───
/** Couleur de la pastille d'icône (couleurs de la charte) */
export type Ton = 'sec' | 'pri' | 'acc' | 'neu'
/** Une carte de liste, quelle que soit la table (pages, navbar, équipe, langues, charte) */
export interface Carte {
  cle: string
  titre: string
  /** Icône de la pastille (tracé SVG) ; ignorée si photo ou initiales */
  icone: string
  ton: Ton
  /** Photo (équipe) ou initiales à la place de l'icône */
  photo?: string
  initiales?: string
  /** Lignes de description ; « vert » = affichée comme un lien (route, fichier) */
  lignes: { texte: string; vert?: boolean }[]
  /** Bouton du bas : lien à ouvrir (null = le bouton ouvre le formulaire de modification) */
  lien: string | null
  action: string
  /** Ligne d'origine, passée à edit() / del() */
  row: any
}
/** Icône et couleur d'une page selon sa navbar */
const STYLE_NAVBAR: Record<string, { icone: string; ton: Ton }> = {
  docs: { ton: 'sec', icone: 'M14 3H6a1 1 0 0 0-1 1v16a1 1 0 0 0 1 1h12a1 1 0 0 0 1-1V8zM14 3v5h5M9 13h6M9 17h6' },
  playground: { ton: 'acc', icone: 'M12 2l2.4 6.6L21 9l-5 4.6L17.5 21 12 17.3 6.5 21 8 13.6 3 9l6.6-.4z' },
  ecosystem: { ton: 'pri', icone: 'M12 2 3 7l9 5 9-5zM3 12l9 5 9-5M3 17l9 5 9-5' },
  about: { ton: 'neu', icone: 'M12 22a10 10 0 1 0 0-20 10 10 0 0 0 0 20zM12 16v-4M12 8h.01' }
}
const TONS: Ton[] = ['sec', 'pri', 'acc', 'neu']
function styleNavbar(nom: string, index: number) {
  return STYLE_NAVBAR[nom.toLowerCase()] ?? { ton: TONS[index % TONS.length]!, icone: STYLE_NAVBAR.docs!.icone }
}
/** Onglet → table (page_modif) */
const PAGES: Partial<Record<Tab, PageAdmin>> = {
  content: 't_content', navbar: 't_navbar', equipe: 't_equipe', charte: 't_charte_graphique', langue: 't_langue'
}
export const TABLES_TRACEES = ['t_content', 't_equipe', 't_navbar', 't_charte_graphique', 't_langue', 'fichier']

// ─── Écran de connexion : couleurs du design system (variables --c-* de site.css, voir admin.css) ───
export type Alerte = 'identifiants' | 'tentatives' | 'expiree' | 'deconnecte' | 'code' | 'codeFaux' | 'renvoye' | 'renvoiTropTot' | 'indisponible'
/** Ton de l'alerte = classe login__alert--<genre> dans admin.css */
type Genre = 'error' | 'warning' | 'info' | 'success'

/** Icônes reprises de genesis-web-core (assets/ICONS : sun, moon, show, hide) */
const ICONES = {
  sun: 'M6.995 12c0 2.761 2.246 5.007 5.007 5.007s5.007-2.246 5.007-5.007-2.246-5.007-5.007-5.007S6.995 9.239 6.995 12zM11 19h2v3h-2zm0-17h2v3h-2zm-9 9h3v2H2zm17 0h3v2h-3zM5.637 19.778l-1.414-1.414 2.121-2.121 1.414 1.414zM16.242 6.344l2.122-2.122 1.414 1.414-2.122 2.122zM6.344 7.759 4.223 5.637l1.415-1.414 2.12 2.122zm13.434 10.605-1.414 1.414-2.122-2.122 1.414-1.414z',
  moon: 'M12 11.807A9.002 9.002 0 0 1 10.049 2a9.942 9.942 0 0 0-5.12 2.735c-3.905 3.905-3.905 10.237 0 14.142 3.906 3.906 10.237 3.905 14.143 0a9.946 9.946 0 0 0 2.735-5.119A9.003 9.003 0 0 1 12 11.807z',
  show: 'M12 5c-7.633 0-9.927 6.617-9.948 6.684L1.946 12l.105.316C2.073 12.383 4.367 19 12 19s9.927-6.617 9.948-6.684l.106-.316-.105-.316C21.927 11.617 19.633 5 12 5zm0 11c-2.206 0-4-1.794-4-4s1.794-4 4-4 4 1.794 4 4-1.794 4-4 4zM12 10c-1.084 0-2 .916-2 2s.916 2 2 2 2-.916 2-2-.916-2-2-2z',
  hide: 'M8.073 12.194 4.212 8.333c-1.52 1.657-2.096 3.317-2.106 3.351L2 12l.105.316C2.127 12.383 4.421 19 12.054 19c.929 0 1.775-.102 2.552-.273l-2.746-2.746a3.987 3.987 0 0 1-3.787-3.787zM12.054 5c-1.855 0-3.375.404-4.642.998L3.707 2.293 2.293 3.707l18 18 1.414-1.414-3.298-3.298c2.638-1.953 3.579-4.637 3.593-4.679l.105-.316-.105-.316C21.98 11.617 19.687 5 12.054 5zm1.906 7.546c.187-.677.028-1.439-.492-1.96s-1.283-.679-1.96-.492L10 8.586A3.955 3.955 0 0 1 12.054 8c2.206 0 4 1.794 4 4a3.94 3.94 0 0 1-.587 2.053l-1.507-1.507z'
}

/** Illustrations reprises de genesis-web-core (features/generator/assets) */
const ILLUSTRATIONS = {
  login: { src: '/assets/img/login/generation-illustration.png', titre: 'Bon retour !', texte: 'Espace réservé aux administrateurs de Genesis. Connectez-vous pour gérer les pages, l’équipe et la charte du site.' },
  code: { src: '/assets/img/login/git-illustration.png', titre: 'Presque prêt…', texte: 'Un code à 6 chiffres vient d’être envoyé à votre adresse e-mail. Il est valable 10 minutes.' }
}
const CERCLE = 'M12 22a10 10 0 1 0 0-20 10 10 0 0 0 0 20z'
const ALERTES: Record<Alerte, { genre: Genre; icon: string; titre: string; message: string }> = {
  identifiants: { genre: 'error', icon: CERCLE + 'M15 9l-6 6M9 9l6 6', titre: 'Identifiants incorrects', message: 'E-mail ou mot de passe invalide.' },
  tentatives: { genre: 'warning', icon: CERCLE + 'M12 6v6l4 2', titre: 'Trop de tentatives', message: 'Réessayez dans quelques minutes.' },
  expiree: { genre: 'info', icon: CERCLE + 'M12 16v-4M12 8h.01', titre: 'Code expiré', message: 'Le code n’est plus valable (10 minutes, 5 essais). Reconnectez-vous pour en recevoir un nouveau.' },
  deconnecte: { genre: 'success', icon: CERCLE + 'M8 12l3 3 5-6', titre: 'Déconnexion réussie', message: 'À bientôt.' },
  code: { genre: 'info', icon: 'M4 6h16v12H4zM4 7l8 6 8-6', titre: 'Vérifiez vos e-mails', message: 'Saisissez le code à 6 chiffres envoyé à votre adresse.' },
  codeFaux: { genre: 'error', icon: CERCLE + 'M15 9l-6 6M9 9l6 6', titre: 'Code incorrect', message: 'Vérifiez les 6 chiffres et réessayez.' },
  renvoye: { genre: 'success', icon: CERCLE + 'M8 12l3 3 5-6', titre: 'Nouveau code envoyé', message: 'Utilisez le dernier code reçu.' },
  renvoiTropTot: { genre: 'warning', icon: CERCLE + 'M12 6v6l4 2', titre: 'Patientez un peu', message: 'Un nouveau code peut être demandé une fois par minute.' },
  indisponible: { genre: 'error', icon: CERCLE + 'M12 8v4M12 16h.01', titre: 'Connexion impossible', message: 'Le serveur ne répond pas ou l’e-mail avec le code n’a pas pu être envoyé.' }
}

export function useAdminPage() {
  useHead({ title: 'Administration · Genesis', meta: [{ name: 'robots', content: 'noindex' }] })

  // ─── Connexion ───
  const vue = ref<Vue>('chargement')
  const email = ref('')
  const mdp = ref('')
  const code = ref('')
  const sessionEmail = ref('')
  const loginError = ref('')
  const alerte = ref<Alerte | null>(null)
  const showPw = ref(false)
  /** Attente pendant un appel au serveur : 'login' (envoi de l'e-mail), 'code' (vérification), 'renvoi' */
  const chargement = ref<'login' | 'code' | 'renvoi' | null>(null)

  // Bouton soleil / lune = thème du site
  const { theme, apply } = useTheme()
  const alerteAffichee = computed(() => alerte.value ? ALERTES[alerte.value] : null)
  const illustration = computed(() => ILLUSTRATIONS[vue.value === 'code' ? 'code' : 'login'])
  const themeLabel = computed(() => theme.value === 'light' ? 'Passer en mode sombre' : 'Passer en mode clair')
  const themeIcone = computed(() => theme.value === 'light' ? ICONES.moon : ICONES.sun)
  const oeilLabel = computed(() => showPw.value ? 'Masquer le mot de passe' : 'Afficher le mot de passe')
  const oeilIcone = computed(() => showPw.value ? ICONES.hide : ICONES.show)
  function toggleTheme() { apply(theme.value === 'light' ? 'dark' : 'light') }
  function togglePw() { showPw.value = !showPw.value }

  async function connecte(adresse?: string) {
    vue.value = 'connecte'
    sessionEmail.value = adresse || ''
    langues.value = await LangueService.getAll().catch(() => [{ nom: LANGUE_PAR_DEFAUT }])
    await load()
  }

  /** Étape 2 : écran du code */
  function demanderCode() {
    code.value = ''
    vue.value = 'code'
    alerte.value = 'code'
  }

  async function login() {
    loginError.value = ''
    alerte.value = null
    if (!email.value || !mdp.value) { alerte.value = 'identifiants'; return }
    if (chargement.value) return
    chargement.value = 'login'
    try {
      // l'écran du code n'apparaît qu'une fois l'e-mail parti
      await AdminService.envoieEmail(email.value, mdp.value)
      mdp.value = ''
      showPw.value = false
      demanderCode()
    } catch (e: any) {
      alerte.value = e.status === 401 ? 'identifiants' : e.status === 429 ? 'tentatives' : 'indisponible'
      loginError.value = e.message
    } finally {
      chargement.value = null
    }
  }

  async function verifierCode() {
    code.value = code.value.replace(/\D/g, '')
    if (code.value.length !== 6) { alerte.value = 'codeFaux'; return }
    if (chargement.value) return
    chargement.value = 'code'
    try {
      const s = await AdminService.verifierCode(code.value)
      code.value = ''
      alerte.value = null
      await connecte(s.email)
    } catch (e: any) {
      code.value = ''
      if (e.status === 400) { alerte.value = 'codeFaux'; return }
      AdminSession.setCle(null)
      vue.value = 'login'
      alerte.value = e.status === 410 || e.status === 429 || e.status === 401 ? 'expiree' : 'indisponible'
    } finally {
      chargement.value = null
    }
  }

  async function renvoyerCode() {
    if (chargement.value) return
    chargement.value = 'renvoi'
    try {
      await AdminService.renvoyerCode()
      alerte.value = 'renvoye'
    } catch (e: any) {
      alerte.value = e.status === 429 ? 'renvoiTropTot' : e.status === 410 || e.status === 401 ? 'expiree' : 'indisponible'
      if (alerte.value === 'expiree') { AdminSession.setCle(null); vue.value = 'login' }
    } finally {
      chargement.value = null
    }
  }

  function annulerAttente() {
    AdminSession.setCle(null)
    code.value = ''
    alerte.value = null
    vue.value = 'login'
  }

  /** Déconnexion : retour à l'écran de connexion avec « Déconnexion réussie » */
  async function logout() {
    await AdminService.logout()
    AdminSession.setUnlocked(true)       // l'onglet garde l'accès à l'écran de connexion
    form.value = null
    vue.value = 'login'
    alerte.value = 'deconnecte'
  }

  // Au chargement : connexion déjà confirmée, en attente, ou raccourci tapé ; sinon la page « n'existe pas »
  onMounted(async () => {
    const s = await AdminService.verificationDansBaseSiConfirmationEmail()
    if (s.etat === 'CONNECTE') return connecte(s.email)
    if (s.etat === 'EN_ATTENTE') return demanderCode()
    if (AdminSession.isUnlocked()) { vue.value = 'login'; return }
    showError({ statusCode: 404, statusMessage: 'Page introuvable' })
  })

  // ─── Contenus ───
  const tab = ref<Tab>('content')
  const message = ref('')
  const error = ref('')

  // ─── Popup après chaque action (ajout, modification, suppression, envoi) et popup de confirmation ───
  type GenrePopup = 'success' | 'error' | 'info' | 'danger'
  interface Popup { genre: GenrePopup, titre: string, texte: string, confirmer?: string, action?: () => Promise<void> | void }
  const popup = ref<Popup | null>(null)
  const popupEnCours = ref(false)
  function notifier(genre: GenrePopup, titre: string, texte = '') { popup.value = { genre, titre, texte } }
  /** Demande une confirmation : l'action ne part qu'après « Supprimer » */
  function demanderConfirmation(titre: string, texte: string, confirmer: string, action: () => Promise<void> | void) {
    popup.value = { genre: 'danger', titre, texte, confirmer, action }
  }
  async function validerPopup() {
    const p = popup.value
    if (!p?.action) { popup.value = null; return }
    popupEnCours.value = true
    try { popup.value = null; await p.action() } finally { popupEnCours.value = false }
  }
  function fermerPopup() { if (!popupEnCours.value) popup.value = null }
  /** Nom lisible d'un élément pour le message : « Accueil », « Jean Dupont », « charte-v2.pdf »… */
  function nomElement(row: any): string {
    if (!row) return 'L’élément'
    const nom = row.prenom ? `${row.prenom} ${row.nom ?? ''}`.trim() : (row.nom ?? row.file ?? row.route)
    return nom ? `« ${nom} »` : 'L’élément'
  }
  const equipe = ref<Equipe[]>([])
  const navbars = ref<Navbar[]>([])
  const contents = ref<Content[]>([])
  const chartes = ref<CharteGraphique[]>([])
  const langues = ref<Langue[]>([])
  const form = ref<any>(null)
  const html = ref('')                                   // HTML du fichier en cours d'édition
  const editLangue = ref(LANGUE_PAR_DEFAUT)              // langue du fichier en cours d'édition
  const traduction = ref(false)                          // true : la page n'existe pas encore dans cette langue
  const editorMode = ref<'visual' | 'code'>('visual')
  const fichierCourant = computed(() => form.value?.files ? ContentService.GetFileExact(form.value, editLangue.value) : null)
  const routes = computed(() => [...new Set(contents.value.map(c => c.route).filter(Boolean))])

  // Historique
  const traces = ref<Trace[]>([])
  const statuts = ref<Status[]>([])
  const filtres = ref<FiltresTraces>({ pageModif: '', status: '', email: '', debut: '', fin: '' })
  const element = ref<{ trace: Trace; data: unknown } | null>(null)

  // ─── Sidebar de l'administration ───
  /** Sidebar ouverte sur téléphone / tablette (sur grand écran elle est toujours visible) */
  const menuOuvert = ref(false)
  const groupes = computed(() => GROUPES_ADMIN.map(g => ({ titre: g.titre, tabs: g.tabs.map(k => TABS.find(t => t.key === k)!) })))
  const tabCourant = computed(() => TABS.find(t => t.key === tab.value)!)
  /** Onglets qui affichent une liste (tableau + bouton Ajouter) */
  const estListe = computed(() => tab.value !== 'accueil' && tab.value !== 'historique')
  const initiale = computed(() => (sessionEmail.value || '?').charAt(0).toUpperCase())
  function choisirTab(k: Tab) {
    tab.value = k
    menuOuvert.value = false
  }

  // ─── Listes en cartes : recherche, filtre par navbar ───
  const recherche = ref('')
  /** Filtre des pages par navbar (null = toutes) */
  const filtreNavbar = ref<number | null>(null)
  watch(tab, () => { recherche.value = ''; filtreNavbar.value = null })

  const nbPages = (navbarId?: number) => contents.value.filter(c => c.navbaridTNavbar?.id === navbarId).length
  /** Puces de filtre au-dessus des pages : Toutes + une par navbar, avec le nombre de pages */
  const filtresNavbar = computed(() => tab.value !== 'content' ? [] : [
    { id: null as number | null, nom: 'Toutes', nb: contents.value.length },
    ...navbars.value.map(n => ({ id: n.id ?? null, nom: n.nom, nb: nbPages(n.id) }))
  ])

  /** Toutes les cartes de l'onglet courant, avant recherche */
  const toutesLesCartes = computed<Carte[]>(() => {
    switch (tab.value) {
      case 'content': {
        const liste = filtreNavbar.value === null ? contents.value : contents.value.filter(c => c.navbaridTNavbar?.id === filtreNavbar.value)
        return liste.map(c => {
          const nav = navbarDe(c.navbaridTNavbar?.id ?? 0)
          const st = styleNavbar(nav, navbars.value.findIndex(n => n.id === c.navbaridTNavbar?.id))
          return {
            cle: `c${c.id}`, titre: c.nom, icone: st.icone, ton: st.ton, row: c,
            lignes: [{ texte: `${nav || 'Sans navbar'} · position ${c.ordre}` }, { texte: c.route, vert: true }, { texte: `Langues : ${languesDe(c) === '—' ? 'aucun fichier' : languesDe(c)}` }],
            lien: c.route, action: 'Voir la page'
          }
        })
      }
      case 'navbar':
        return navbars.value.map((n, i) => {
          const st = styleNavbar(n.nom, i)
          const nb = nbPages(n.id)
          return {
            cle: `n${n.id}`, titre: n.nom, icone: st.icone, ton: st.ton, row: n,
            lignes: [{ texte: `Position ${n.ordre} dans la barre` }, { texte: `${nb} page${nb > 1 ? 's' : ''}` }],
            lien: null, action: 'Modifier'
          }
        })
      case 'equipe':
        return equipe.value.map(m => ({
          cle: `e${m.id}`, titre: [m.prenom, m.nom].filter(Boolean).join(' '), icone: '', ton: 'pri' as Ton, row: m,
          photo: m.photo || undefined, initiales: (m.prenom?.[0] ?? '') + (m.nom?.[0] ?? ''),
          lignes: [{ texte: m.poste || 'Poste non renseigné' }, ...(m.email ? [{ texte: m.email }] : []),
            ...(m.github ? [{ texte: m.github.replace(/^https?:\/\//, ''), vert: true }] : [])],
          lien: m.github || m.linkedin || null, action: m.github ? 'Profil GitHub' : m.linkedin ? 'Profil LinkedIn' : 'Modifier'
        }))
      case 'langue':
        return langues.value.map(l => {
          const nb = contents.value.filter(c => c.files?.contents?.some(f => f.langue === l.nom)).length
          return {
            cle: `l${l.id}`, titre: l.nom, ton: 'sec' as Ton, row: l, icone: TABS.find(t => t.key === 'langue')!.icone,
            lignes: [{ texte: `${nb} page${nb > 1 ? 's' : ''} traduite${nb > 1 ? 's' : ''}` }],
            lien: null, action: 'Modifier'
          }
        })
      case 'charte':
        return chartes.value.map(c => ({
          cle: `g${c.id}`, titre: c.version ? `Version ${c.version}` : 'Charte graphique', ton: 'acc' as Ton, row: c,
          icone: TABS.find(t => t.key === 'charte')!.icone,
          lignes: [{ texte: c.dateAjout ? `Ajoutée le ${new Date(c.dateAjout).toLocaleDateString('fr-FR')}` : 'Date inconnue' },
            { texte: c.file.split('/').pop() || c.file, vert: true }],
          lien: c.file, action: 'Ouvrir le fichier'
        }))
      default:
        return []
    }
  })
  /** Cartes affichées : filtrées par la recherche (titre et description) */
  const cartes = computed(() => {
    const q = recherche.value.trim().toLowerCase()
    if (!q) return toutesLesCartes.value
    return toutesLesCartes.value.filter(c => [c.titre, ...c.lignes.map(l => l.texte)].join(' ').toLowerCase().includes(q))
  })

  const languesDe = (c: Content) => (c.files?.contents ?? []).map(f => f.langue).join(', ') || '—'
  const navbarDe = (id: number) => navbars.value.find(n => n.id === Number(id))?.nom ?? ''

  async function load() {
    error.value = ''
    try {
      if (tab.value === 'equipe') equipe.value = await EquipeService.Getall()
      if (tab.value === 'navbar' || tab.value === 'content') navbars.value = await NavbarService.Getall()
      if (tab.value === 'content' || tab.value === 'navbar' || tab.value === 'langue') contents.value = await ContentService.Getall()
      if (tab.value === 'charte') chartes.value = await CharteGraphiqueService.Getall()
      if (tab.value === 'langue') langues.value = await LangueService.getAll()
      if (tab.value === 'accueil') { form.value = { accueil: true }; await chargerHtml() }
      if (tab.value === 'historique') {
        statuts.value = (await StatusService.getAll()).filter(s => STATUTS_MODIF.includes(s.nom))
        await chargerTraces()
      }
    } catch (e: any) { error.value = e.message }
  }
  watch(tab, () => { form.value = null; message.value = ''; element.value = null; if (vue.value === 'connecte') load() })

  /** HTML de la langue choisie ; si la traduction n'existe pas, on part du français */
  async function chargerHtml() {
    traduction.value = false
    if (tab.value === 'accueil') {
      html.value = await ContentService.ReadFile(homeFile(editLangue.value)).catch(async () => {
        traduction.value = editLangue.value !== LANGUE_PAR_DEFAUT
        return ContentService.ReadHome(LANGUE_PAR_DEFAUT)
      })
      return
    }
    const f = form.value
    if (!f) return
    const exact = ContentService.GetFileExact(f, editLangue.value)
    const source = exact ?? ContentService.GetFile(f, LANGUE_PAR_DEFAUT)
    traduction.value = !exact && !!source
    html.value = source ? await ContentService.ReadFile(source).catch(() => '') : ''
  }
  watch(editLangue, () => { if (form.value) chargerHtml() })

  /** Un formulaire vient de s'ouvrir : on fait défiler jusqu'à lui (sur téléphone, il est sous le tableau) */
  watch(form, (nouveau, ancien) => {
    if (nouveau && !ancien && tab.value !== 'accueil') {
      nextTick(() => document.querySelector('.admin__form')?.scrollIntoView({ behavior: 'smooth', block: 'start' }))
    }
  })
  async function edit(row?: any) {
    message.value = ''
    if (tab.value === 'equipe') form.value = row ? { ...row } : { nom: '', prenom: '', poste: '', email: '', photo: '', github: '', linkedin: '' }
    if (tab.value === 'navbar') form.value = row ? { ...row } : { nom: '', ordre: navbars.value.length + 1 }
    if (tab.value === 'charte') form.value = row ? { ...row } : { file: '', version: '', dateAjout: new Date().toISOString().slice(0, 10) }
    if (tab.value === 'langue') form.value = row ? { ...row } : { nom: '' }
    if (tab.value === 'content') {
      form.value = row
        ? { ...row, files: { contents: [...(row.files?.contents ?? [])] }, navbarId: row.navbaridTNavbar?.id }
        : { nom: '', route: '/', files: { contents: [] }, ordre: contents.value.length + 1, navbarId: navbars.value[0]?.id }
      await chargerHtml()
    }
  }

  async function save() {
    error.value = ''; message.value = ''
    const f = form.value
    const modification = !!f?.id
    try {
      const page = PAGES[tab.value]
      if (tab.value === 'accueil') {
        await ContentService.WriteFile('accueil', html.value, editLangue.value, homeFile(editLangue.value))
        traduction.value = false
      } else if (tab.value === 'content') {
        const avecHtml = f.route !== '/playground' && (html.value || ContentService.GetFileExact(f, editLangue.value))
        await AdminService.modifOrAddContentOrEquipe('t_content', { ...f, navbaridTNavbar: { id: Number(f.navbarId) } },
          avecHtml ? { html: html.value, langue: editLangue.value } : undefined)
      } else if (page) {
        await AdminService.modifOrAddContentOrEquipe(page, f)
      }
      if (tab.value === 'accueil') notifier('success', 'Page d’accueil enregistrée', `Version ${editLangue.value} mise à jour sur le site.`)
      else if (modification) notifier('success', 'Modification enregistrée', `${nomElement(f)} a été modifié.`)
      else notifier('success', 'Ajout enregistré', `${nomElement(f)} a été ajouté.`)
      if (tab.value !== 'accueil') { await load(); form.value = null }
      refreshNuxtData()   // navbar, pages, équipe, charte, langues du site
    } catch (e: any) {
      error.value = e.message
      notifier('error', modification ? 'Modification impossible' : 'Enregistrement impossible', e.message)
    }
  }

  async function del(row: any) {
    const page = PAGES[tab.value]
    if (!page) return
    demanderConfirmation('Supprimer cet élément ?', `${nomElement(row)} sera supprimé définitivement. Cette action ne peut pas être annulée.`, 'Supprimer', async () => {
      try {
        await AdminService.supprimer(page, row)
        notifier('success', 'Suppression effectuée', `${nomElement(row)} a été supprimé.`)
        await load(); refreshNuxtData()
      } catch (e: any) {
        error.value = e.message
        notifier('error', 'Suppression impossible', e.message)
      }
    })
  }

  /** Envoi d'un fichier : photo (images), charte (icon) ou page HTML (upload/navbar/{langue}/{contentNom}) */
  async function upload(field: string, kind: 'image' | 'document' | 'page', e: Event) {
    const file = (e.target as HTMLInputElement).files?.[0]
    if (!file) return
    error.value = ''
    try {
      if (kind === 'image') form.value[field] = await AdminService.uploadImage(file)
      if (kind === 'document') form.value[field] = await AdminService.uploadDocument(file)
      if (kind === 'page') {
        const nom = String(form.value.route || form.value.nom || 'page').replace(/^\/|\/$/g, '').replace(/\//g, '-')
        const path = await AdminService.upload(file, editLangue.value, nom)
        ContentService.SetFile(form.value, editLangue.value, path)
        await chargerHtml()
      }
      notifier('success', 'Fichier envoyé', `${file.name} est prêt. Pensez à enregistrer.`)
    } catch (err: any) {
      error.value = err.message
      notifier('error', 'Envoi impossible', err.message)
    }
  }

  // ─── Historique ───
  async function chargerTraces() {
    error.value = ''
    try { traces.value = await AdminService.GetTraces(filtres.value) }
    catch (e: any) { error.value = e.message }
  }
  function effacerFiltres() {
    filtres.value = { pageModif: '', status: '', email: '', debut: '', fin: '' }
    chargerTraces()
  }
  async function voirElement(t: Trace) {
    try { element.value = { trace: t, data: await AdminService.GetElementOfTrace(t.id) } }
    catch (e: any) { error.value = e.message }
  }
  const dateLisible = (d: string) => new Date(d).toLocaleString('fr-FR', { dateStyle: 'short', timeStyle: 'short' })

  return {
    TABS, ICONES_ADMIN, TABLES_TRACEES, vue, menuOuvert, groupes, tabCourant, estListe, initiale, choisirTab,
    recherche, filtreNavbar, filtresNavbar, cartes, email, mdp, code, sessionEmail, loginError, login, verifierCode, renvoyerCode, annulerAttente, logout,
    showPw, chargement, togglePw, toggleTheme, themeLabel, themeIcone, alerteAffichee, illustration, oeilLabel, oeilIcone,
    tab, message, error, popup, popupEnCours, validerPopup, fermerPopup, equipe, navbars, contents, chartes, langues, form, html, editLangue, traduction, editorMode, routes,
    traces, statuts, filtres, element, fichierCourant, languesDe, navbarDe, edit, save, del, upload, chargerTraces, effacerFiltres, voirElement, dateLisible
  }
}
