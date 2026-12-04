// Vérifie que la requête vient d'un admin connecté : on demande à Siteback si la clé
// (en-tête « Authorization: Bearer <clé> ») correspond à une connexion confirmée par email.
import type { H3Event } from 'h3'

function sitebackBase() {
  const c = useRuntimeConfig()
  return (c.sitebackInternal as string) || 'http://localhost:9000/siteback'
}

export async function requireAdmin(event: H3Event) {
  const authorization = getHeader(event, 'authorization')
  if (!authorization) throw createError({ statusCode: 401, statusMessage: 'Connexion administrateur requise' })
  try {
    const r = await $fetch<{ data?: { etat?: string; email?: string } }>(`${sitebackBase()}/admin/session`, { headers: { authorization } })
    if (r?.data?.etat === 'CONNECTE') return { email: r.data.email, authorization }
  } catch { /* 401 ou Siteback injoignable */ }
  throw createError({ statusCode: 401, statusMessage: 'Connexion administrateur requise' })
}

/** Ligne dans t_trace_modif_admin pour un fichier envoyé (sans bloquer si l'historique échoue) */
export async function traceFichier(authorization: string, description: string) {
  try {
    await $fetch(`${sitebackBase()}/admin/traces`, {
      method: 'POST', headers: { authorization },
      body: { pageModif: 'fichier', idContentOrEquipe: null, status: 'AJOUT', description }
    })
  } catch { /* l'envoi du fichier reste valable */ }
}
