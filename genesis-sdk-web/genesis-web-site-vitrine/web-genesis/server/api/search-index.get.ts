// GET /api/search-index → index de recherche du site (barre « Rechercher », Ctrl K)
// Une entrée par page et par titre (h2 / h3) : rubrique de la navbar, page, titre, ancre et texte.
// Les pages viennent de Siteback (t_navbar + t_content) et leur texte des fichiers HTML de public/upload/navbar/<LANGUE>.
// ?langue=EN : index dans cette langue (le français quand une page n'est pas traduite).

interface SearchEntry {
  section: string     // rubrique de la navbar (Docs, Ecosystem, About…)
  page: string        // nom de la page
  route: string       // lien de la page
  heading?: string    // titre dans la page (h2 / h3)
  anchor?: string     // id du h2 le plus proche, pour arriver au bon endroit
  text: string        // texte du passage, sans balises
}

interface RestPage<T> { data?: { content?: T[] } }
interface NavbarRow { id: number; nom: string; ordre: number }
interface ContentRow { id: number; nom: string; route: string; files?: { contents?: { langue: string; file: string }[] }; ordre: number; navbaridTNavbar?: { id: number } }

const homeFile = (langue: string) => `/upload/navbar/${langue}/accueil.html`
const CACHE_MS = 60_000

/** Entrée du Playground (page applicative, sans fichier HTML) dans chaque langue */
const PLAYGROUND: Record<string, SearchEntry> = {
  FR: { section: 'Playground', page: 'Générer un projet', route: '/playground',
    text: 'Générez un projet Spring Boot, .NET ou frontend à partir de votre script SQL, directement dans le navigateur.' },
  EN: { section: 'Playground', page: 'Generate a project', route: '/playground',
    text: 'Generate a Spring Boot, .NET or frontend project from your SQL script, right in your browser.' }
}
const caches = new Map<string, { at: number; entries: SearchEntry[] }>()

async function listSiteback<T>(entity: string): Promise<T[]> {
  const c = useRuntimeConfig()
  const base = (c.sitebackInternal as string) || (c.public.siteback as string)
  const r = await $fetch<RestPage<T>>(`${base}/${entity}`, { query: { page: 0, size: 1000, sortParam: 'ordre,asc' } })
  return r.data?.content ?? []
}

async function readPage(path?: string | null): Promise<string> {
  if (!path) return ''
  try {
    const { key } = uploadKey(path)
    const raw = await useStorage('uploads').getItemRaw(key)
    if (raw == null) return ''
    return Buffer.isBuffer(raw) ? raw.toString('utf-8') : typeof raw === 'string' ? raw : Buffer.from(raw).toString('utf-8')
  } catch {
    return ''
  }
}

const ENTITIES: Record<string, string> = { amp: '&', lt: '<', gt: '>', quot: '"', apos: "'", nbsp: ' ', rsquo: '’', lsquo: '‘', laquo: '«', raquo: '»', hellip: '…', mdash: '—', ndash: '–', rsaquo: '›' }

/** HTML → texte simple (sans balises, scripts ni commentaires) */
function toText(html: string): string {
  return html
    .replace(/<(script|style|svg)[\s\S]*?<\/\1>/gi, ' ')
    .replace(/<!--[\s\S]*?-->/g, ' ')
    .replace(/<[^>]+>/g, ' ')
    .replace(/&(#\d+|#x[\da-f]+|\w+);/gi, (m, e: string) =>
      e[0] === '#' ? String.fromCodePoint(e[1]?.toLowerCase() === 'x' ? parseInt(e.slice(2), 16) : parseInt(e.slice(1), 10)) : ENTITIES[e.toLowerCase()] ?? m)
    .replace(/\s+/g, ' ')
    .trim()
}

/** Découpe une page en passages : l'intro, puis un passage par h2 / h3 */
function splitPage(section: string, page: string, route: string, html: string): SearchEntry[] {
  const out: SearchEntry[] = []
  const re = /<h([23])([^>]*)>([\s\S]*?)<\/h\1>/gi
  let last = 0
  let current: { heading?: string; anchor?: string } = {}
  let anchorH2: string | undefined

  const push = (chunk: string) => {
    const text = toText(chunk)
    if (current.heading || text) out.push({ section, page, route, ...current, text })
  }
  for (const m of html.matchAll(re)) {
    push(html.slice(last, m.index))
    const id = /\bid\s*=\s*["']([^"']+)["']/i.exec(m[2] || '')?.[1]
    if (m[1] === '2') anchorH2 = id
    current = { heading: toText(m[3] || ''), anchor: id || anchorH2 }
    last = m.index! + m[0].length
  }
  push(html.slice(last))
  // Toujours au moins une entrée pour la page elle-même
  if (!out.length) out.push({ section, page, route, text: '' })
  return out
}

async function buildIndex(langue: string): Promise<SearchEntry[]> {
  const [navbars, contents] = await Promise.all([
    listSiteback<NavbarRow>('tnavbars'),
    listSiteback<ContentRow>('tcontents')
  ])
  const entries: SearchEntry[] = []

  // Seulement les pages qui existent dans la langue choisie (plus de repli sur le français)
  const home = await readPage(homeFile(langue))
  if (home) entries.push(...splitPage(langue === 'EN' ? 'Home' : 'Accueil', langue === 'EN' ? 'Home' : 'Accueil', '/', home))
  entries.push(PLAYGROUND[langue] ?? PLAYGROUND.FR!)

  const pages = await Promise.all(contents.map(async c => {
    const navbar = navbars.find(n => n.id === c.navbaridTNavbar?.id)
    if (!navbar || !c.route || c.route === '/playground') return []
    const exact = c.files?.contents?.find(f => f.langue === langue)?.file
    const html = exact ? await readPage(exact) : ''
    return html ? splitPage(navbar.nom, c.nom, c.route, html) : []
  }))
  for (const p of pages) entries.push(...p)
  return entries
}

export default defineEventHandler(async event => {
  const langue = safeLangue(getQuery(event).langue)
  let cache = caches.get(langue)
  if (!cache || Date.now() - cache.at > CACHE_MS) {
    try {
      cache = { at: Date.now(), entries: await buildIndex(langue) }
      caches.set(langue, cache)
    } catch (e: any) {
      if (cache) return cache.entries   // Siteback indisponible : on garde l'ancien index
      throw createError({ statusCode: 502, statusMessage: 'Index de recherche indisponible (Siteback est-il lancé ?)' })
    }
  }
  setHeader(event, 'Cache-Control', 'public, max-age=60')
  return cache.entries
})
