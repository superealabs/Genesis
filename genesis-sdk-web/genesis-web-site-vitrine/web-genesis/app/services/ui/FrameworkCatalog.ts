// Liste des frameworks (backend, frontend) et des bases, lue dans genesis-api.
import { useGenesisCatalog } from './GenesisCatalog'

export function useFrameworkCatalog() {
  const { data, error, pending } = useGenesisCatalog()
  const lang = (id: number) => data.value?.languages.find(l => l.id === id)?.name ?? '—'
  const spaFrontends = computed(() => (data.value?.frontends ?? []).filter(x => x.type === 'spa'))
  return { data, error, pending, lang, spaFrontends }
}
