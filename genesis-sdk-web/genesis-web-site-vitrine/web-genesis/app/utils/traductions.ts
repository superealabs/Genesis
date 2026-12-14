// Traductions du site vitrine.
// 1) Noms venant de la base : rangés dans t_content.files, à côté du fichier de chaque langue
//    { "contents": [ { "langue": "FR", "file": "/upload/navbar/FR/about-team.html", "nom": "Équipe", "navbar": "À propos" },
//                    { "langue": "EN", "file": "/upload/navbar/EN/about-team.html", "nom": "Team",   "navbar": "About" } ] }
//    « nom » = nom de la page, « navbar » = nom de sa rubrique dans cette langue. t_navbar n'est pas modifiée.
// 2) Textes fixes de l'interface (footer, recherche…) : dictionnaire TEXTES ci-dessous.

export interface EntreeLangue { langue: string; file?: string; nom?: string; navbar?: string }
interface AvecFiles { nom: string; files?: { contents?: EntreeLangue[] } | null }

const LANGUE_DE_SECOURS = 'FR'

const entree = (c: AvecFiles | null | undefined, langue: string, champ: 'nom' | 'navbar') =>
  c?.files?.contents?.find(f => f.langue === langue && f[champ])?.[champ]

export function nomPage(c: AvecFiles | null | undefined, langue: string): string {
  if (!c) return ''
  return entree(c, langue, 'nom') ?? entree(c, LANGUE_DE_SECOURS, 'nom') ?? c.nom
}

export function navbarDePage(c: AvecFiles | null | undefined, langue: string, nomTechnique = ''): string {
  return entree(c, langue, 'navbar') ?? entree(c, LANGUE_DE_SECOURS, 'navbar') ?? nomTechnique
}

export function nomNavbar(n: { nom: string; noms?: NomsLangue | null; contents?: AvecFiles[] } | null | undefined, langue: string): string {
  if (!n) return ''
  const pages = n.contents ?? []
  for (const l of [langue, LANGUE_DE_SECOURS]) {
    // 1) nom saisi dans le formulaire navbar (t_navbar.noms) ; 2) sinon celui rangé dans les pages (t_content.files)
    const trouve = nomExact(n, l) || pages.map(c => entree(c, l, 'navbar')).find(Boolean)
    if (trouve) return trouve
  }
  return n.nom
}

// Noms affichés d'une rubrique du menu, par langue (t_navbar.noms, JSONB) :
//   { "contents": [ { "langue": "FR", "nom": "À propos" }, { "langue": "EN", "nom": "About" } ] }
export interface NomsLangue { contents: { langue: string; nom?: string }[] }

export function nomExact(n: { noms?: NomsLangue | null } | null | undefined, langue: string): string {
  return n?.noms?.contents?.find(x => x.langue === langue)?.nom ?? ''
}

export function definirNom(n: { noms?: NomsLangue | null }, langue: string, valeur: string) {
  const liste = (n.noms?.contents ?? []).filter(x => x.langue !== langue)
  if (valeur.trim()) liste.push({ langue, nom: valeur.trim() })
  n.noms = { contents: liste }
}

export function champLangue(c: AvecFiles | null | undefined, langue: string, champ: 'nom' | 'navbar'): string {
  return c?.files?.contents?.find(f => f.langue === langue)?.[champ] ?? ''
}

export function definirChamp(c: { files?: { contents?: EntreeLangue[] } | null }, langue: string, champ: 'nom' | 'navbar', valeur: string) {
  const liste = [...(c.files?.contents ?? [])]
  const i = liste.findIndex(f => f.langue === langue)
  const actuelle: EntreeLangue = i >= 0 ? { ...liste[i]! } : { langue, file: '' }
  if (valeur.trim()) actuelle[champ] = valeur.trim()
  else delete actuelle[champ]
  if (i >= 0) liste[i] = actuelle
  else liste.push(actuelle)
  c.files = { contents: liste }
}

export const TEXTES = {
  FR: {
    accueil: 'Accueil',
    titreAccueil: 'Genesis · Votre base de données devient une application',
    rechercher: 'Rechercher',
    rechercherRaccourci: 'Rechercher (Ctrl K)',
    rechercherSite: 'Rechercher dans le site',
    rechercherDoc: 'Rechercher dans la documentation',
    annuler: 'Annuler',
    chargementIndex: 'Chargement de l’index…',
    rechercheIndisponible: 'La recherche est indisponible pour le moment.',
    tapezUnMot: 'Tapez un mot : page, titre ou texte.',
    aucunResultat: 'Aucun résultat pour',
    recentes: 'Récentes',
    effacer: 'Effacer',
    footerDescription: 'Genesis crée un projet complet (backend, frontend et sécurité) à partir de votre base de données. Gratuit et open-source.',
    footerLicence: 'Projet open-source sous licence MIT.',
    langueContenu: 'Langue du contenu',
    rechercherLangue: 'Rechercher une langue…',
    aucuneLangue: 'Aucune langue trouvée',
    modeClair: 'Mode clair',
    modeSombre: 'Mode sombre',
    clair: 'Clair',
    sombre: 'Sombre',
    theme: 'Thème',
    menu: 'Menu',
    navigation: 'Navigation principale',
    pageIntrouvable: 'Page introuvable en'
  },
  EN: {
    accueil: 'Home',
    titreAccueil: 'Genesis · Your database becomes an application',
    rechercher: 'Search',
    rechercherRaccourci: 'Search (Ctrl K)',
    rechercherSite: 'Search the site',
    rechercherDoc: 'Search the documentation',
    annuler: 'Cancel',
    chargementIndex: 'Loading the index…',
    rechercheIndisponible: 'Search is unavailable right now.',
    tapezUnMot: 'Type a word: page, title or text.',
    aucunResultat: 'No results for',
    recentes: 'Recent',
    effacer: 'Clear',
    footerDescription: 'Genesis builds a complete project (backend, frontend and security) from your database. Free and open source.',
    footerLicence: 'Open-source project under the MIT license.',
    langueContenu: 'Content language',
    rechercherLangue: 'Search a language…',
    aucuneLangue: 'No language found',
    modeClair: 'Light mode',
    modeSombre: 'Dark mode',
    clair: 'Light',
    sombre: 'Dark',
    theme: 'Theme',
    menu: 'Menu',
    navigation: 'Main navigation',
    pageIntrouvable: 'Page not found in'
  }
} as const

export type CleTexte = keyof typeof TEXTES.FR

export function texteFixe(langue: string, cle: CleTexte): string {
  return (TEXTES as Record<string, Record<CleTexte, string>>)[langue]?.[cle] ?? TEXTES.FR[cle]
}

