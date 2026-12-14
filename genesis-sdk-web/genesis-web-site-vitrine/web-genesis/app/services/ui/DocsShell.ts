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
  let mutations: MutationObserver | null = null
  /** Titres h2 de la page : sommaire « On this page » + titre actif pendant le défilement */
  function suivreTitres() {
    buildToc()
    obs?.disconnect()
    obs = new IntersectionObserver(entries => {
      for (const e of entries) if (e.isIntersecting) active.value = e.target.id
    }, { rootMargin: '-80px 0px -70% 0px' })
    main.value?.querySelectorAll('h2[id]').forEach(h => obs!.observe(h))
  }
  onMounted(() => {
    suivreTitres()
    // Le texte de la page peut arriver après l'affichage du cadre (changement de langue, navigation) :
    // on refait le sommaire dès que le contenu change, sinon « On this page » restait vide.
    if (main.value) {
      mutations = new MutationObserver(() => suivreTitres())
      mutations.observe(main.value, { childList: true, subtree: true })
    }
  })
  onBeforeUnmount(() => { obs?.disconnect(); mutations?.disconnect() })
  useHead({ title: () => `${props.title} · Genesis` })
  return { main, toc, active }
}
