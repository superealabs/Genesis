// Une seule instance de useAdminPage() pour toute la page /admin.
// pages/admin.vue l'appelle une fois (provideAdminPage) ; chaque composant de components/admin/ la récupère avec useAdmin().
// Sans ça, chaque composant qui appellerait useAdminPage() aurait son propre état (email, form, onglet…) et rien ne serait partagé.
import type { InjectionKey } from 'vue'
import { useAdminPage } from './AdminPage'

export type AdminPage = ReturnType<typeof useAdminPage>

const ADMIN_PAGE: InjectionKey<AdminPage> = Symbol('admin-page')

/** À appeler une seule fois, dans pages/admin.vue */
export function provideAdminPage(): AdminPage {
  const admin = useAdminPage()
  provide(ADMIN_PAGE, admin)
  return admin
}

/** Dans un composant de components/admin/ : renvoie l'état partagé de la page */
export function useAdmin(): AdminPage {
  const admin = inject(ADMIN_PAGE)
  if (!admin) throw new Error('useAdmin() doit être utilisé dans un composant de pages/admin.vue')
  return admin
}
