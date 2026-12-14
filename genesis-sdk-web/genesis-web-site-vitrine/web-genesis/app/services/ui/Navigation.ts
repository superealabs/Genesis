import { NavbarService, type Navbar } from '~/services/Navbar'
import { useLangue } from './Langue'

export const PLAYGROUND_NAV: Navbar = {
  id: -1, nom: 'Playground', ordre: 2,
  contents: [{ id: -1, nom: 'Générer un projet', route: '/playground', ordre: 1, navbaridTNavbar: { id: -1 },
    files: { contents: [
      { langue: 'FR', file: '', nom: 'Générer un projet', navbar: 'Tester' },
      { langue: 'EN', file: '', nom: 'Generate a project', navbar: 'Playground' }
    ] } }]
}


export function useNavigation() {
  const { data } = useAsyncData<Navbar[]>('navbar-content',
    () => NavbarService.GetNavbarWithAllContent().catch(() => []), { default: () => [] })
  const { chemin } = useLangue()

  const navbars = computed(() => {
   
    const fromDb = (data.value ?? []).filter(n =>
      n.nom.toLowerCase() !== 'playground' && !n.contents?.some(c => c.route === '/playground'))
    const list = [...fromDb]
    list.splice(Math.min(1, list.length), 0, PLAYGROUND_NAV)   
    return list
  })
  const current = computed(() =>
    navbars.value.find(n => n.contents?.some(c => chemin.value === c.route || chemin.value.startsWith(c.route + '/'))))

  function href(n: Navbar) {
    return n.contents?.[0]?.route || '/'
  }
  return { navbars, current, href }
}