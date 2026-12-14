// Langue choisie par le visiteur (cookie) et liste des langues (t_langue)
import { LangueService, LANGUE_PAR_DEFAUT, LANGUE_DE_SECOURS, type Langue } from '~/services/Langue'
import { texteFixe, nomPage, nomNavbar, type CleTexte } from '~/utils/traductions'
import type { Content } from '~/services/Content'
import type { Navbar } from '~/services/Navbar'


/** Cookie qui garde la langue choisie (un an) */
export function cookieLangue() {
  return useCookie<string | undefined>('genesis-langue', { maxAge: 60 * 60 * 24 * 365, sameSite: 'lax', path: '/' })
}
/** Langue en cours (FR, EN…), partagée par toute l'application ; mise à jour par middleware/langue.global.ts */
export function etatLangue(initiale?: string) {
  return useState<string>('langue', () => initiale || LANGUE_PAR_DEFAUT)
}

/** Adresse d'une page dans une langue : avecLangue('/docs/guide', 'EN') → /en/docs/guide */
export function avecLangue(chemin: string, langue: string) {
  console.log('avecLangue', chemin, langue)
  const code = (langue).toLowerCase()
  return `/${code}${chemin === '/' ? '' : chemin}`
}

export function useLangue() {
  const cookie = cookieLangue()
  const state = etatLangue(cookie.value)
  const route = useRoute()
  /** Préfixe de langue de l'adresse ouverte (fr, en), vide sur /admin */
  const prefixe = computed(() => typeof route.params.lang === 'string' ? route.params.lang : '')
  /** Adresse ouverte sans la langue : /en/docs/guide → /docs/guide (pour comparer avec t_content.route) */
  const chemin = computed(() => (prefixe.value ? route.path.slice(prefixe.value.length + 1) : route.path) || '/')
  const langue = computed({
    get: () => state.value,
    set: (v: string) => {
      if (prefixe.value) {
        // Même page dans l'autre langue : /fr/docs/guide#x → /en/docs/guide#x (le middleware met à jour l'état)
        navigateTo(avecLangue(chemin.value, v) + route.hash)
      } else {
        state.value = v
        cookie.value = v
      }
    }
  })
  /** Lien vers une page du site dans la langue en cours : lien('/docs/guide') → /fr/docs/guide */
  const lien = (route: string) => avecLangue(route, state.value)
  const { data: langues } = useAsyncData<Langue[]>('langues',
    () => LangueService.getAll().catch(() => [LANGUE_DE_SECOURS]), { default: () => [LANGUE_DE_SECOURS] })
  return { langue, langues, chemin, lien }
}

/** Textes fixes (t) et noms venant de t_content.files (page, rubrique) dans la langue choisie */
export function useTextes() {
  const { langue } = useLangue()
  const t = (cle: CleTexte) => texteFixe(langue.value, cle)
  const page = (c: Content | null | undefined) => nomPage(c, langue.value)
  const rubrique = (n: Navbar | null | undefined) => nomNavbar(n, langue.value)
  return { t, page, rubrique, langue }
}
