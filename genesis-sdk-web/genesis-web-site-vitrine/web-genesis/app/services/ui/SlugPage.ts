// Toutes les pages du site (docs, ecosystem, about...) : chemin sans « / » final
export function useSlugPage() {
  const route = useRoute()
  const path = computed(() => route.path.replace(/\/$/, '') || '/')
  return { path }
}
