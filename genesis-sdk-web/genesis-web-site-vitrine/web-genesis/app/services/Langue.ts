// Table t_langue (Siteback : /tlangues)
//   code    : FR, EN… : utilisé partout (adresse /fr/…, t_content.files.langue, t_navbar.noms, dossiers upload/navbar/FR)
//   nom     : nom affiché dans le sélecteur de langue (Français, English…)
//   drapeau : chemin de l'image du drapeau (/assets/img/drapeaux/fr.svg, ou une image envoyée depuis le BackOffice)
import { siteback } from './http'

export interface Langue { id?: number; code: string; nom?: string | null; drapeau?: string | null }

/** Langue des fichiers d'origine : utilisée quand une page n'existe pas dans la langue choisie */
export const LANGUE_PAR_DEFAUT = 'FR'

/** Utilisée seulement si Siteback ne répond pas */
export const LANGUE_DE_SECOURS: Langue = { code: LANGUE_PAR_DEFAUT, nom: 'Français', drapeau: '/assets/img/drapeaux/fr.svg' }

export const LangueService = {
  getAll: () => siteback.list<Langue>('tlangues', 'id,asc'),
  set: (l: Langue) => siteback.save<Langue>('tlangues', {
    id: l.id, code: l.code.trim().toUpperCase(), nom: l.nom?.trim() || null, drapeau: l.drapeau?.trim() || null
  }),
  GetLangueById: (id: number) => siteback.get<Langue>('tlangues', id),
  Delete: (id: number) => siteback.remove('tlangues', id)
}
