// Clé de connexion admin, gardée dans l'onglet (sessionStorage) : envoyée dans « Authorization: Bearer <clé> »
// à chaque écriture. Le backend (Siteback) vérifie en base que la connexion a été confirmée par email.
const KEY = 'genesis-admin-cle'
const UNLOCK = 'genesis-admin-ouvert'

export const AdminSession = {
  getCle(): string | null {
    if (!import.meta.client) return null
    try { return sessionStorage.getItem(KEY) } catch { return null }
  },
  setCle(cle: string | null) {
    if (!import.meta.client) return
    try { cle ? sessionStorage.setItem(KEY, cle) : sessionStorage.removeItem(KEY) } catch { /* stockage indisponible */ }
  },
  /** En-têtes à ajouter aux requêtes (vide si pas connecté) */
  headers(): Record<string, string> {
    const cle = AdminSession.getCle()
    return cle ? { Authorization: `Bearer ${cle}` } : {}
  },
  /** Le bon raccourci clavier a été tapé dans cet onglet */
  isUnlocked(): boolean {
    if (!import.meta.client) return false
    try { return sessionStorage.getItem(UNLOCK) === '1' } catch { return false }
  },
  setUnlocked(on: boolean) {
    if (!import.meta.client) return
    try { on ? sessionStorage.setItem(UNLOCK, '1') : sessionStorage.removeItem(UNLOCK) } catch { /* rien */ }
  }
}
