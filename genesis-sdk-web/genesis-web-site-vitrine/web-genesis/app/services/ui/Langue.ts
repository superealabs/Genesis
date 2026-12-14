// Langue choisie par le visiteur (cookie) et liste des langues (t_langue)
import { LangueService, LANGUE_PAR_DEFAUT, type Langue } from '~/services/Langue'
import { texteFixe, nomPage, nomNavbar, type CleTexte } from '~/utils/traductions'
import type { Content } from '~/services/Content'
import type { Navbar } from '~/services/Navbar'

export function useLangue() {
  const cookie = useCookie<string | undefined>('genesis-langue', { maxAge: 60 * 60 * 24 * 365, sameSite: 'lax', path: '/' })
  const state = useState<string>('langue', () => cookie.value || LANGUE_PAR_DEFAUT)
  const langue = computed({
    get: () => state.value,
    set: (v: string) => { state.value = v; cookie.value = v }
  })
  const { data: langues } = useAsyncData<Langue[]>('langues',
    () => LangueService.getAll().catch(() => [{ nom: LANGUE_PAR_DEFAUT }]), { default: () => [{ nom: LANGUE_PAR_DEFAUT }] })
  return { langue, langues }
}

/** Textes fixes (t) et noms venant de t_content.files (page, rubrique) dans la langue choisie */
export function useTextes() {
  const { langue } = useLangue()
  const t = (cle: CleTexte) => texteFixe(langue.value, cle)
  const page = (c: Content | null | undefined) => nomPage(c, langue.value)
  const rubrique = (n: Navbar | null | undefined) => nomNavbar(n, langue.value)
  return { t, page, rubrique, langue }
}
