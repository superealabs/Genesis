import { useLangue } from './Langue'

// Recherche du site (comme celle de vuejs.org) : index chargé au premier usage, recherche dans le navigateur.

export interface SearchEntry {
  section: string; page: string; route: string; heading?: string; anchor?: string; text: string
}
export interface SearchHit extends SearchEntry {
  key: string; to: string; title: string; snippet: string; score: number
}

/** Minuscules et sans accents : « Générer » trouve « generer » */
export function normalize(s: string) {
  return s.normalize('NFD').replace(/[̀-ͯ]/g, '').toLowerCase()
}

function escapeHtml(s: string) {
  return s.replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]!))
}

/** Met en <mark> les mots cherchés (texte échappé : pas d'injection HTML) */
export function highlight(text: string, words: string[]) {
  if (!words.length) return escapeHtml(text)
  const norm = normalize(text)
  const marks: [number, number][] = []
  for (const w of words) {
    let i = norm.indexOf(w)
    while (i !== -1) { marks.push([i, i + w.length]); i = norm.indexOf(w, i + w.length) }
  }
  marks.sort((a, b) => a[0] - b[0])
  let out = ''; let pos = 0
  for (const [s, e] of marks) {
    if (s < pos) continue
    out += escapeHtml(text.slice(pos, s)) + '<mark>' + escapeHtml(text.slice(s, e)) + '</mark>'
    pos = e
  }
  return out + escapeHtml(text.slice(pos))
}

/** Extrait d'environ 140 caractères autour du premier mot trouvé */
function snippetOf(text: string, words: string[]) {
  if (!text) return ''
  const norm = normalize(text)
  const first = Math.min(...words.map(w => norm.indexOf(w)).filter(i => i >= 0), Infinity)
  if (!isFinite(first) || text.length <= 140) return text.length > 140 ? text.slice(0, 140) + '…' : text
  const start = Math.max(0, first - 50)
  const end = Math.min(text.length, start + 140)
  return (start > 0 ? '…' : '') + text.slice(start, end).trim() + (end < text.length ? '…' : '')
}

const RECENT_KEY = 'genesis-search-recent'

export function useSearch() {
  const { langue } = useLangue()
  const index = useState<SearchEntry[] | null>('search-index', () => null)
  const indexLangue = useState<string>('search-index-langue', () => '')
  const loading = ref(false)
  const failed = ref(false)

  async function load() {
    if ((index.value && indexLangue.value === langue.value) || loading.value) return
    loading.value = true; failed.value = false
    try {
      index.value = await $fetch<SearchEntry[]>('/api/search-index', { query: { langue: langue.value } })
      indexLangue.value = langue.value
    }
    catch { failed.value = true }
    finally { loading.value = false }
  }

  function search(query: string): SearchHit[] {
    const words = normalize(query).split(/\s+/).filter(Boolean)
    if (!words.length || !index.value) return []
    const hits: SearchHit[] = []
    for (const [i, e] of index.value.entries()) {
      const page = normalize(e.page), heading = normalize(e.heading || ''), text = normalize(e.text)
      let score = 0
      let all = true
      for (const w of words) {
        const s = (page.includes(w) ? 10 : 0) + (heading.includes(w) ? 6 : 0) + (text.includes(w) ? 1 : 0)
        if (!s) { all = false; break }
        score += s + (page.startsWith(w) || heading.startsWith(w) ? 3 : 0)
      }
      if (!all) continue
      hits.push({
        ...e, score,
        key: `${i}`,
        to: e.anchor ? `${e.route}#${e.anchor}` : e.route,
        title: highlight(e.heading || e.page, words),
        snippet: highlight(snippetOf(e.text, words), words)
      })
    }
    return hits.sort((a, b) => b.score - a.score).slice(0, 30)
  }

  // Dernières pages ouvertes depuis la recherche (dans ce navigateur seulement)
  function readRecent(): SearchHit[] {
    try { return JSON.parse(localStorage.getItem(RECENT_KEY) || '[]') } catch { return [] }
  }
  function saveRecent(hit: SearchHit) {
    try {
      const plain = { ...hit, title: escapeHtml(hit.heading || hit.page), snippet: '' }
      const list = [plain, ...readRecent().filter(h => h.to !== hit.to)].slice(0, 6)
      localStorage.setItem(RECENT_KEY, JSON.stringify(list))
    } catch { /* stockage indisponible : pas d'historique */ }
  }
  function clearRecent() {
    try { localStorage.removeItem(RECENT_KEY) } catch { /* rien */ }
  }

  return { index, loading, failed, load, search, readRecent, saveRecent, clearRecent }
}
