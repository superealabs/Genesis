import { ContentService, homeFile } from '~/services/Content'
import type { Navbar } from '~/services/Navbar'
import { useLangue } from './Langue'

/**
 * Page publique dans la langue choisie, et seulement dans celle-là :
 * si la page n'a pas de fichier dans cette langue, c'est une 404 (plus de repli sur le français).
 */
export async function useCmsPage(props: { route: string }) {
  const { langue } = useLangue()
  // La clé contient la langue : FR et EN sont deux pages différentes, jamais servies l'une à la place de l'autre
  const requete = useAsyncData(() => `page:${props.route}:${langue.value}`, async () => {
    if (props.route === '/') {
      const html = await ContentService.ReadFile(homeFile(langue.value)).catch(() => null)
      return html == null ? null : { title: 'Accueil', crumb: '', layout: 'full', html }
    }
    const content = await ContentService.GetByRoute(props.route)
    if (!content) return null
    const fichier = ContentService.GetFileExact(content, langue.value)
    if (!fichier) return null
    const html = await ContentService.ReadFile(fichier).catch(() => null)
    if (html == null) return null
    return { title: content.nom, crumb: `${(content.navbaridTNavbar as Navbar)?.nom ?? ''} / ${content.nom}`, layout: 'docs', html }
  })
  const { data: page, error } = requete
  useHead({ title: () => page.value?.layout === 'full' ? 'Genesis · Votre base de données devient une application' : `${page.value?.title} · Genesis` })
  await requete
  if (error.value || !page.value) {
    throw createError({
      statusCode: error.value ? 502 : 404,
      statusMessage: error.value?.message || `Page introuvable en ${langue.value} : ${props.route}`,
      fatal: true
    })
  }
  return { page }
}
