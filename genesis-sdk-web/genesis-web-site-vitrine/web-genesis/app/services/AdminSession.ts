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
  headers(): Record<string, string> {
    const cle = AdminSession.getCle()
    return cle ? { Authorization: `Bearer ${cle}` } : {}
  },
  isUnlocked(): boolean {
    if (!import.meta.client) return false
    try { return sessionStorage.getItem(UNLOCK) === '1' } catch { return false }
  },
  setUnlocked(on: boolean) {
    if (!import.meta.client) return
    try { on ? sessionStorage.setItem(UNLOCK, '1') : sessionStorage.removeItem(UNLOCK) } catch { /* rien */ }
  }
}
