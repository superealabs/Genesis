// Page dont le texte est dans un fichier HTML : t_content.files (un fichier par langue) → public/upload/navbar/<LANGUE>/...
// L'accueil n'a pas de ligne dans t_content : son fichier est /upload/navbar/<LANGUE>/accueil.html
import { ContentService } from '~/services/Content'
import type { Navbar } from '~/services/Navbar'
import { useLangue } from './Langue'

export async function useCmsPage(props: { route: string }) {
  const { langue } = useLangue()
  const requete = useAsyncData(`page:${props.route}`, async () => {
    if (props.route === '/') {
      return { title: 'Accueil', crumb: '', layout: 'full', html: await ContentService.ReadHome(langue.value) }
    }
    const content = await ContentService.GetByRoute(props.route)
    if (!content) return null
    const exact = ContentService.GetFileExact(content, langue.value)
    const fichier = exact ?? ContentService.GetFile(content, langue.value)
    const html = fichier ? await ContentService.ReadFile(fichier).catch(() => '') : ''
    return { title: content.nom, crumb: `${(content.navbaridTNavbar as Navbar)?.nom ?? ''} / ${content.nom}`, layout: 'docs', html }
  }, { watch: [langue] })
  const { data: page, error } = requete
  useHead({ title: () => page.value?.layout === 'full' ? 'Genesis · Votre base de données devient une application' : `${page.value?.title} · Genesis` })
  await requete
  if (error.value || !page.value) {
    throw createError({ statusCode: error.value ? 502 : 404, statusMessage: error.value?.message || `Page introuvable : ${props.route}`, fatal: true })
  }
  return { page }
}
