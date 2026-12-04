// Rendu du HTML d'une page : remplace les marqueurs <!--component:...--> par les composants Vue,
// gère les onglets, les bandeaux qui défilent et les liens internes (sans recharger la page).
import { CharteGraphiqueService } from '~/services/CharteGraphique'
import { EDITEUR, MARQUEURS, NOMS_HTML } from '~/utils/pageBlocks'

// Noms des marqueurs, attributs et liens : config/editeur-blocs.json
const { attributs: AT } = NOMS_HTML

export type Segment = { html: string } | { component: string; inner?: string } | { grid: number; columns: string[] }

export async function usePageRenderer(props: { html: string }) {
  const requete = useAsyncData('charte', () => CharteGraphiqueService.Getall().catch(() => []), { default: () => [] })
  const { data: charte } = requete
  const charteFile = computed(() => charte.value?.at(-1)?.file || EDITEUR.liens.charteParDefaut)

  const segments = computed<Segment[]>(() => {
    const src = (props.html || '').replaceAll(EDITEUR.liens.variableCharte, charteFile.value)
    // Grilles (<!--grid:N--> <!--col--> … <!--/grid-->) et composants (<!--component:X-->)
    const re = MARQUEURS.regexPage()
    const out: Segment[] = []
    let last = 0
    for (const m of src.matchAll(re)) {
      if (m.index! > last) out.push({ html: src.slice(last, m.index) })
      if (m[1]) out.push({ grid: Number(m[1]), columns: m[2]!.split(MARQUEURS.colonneHtml).slice(1) })
      else out.push(m[3] ? { component: m[3] } : { component: m[4]!, inner: m[5] })
      last = m.index! + m[0].length
    }
    if (last < src.length) out.push({ html: src.slice(last) })
    return out
  })

  function onClick(e: MouseEvent) {
    const target = e.target as HTMLElement
    // Bloc de code à onglets (npm | pnpm | yarn…) : affiche le code de l'onglet cliqué
    const ongletCode = target.closest<HTMLElement>(`[${AT.blocCode}] [role="tab"]`)
    if (ongletCode) {
      const groupe = ongletCode.closest(`[${AT.blocCode}]`)!
      const onglets = Array.from(groupe.querySelectorAll<HTMLElement>('[role="tab"]'))
      const blocs = Array.from(groupe.querySelectorAll<HTMLElement>(':scope > pre'))
      const i = onglets.indexOf(ongletCode)
      onglets.forEach((b, k) => b.setAttribute('aria-selected', String(k === i)))
      blocs.forEach((pre, k) => { pre.hidden = k !== i })
      return
    }
    // Bouton Copier : copie le code visible, sans les « $ » d'invite de commande
    const copier = target.closest<HTMLElement>(`[${AT.blocCode}] [${AT.copier}]`)
    if (copier) {
      const pre = Array.from(copier.closest(`[${AT.blocCode}]`)!.querySelectorAll<HTMLElement>(':scope > pre')).find(p => !p.hidden)
      const invite = new RegExp(`^${EDITEUR.codeInvite.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')} `, 'gm')
      const texte = (pre?.textContent || '').replace(invite, '')
      navigator.clipboard?.writeText(texte).then(() => {
        copier.dataset.copied = 'true'
        setTimeout(() => { delete copier.dataset.copied }, 1500)
      }).catch(() => {})
      return
    }
    const tab = target.closest<HTMLElement>('[data-tabs] [role="tab"]')
    if (tab) {
      tab.closest('[data-tabs]')!.querySelectorAll<HTMLElement>('[role="tab"]').forEach(b => {
        const on = b === tab
        b.setAttribute('aria-selected', String(on))
        const panel = document.getElementById(b.getAttribute('aria-controls') || '')
        if (panel) panel.hidden = !on
      })
      return
    }
    const strip = target.closest<HTMLElement>('[data-strip]')
    if (strip) {
      const list = strip.closest('section, div')?.parentElement?.querySelector('[data-strip-list]') ?? document.querySelector('[data-strip-list]')
      list?.scrollBy({ left: Number(strip.dataset.strip) * 240, behavior: 'smooth' })
      return
    }
    const a = target.closest<HTMLAnchorElement>('a[href^="/"]')
    if (a && !a.target && !a.hasAttribute('download') && !a.getAttribute('href')!.startsWith('/assets/')
        && !a.getAttribute('href')!.startsWith('/upload/') && !e.ctrlKey && !e.metaKey) {
      e.preventDefault()
      navigateTo(a.getAttribute('href')!)
    }
  }
  await requete     // toujours en dernier : après un await, le contexte Nuxt n'est plus disponible
  return { segments, onClick }
}
