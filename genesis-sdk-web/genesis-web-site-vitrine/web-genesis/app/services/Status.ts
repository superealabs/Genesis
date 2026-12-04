// Table t_status (Siteback : /tstatus, lecture seule) — Status.js : getAll
import { siteback } from './http'

export interface Status { id: number; nom: string }

/** Statuts des modifications (filtres de l'historique) */
export const STATUTS_MODIF = ['AJOUT', 'MODIFICATION', 'SUPPRESSION']

export const StatusService = {
  getAll: () => siteback.call<Status[]>('/tstatus')
}
