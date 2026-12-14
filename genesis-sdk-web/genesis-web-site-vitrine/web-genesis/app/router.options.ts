// Adresses avec la langue devant : /fr/docs/quick-start, /en/docs/quick-start, /fr/playground…
// Chaque page existe deux fois : avec le préfixe de langue (/:lang) et sans. Les adresses sans langue
// sont redirigées vers /fr/… ou /en/… par middleware/langue.global.ts. L'administration reste sur /admin.
import type { RouterConfig } from '@nuxt/schema'

export default <RouterConfig>{
  routes: (routes) => [
    ...routes
      .filter(r => r.path !== '/admin')
      .map(r => ({
        ...r,
        name: r.name ? `langue-${String(r.name)}` : undefined,
        path: `/:lang([a-z]{2,3})${r.path === '/' ? '' : r.path}`
      })),
    ...routes
  ]
}
