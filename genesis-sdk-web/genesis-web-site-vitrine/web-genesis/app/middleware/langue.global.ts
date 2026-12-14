// La langue est dans l'adresse : /fr/… ou /en/…
//  - adresse avec langue : on la retient (état + cookie « genesis-langue ») ;
//  - adresse sans langue (/docs/quick-start, ancien lien, lien écrit dans une page) :
//    redirection vers la même page dans la langue du visiteur (cookie, sinon FR), ancre (#…) comprise.
import { cookieLangue, etatLangue } from '~/services/ui/Langue'

export default defineNuxtRouteMiddleware((to) => {
  if (to.path === '/admin' || to.path.startsWith('/admin/')) return
  const cookie = cookieLangue()
  const etat = etatLangue(cookie.value)
  const lang = typeof to.params.lang === 'string' ? to.params.lang : ''
  if (lang) {
    const code = lang.toUpperCase()
    if (etat.value !== code) etat.value = code
    if (cookie.value !== code) cookie.value = code
    return
  }
  const reste = to.fullPath.replace(/^\/(?=[?#]|$)/, '')   // « / » seul devient « /fr »
  return navigateTo(`/${etat.value.toLowerCase()}${reste}`, { redirectCode: 302 })
})
