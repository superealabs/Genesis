import { usePlayground } from "./Playground"


export function usePgStepFramework() {
  const { s } = usePlayground()
  const search = ref('')
  const lang = ref<number | null>(null)
  const list = computed(() => s.value.frameworks.filter(f =>
    (lang.value == null || f.languageId === lang.value) &&
    `${f.name} ${f.coreFramework} ${f.type}`.toLowerCase().includes(search.value.toLowerCase())))
  const langName = (id: number) => s.value.languages.find(l => l.id === id)?.name ?? ''
  const usedLangs = computed(() => s.value.languages.filter(l => s.value.frameworks.some(f => f.languageId === l.id)))

  return { s, search, lang, list, langName, usedLangs }
}
