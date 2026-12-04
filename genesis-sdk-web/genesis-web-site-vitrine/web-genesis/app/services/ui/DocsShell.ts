// Mise en page des pages Docs / Ecosystem / About : contenu + « On this page »
// (plus de sidebar : les pages de la section sont dans le dropdown de la navbar, services/ui/Topbar.ts)
export function useDocsShell(props: { crumb: string; title: string }) {
  const main = ref<HTMLElement | null>(null)
  const toc = ref<{ id: string; text: string }[]>([])
  const active = ref('')

  function buildToc() {
    toc.value = Array.from(main.value?.querySelectorAll('h2[id]') ?? [])
      .map(h => ({ id: h.id, text: h.textContent?.trim() || '' }))
  }
  let obs: IntersectionObserver | null = null
  onMounted(() => {
    buildToc()
    obs = new IntersectionObserver(entries => {
      for (const e of entries) if (e.isIntersecting) active.value = e.target.id
    }, { rootMargin: '-80px 0px -70% 0px' })
    main.value?.querySelectorAll('h2[id]').forEach(h => obs!.observe(h))
  })
  onBeforeUnmount(() => obs?.disconnect())
  useHead({ title: () => `${props.title} · Genesis` })
  return { main, toc, active }
}
