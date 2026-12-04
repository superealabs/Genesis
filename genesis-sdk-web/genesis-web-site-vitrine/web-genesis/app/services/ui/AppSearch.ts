// Barre « Rechercher » du site, comme sur vuejs.org : bouton dans la topbar, Ctrl K ou « / » pour ouvrir,
// ↑ ↓ pour choisir, Entrée pour ouvrir, Échap pour fermer.
import { useSearch, type SearchHit } from './Search'

export function useAppSearch() {
  const { loading, failed, load, search, readRecent, saveRecent, clearRecent } = useSearch()
  const open = ref(false)
  const query = ref('')
  const active = ref(0)
  const recent = ref<SearchHit[]>([])
  const input = ref<HTMLInputElement | null>(null)
  const list = ref<HTMLElement | null>(null)
  const isMac = ref(false)

  const showingRecent = computed(() => !query.value.trim())

  /** Résultats regroupés par rubrique (Docs, Ecosystem…) : la rubrique du meilleur résultat d'abord */
  const groups = computed(() => {
    const found = showingRecent.value ? recent.value : search(query.value)
    const map = new Map<string, SearchHit[]>()
    for (const hit of found) map.set(hit.section, [...(map.get(hit.section) ?? []), hit])
    let i = 0
    return [...map.entries()].map(([section, list]) => ({ section, items: list.map(hit => ({ hit, i: i++ })) }))
  })
  /** Même ordre qu'à l'écran : ↑ ↓ suivent la liste affichée */
  const hits = computed(() => groups.value.flatMap(g => g.items.map(x => x.hit)))

  async function show() {
    open.value = true
    query.value = ''
    active.value = 0
    recent.value = readRecent()
    load()
    await nextTick()
    input.value?.focus()
  }
  function hide() { open.value = false }

  function go(hit?: SearchHit) {
    if (!hit) return
    saveRecent(hit)
    hide()
    navigateTo(hit.to)
  }

  function move(step: number) {
    const n = hits.value.length
    if (!n) return
    active.value = (active.value + step + n) % n
    nextTick(() => list.value?.querySelector<HTMLElement>(`[data-i="${active.value}"]`)?.scrollIntoView({ block: 'nearest' }))
  }

  function onKeydown(e: KeyboardEvent) {
    if (e.key === 'ArrowDown') { e.preventDefault(); move(1) }
    else if (e.key === 'ArrowUp') { e.preventDefault(); move(-1) }
    else if (e.key === 'Enter') { e.preventDefault(); go(hits.value[active.value]) }
    else if (e.key === 'Escape') { e.preventDefault(); hide() }
  }

  watch(query, () => { active.value = 0 })

  // Raccourcis globaux : Ctrl K / ⌘ K, et « / » quand on n'écrit pas déjà dans un champ
  function onGlobalKey(e: KeyboardEvent) {
    const typing = (e.target as HTMLElement)?.closest?.('input, textarea, select, [contenteditable="true"]')
    if ((e.key === 'k' || e.key === 'K') && (e.ctrlKey || e.metaKey)) {
      e.preventDefault()
      open.value ? hide() : show()
    } else if (e.key === '/' && !typing && !open.value) {
      e.preventDefault()
      show()
    }
  }
  onMounted(() => {
    isMac.value = /Mac|iPhone|iPad/.test(navigator.platform || navigator.userAgent)
    window.addEventListener('keydown', onGlobalKey)
  })
  onBeforeUnmount(() => window.removeEventListener('keydown', onGlobalKey))

  // Pas de défilement de la page derrière la fenêtre (scrollbar-gutter: stable : la navbar ne bouge pas)
  watch(open, v => { if (import.meta.client) document.documentElement.style.overflow = v ? 'hidden' : '' })
  const route = useRoute()
  watch(() => route.fullPath, hide)

  function forgetRecent() {
    clearRecent()
    recent.value = []
  }

  return { loading, failed, open, query, active, input, list, isMac, showingRecent, groups, hits, show, hide, go, onKeydown, forgetRecent }
}
