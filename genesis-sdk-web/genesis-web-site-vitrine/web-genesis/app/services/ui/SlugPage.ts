// Toutes les pages du site (docs, ecosystem, about...) : chemin sans « / » final
// Avec la langue dans l'adresse (/en/docs/guide), la page cherchée est /docs/guide
import { useLangue } from './Langue'

export function useSlugPage() {
  const { chemin } = useLangue()
  const path = computed(() => chemin.value.replace(/\/$/, '') || '/')
  return { path }
}
