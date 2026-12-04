// Accès à l'administration : pas de lien. Le raccourci clavier (t_acces_admin) est vérifié par le backend.
import { AdminService } from '~/services/Admin'

export default defineNuxtPlugin(() => {
  AdminService.ecouterClavier()
})
