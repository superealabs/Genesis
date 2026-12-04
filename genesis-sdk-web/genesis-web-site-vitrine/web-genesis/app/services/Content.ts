// Table t_content (Siteback : /tcontents).
// « files » = un fichier HTML par langue : { contents: [ { langue: "FR", file: "/upload/navbar/FR/docs-guide.html" } ] }
import { siteback, siteApi } from './http'
import { LANGUE_PAR_DEFAUT } from './Langue'
import type { Navbar } from './Navbar'

export interface ContentFile { langue: string; file: string }
export interface ContentFiles { contents: ContentFile[] }

export interface Content {
  id?: number; nom: string; route: string; files: ContentFiles; ordre: number
  navbaridTNavbar: Navbar | { id: number }
}

/** Fichier de l'accueil dans une langue (pas de ligne dans t_content) */
export const homeFile = (langue: string = LANGUE_PAR_DEFAUT) => `/upload/navbar/${langue}/accueil.html`
export const HOME_FILE = homeFile()

export const ContentService = {
  Getall: () => siteback.list<Content>('tcontents', 'ordre,asc'),
  GetContentId: (id: number) => siteback.get<Content>('tcontents', id),
  GetContentWithNavbar: async (navbar: Navbar) =>
    (await siteback.list<Content>('tcontents', 'ordre,asc')).filter(c => c.navbaridTNavbar?.id === navbar.id),
  GetByRoute: async (route: string) =>
    (await siteback.list<Content>('tcontents', 'ordre,asc')).find(c => c.route === route) ?? null,
  Set: (c: Content) => siteback.save<Content>('tcontents', {
    id: c.id, nom: c.nom, route: c.route, ordre: Number(c.ordre),
    files: { contents: (c.files?.contents ?? []).filter(f => f.file) },
    navbaridTNavbar: { id: Number(c.navbaridTNavbar?.id) }
  }),
  Delete: (id: number) => siteback.remove('tcontents', id),

  /** Fichier d'une langue exactement (ou null) */
  GetFileExact: (c: Pick<Content, 'files'> | null | undefined, langue: string) =>
    c?.files?.contents?.find(f => f.langue === langue)?.file ?? null,
  /** Fichier d'une langue, sinon le français, sinon le premier */
  GetFile: (c: Pick<Content, 'files'> | null | undefined, langue: string) =>
    ContentService.GetFileExact(c, langue) ?? ContentService.GetFileExact(c, LANGUE_PAR_DEFAUT) ?? c?.files?.contents?.[0]?.file ?? null,
  /** Remplace (ou ajoute) le fichier d'une langue */
  SetFile: (c: Content, langue: string, file: string) => {
    const others = (c.files?.contents ?? []).filter(f => f.langue !== langue)
    c.files = { contents: [...others, { langue, file }] }
    return c
  },

  /** Lit le HTML d'un fichier */
  ReadFile: (path: string) => siteApi<string>('/content-file', { query: { path }, responseType: 'text' }),
  /** Lit l'accueil dans une langue (français si la traduction n'existe pas) */
  ReadHome: async (langue: string) =>
    ContentService.ReadFile(homeFile(langue)).catch(() => ContentService.ReadFile(HOME_FILE)).catch(() => ''),
  /** Écrit le HTML dans public/upload/navbar/<LANGUE>/<nom>.html et renvoie son chemin */
  WriteFile: (name: string, html: string, langue: string, path?: string | null) =>
    siteApi<{ path: string }>('/content-file', { method: 'PUT', body: { name, html, langue, path } }).then(r => r.path)
}
