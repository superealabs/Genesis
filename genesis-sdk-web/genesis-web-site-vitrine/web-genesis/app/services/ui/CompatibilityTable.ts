// Compatibilité par framework et base de données, lue dans genesis-api.
import { useGenesisCatalog } from './GenesisCatalog'

export function useCompatibilityTable() {
  const { data, error, pending } = useGenesisCatalog()
  const backends = computed(() => (data.value?.frameworks ?? []).filter(f => f.isProd))
  const frontNames = computed(() => (data.value?.frontends ?? []).filter(f => f.type === 'spa').map(f => f.coreFramework || f.name).join(' · '))
  return { data, error, pending, backends, frontNames }
}
