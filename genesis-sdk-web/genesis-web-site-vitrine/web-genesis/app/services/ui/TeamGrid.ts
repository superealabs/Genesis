// Équipe : Equipe.js › Getall() (Siteback : /tequipes)
import { EquipeService } from '~/services/Equipe'

export async function useTeamGrid() {
  const requete = useAsyncData('equipe', () => EquipeService.Getall(), { default: () => [] })
  const initials = (m: { nom: string; prenom?: string }) => `${m.nom?.[0] ?? ''}${m.prenom?.[0] ?? ''}`.toUpperCase()
  const { data } = requete
  await requete     // toujours en dernier : après un await, le contexte Nuxt n'est plus disponible
  return { data, initials }
}
