// Étape « Script SQL » — éditeur de code + panneau latéral (Tables à générer | Assistant IA)
import { usePlayground } from "./Playground"
import { useTheme } from "./Theme"
import IconTable from "@genesis-labs/web-core/core/components/ui/icons/IconTable.vue"
import IconBot from "@genesis-labs/web-core/core/components/ui/icons/IconBot.vue"


export function usePgStepScript() {
  const { s, analyseScript, selectDatabase, suggestedDatabases, askAi, applyAiScript } = usePlayground()
  const { theme } = useTheme()
  const fileInput = ref<HTMLInputElement | null>(null)
  const chat = ref<HTMLElement | null>(null)

  const panel = ref<'tables' | 'ai'>('tables')
  const PANELS = [
    { value: 'tables', label: 'Tables', icon: IconTable },
    { value: 'ai', label: 'Assistant IA', icon: IconBot }
  ]
  const filter = ref<'all' | 'table' | 'view'>('all')
  const FILTERS = [{ value: 'all', label: 'Tous' }, { value: 'table', label: 'Tables' }, { value: 'view', label: 'Vues' }]
  const search = ref('')
  const COMPONENTS = [
    { value: 'model', label: 'Modèles' }, { value: 'dao', label: 'Repositories (DAO)' },
    { value: 'service', label: 'Services' }, { value: 'controller', label: 'Contrôleurs' }
  ]
  const SUGGESTIONS = [
    'Une boutique : clients, produits, commandes et lignes de commande',
    'Une école : étudiants, cours, inscriptions avec une note',
    'Ajoute une table fournisseur liée aux produits'
  ]

  /** Tables + vues du script, filtrées comme la liste « Disponibles » de genesis-vsc */
  const entities = computed(() => {
    const q = search.value.trim().toLowerCase()
    return [
      ...s.value.tables.map(name => ({ name, kind: 'table' as const })),
      ...s.value.views.map(name => ({ name, kind: 'view' as const }))
    ].filter(e => (filter.value === 'all' || e.kind === filter.value) && e.name.toLowerCase().includes(q))
  })
  const listOf = (kind: 'table' | 'view') => kind === 'table' ? s.value.selectedTables : s.value.selectedViews
  const isChecked = (e: { name: string; kind: 'table' | 'view' }) => listOf(e.kind).includes(e.name)
  function toggle(list: string[], v: string) {
    const i = list.indexOf(v); i < 0 ? list.push(v) : list.splice(i, 1)
  }
  const allChecked = computed(() => entities.value.length > 0 && entities.value.every(isChecked))
  function toggleAll() {
    const check = !allChecked.value
    for (const e of entities.value) {
      const list = listOf(e.kind)
      if (check !== list.includes(e.name)) toggle(list, e.name)
    }
  }

  const modelOptions = computed(() => s.value.ai.models.map(m => ({ label: m.name, value: m.id })))
  const mismatch = computed(() => s.value.error.includes('ne correspond pas'))

  async function loadFile(e: Event) {
    const input = e.target as HTMLInputElement
    const f = input.files?.[0]
    if (f) s.value.script = await f.text()
    input.value = ''
  }
  async function useDatabase(db: (typeof s.value.databases)[number]) {
    selectDatabase(db)
    await analyseScript()
  }
  function send() {
    askAi()
  }
  function onKey(e: KeyboardEvent) {
    if (e.key === 'Enter' && !e.shiftKey) { e.preventDefault(); send() }
  }
  async function apply(script: string, mode: 'replace' | 'append') {
    await applyAiScript(script, mode)
    panel.value = 'tables'
  }

  watch(() => s.value.script, () => { s.value.tables = []; s.value.views = [] })
  watch(() => s.value.ai.messages.length, () => nextTick(() => {
    if (chat.value) chat.value.scrollTop = chat.value.scrollHeight
  }))

  return { s, analyseScript, selectDatabase, suggestedDatabases, askAi, applyAiScript, theme, fileInput, chat, panel, PANELS, filter, FILTERS, search, COMPONENTS, SUGGESTIONS, entities, listOf, isChecked, toggle, allChecked, toggleAll, modelOptions, mismatch, loadFile, useDatabase, send, onKey, apply }
}
