// Table t_langue (Siteback : /tlangues) — langue.js : getAll, set, GetLangueById
import { siteback } from './http'

export interface Langue { id?: number; nom: string }

/** Langue des fichiers d'origine : utilisée quand une page n'existe pas dans la langue choisie */
export const LANGUE_PAR_DEFAUT = 'FR'

export const LangueService = {
  getAll: () => siteback.list<Langue>('tlangues', 'id,asc'),
  set: (l: Langue) => siteback.save<Langue>('tlangues', { id: l.id, nom: l.nom.trim().toUpperCase() }),
  GetLangueById: (id: number) => siteback.get<Langue>('tlangues', id),
  Delete: (id: number) => siteback.remove('tlangues', id)
}
