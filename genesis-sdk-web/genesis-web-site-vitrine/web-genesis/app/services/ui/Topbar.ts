// Barre du haut : navigation avec dropdowns, thème, langue, menu mobile.
// Remplace l'ancienne sidebar : chaque entrée de la navbar ouvre un dropdown avec ses pages (t_content).
import { useNavigation } from './Navigation'
import { useTheme } from './Theme'
import { useLangue } from './Langue'
import { nomPage, nomNavbar } from '~/utils/traductions'

/** Une entrée de la navbar, prête pour l'affichage */
export interface MenuNavbar {
  id: number
  nom: string
  /** Lien direct quand la section n'a qu'une page (ex. Playground) : pas de dropdown */
  lien: string | null
  pages: { id: number; nom: string; route: string; actif: boolean }[]
  /** Une page de cette section est ouverte */
  actif: boolean
  /** Plus de 5 pages : dropdown sur 2 colonnes */
  large: boolean
}

/** Délai avant de fermer quand la souris quitte le menu (laisse le temps d'aller jusqu'au panneau) */
const DELAI_FERMETURE = 150

export function useTopbar() {
  const { navbars, current } = useNavigation()
  const { theme, apply } = useTheme()
  const { langue, langues, chemin, lien } = useLangue()
  const route = useRoute()

  /** Menu mobile (bouton ☰) ouvert */
  const open = ref(false)
  /** id de la navbar dont le dropdown est ouvert (null = aucun) */
  const ouvert = ref<number | null>(null)

  const menus = computed<MenuNavbar[]>(() => navbars.value.map(n => {
    const pages = (n.contents ?? []).map(c => ({
      id: c.id ?? 0, nom: nomPage(c, langue.value), route: lien(c.route),
      actif: chemin.value === c.route || chemin.value.startsWith(c.route + '/')
    }))
    return {
      id: n.id ?? 0, nom: nomNavbar(n, langue.value), pages,
      lien: pages.length === 1 ? pages[0]!.route : (pages.length === 0 ? lien('/') : null),
      actif: current.value?.id === n.id,
      large: pages.length > 5
    }
  }))

  // ── Ouverture / fermeture d'un dropdown ──
  let minuteur: ReturnType<typeof setTimeout> | undefined
  /** Le dropdown ouvert l'a été par le survol de la souris (pas encore par un clic) */
  let viaSurvol = false
  function annulerFermeture() { clearTimeout(minuteur) }

  /** Clic sur le bouton : ouvre, ou ferme s'il était déjà ouvert.
   *  Avec une souris, le survol a déjà ouvert le menu juste avant le clic : ce premier clic le laisse ouvert. */
  function basculer(id: number) {
    annulerFermeture()
    if (ouvert.value === id && viaSurvol) { viaSurvol = false; return }
    viaSurvol = false
    ouvert.value = ouvert.value === id ? null : id
  }
  /** Survol à la souris (ordinateur seulement : sur téléphone, il n'y a pas de survol) */
  function survoler(id: number) {
    if (!import.meta.client || !window.matchMedia('(hover: hover)').matches) return
    annulerFermeture()
    if (ouvert.value !== id) viaSurvol = true
    ouvert.value = id
  }
  function quitter() {
    if (!import.meta.client || !window.matchMedia('(hover: hover)').matches) return
    annulerFermeture()
    minuteur = setTimeout(fermer, DELAI_FERMETURE)
  }
  function fermer() {
    annulerFermeture()
    viaSurvol = false
    ouvert.value = null
  }
  /** Clavier sur le bouton : Flèche bas ouvre et va sur la première page, Échap ferme */
  function clavierBouton(e: KeyboardEvent, id: number) {
    if (e.key === 'ArrowDown') {
      e.preventDefault()
      ouvert.value = id
      nextTick(() => document.querySelector<HTMLElement>(`#menu-${id} a`)?.focus())
    } else if (e.key === 'Escape') {
      fermer()
    }
  }
  /** Clavier dans le panneau : flèches haut / bas entre les pages, Échap ferme et revient au bouton */
  function clavierPanneau(e: KeyboardEvent, id: number) {
    const liens = Array.from(document.querySelectorAll<HTMLElement>(`#menu-${id} a`))
    const i = liens.indexOf(document.activeElement as HTMLElement)
    if (e.key === 'ArrowDown') { e.preventDefault(); liens[(i + 1) % liens.length]?.focus() }
    else if (e.key === 'ArrowUp') { e.preventDefault(); liens[(i - 1 + liens.length) % liens.length]?.focus() }
    else if (e.key === 'Escape') { fermer(); document.querySelector<HTMLElement>(`#bouton-menu-${id}`)?.focus() }
  }
  /** La touche Tab sort du menu : on le ferme */
  function sortieFocus(e: FocusEvent) {
    const vers = e.relatedTarget as HTMLElement | null
    if (!vers?.closest('[data-nav-menu]')) fermer()
  }

  // Clic n'importe où ailleurs sur la page : ferme le dropdown
  function clicDehors(e: PointerEvent) {
    if (!(e.target as HTMLElement | null)?.closest('[data-nav-menu]')) fermer()
  }
  // ── Petit génie sous l'entrée active : il glisse d'une entrée à l'autre (ex. Docs → Playground) ──
  /** La balise <nav> de l'ordinateur (ref="navRef" dans AppTopbar.vue) */
  const navRef = ref<HTMLElement | null>(null)
  const indicateur = reactive({
    x: 0,            // centre de l'entrée active, en px depuis le bord gauche de la navbar
    visible: false,  // aucune entrée active (accueil) : génie caché
    saut: 0,         // augmente à chaque déplacement : relance l'animation de saut
    pret: false      // la première position se fait sans glissement (sinon il arriverait depuis la gauche)
  })
  function placerIndicateur() {
    const nav = navRef.value
    const actif = nav?.querySelector<HTMLElement>('[data-actif="true"]')
    if (!nav || !actif || !actif.offsetWidth) { indicateur.visible = false; return }
    const x = Math.round(actif.getBoundingClientRect().left - nav.getBoundingClientRect().left + actif.offsetWidth / 2)
    if (indicateur.visible && indicateur.pret && x !== indicateur.x) indicateur.saut++
    indicateur.x = x
    indicateur.visible = true
    if (!indicateur.pret) requestAnimationFrame(() => requestAnimationFrame(() => { indicateur.pret = true }))
  }

  onMounted(() => {
    document.addEventListener('pointerdown', clicDehors)
    window.addEventListener('resize', placerIndicateur)
    nextTick(placerIndicateur)
    document.fonts?.ready.then(placerIndicateur)   // les polices changent la largeur des entrées
  })
  onBeforeUnmount(() => {
    document.removeEventListener('pointerdown', clicDehors)
    window.removeEventListener('resize', placerIndicateur)
    annulerFermeture()
  })

  // Changement de page : tout se ferme, le génie va sur la nouvelle entrée active
  watch(() => route.fullPath, () => { open.value = false; fermer() })
  watch(menus, () => nextTick(placerIndicateur), { deep: true })

  return {
    menus, navRef, indicateur, ouvert, basculer, survoler, quitter, annulerFermeture, fermer, clavierBouton, clavierPanneau, sortieFocus,
    theme, apply, langue, langues, open
  }
}
