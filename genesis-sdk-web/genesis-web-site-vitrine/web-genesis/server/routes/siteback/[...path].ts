// Proxy /siteback/** -> Siteback (NUXT_SITEBACK_INTERNAL).
// Sur Render, le site et Siteback ont deux adresses différentes : le navigateur bloquerait
// les appels directs (CORS). On passe donc par le serveur Nuxt, comme Nginx le fait sur le VPS.
// Avec Nginx (Docker / VPS), /siteback est servi par Nginx et cette route n'est jamais appelée.
export default defineEventHandler((event) => {
  const base = String(
    useRuntimeConfig().sitebackInternal || process.env.NUXT_SITEBACK_INTERNAL || ''
  ).replace(/\/+$/, '')
  if (!base) {
    throw createError({ statusCode: 502, statusMessage: 'NUXT_SITEBACK_INTERNAL non défini' })
  }
  // Appel de serveur à serveur : on retire Origin et Referer, sinon Spring refuse les POST
  // venant d'une autre adresse (HTTP 403 « Invalid CORS request »).
  for (const h of ['origin', 'referer']) {
    delete event.node.req.headers[h]
    event.headers?.delete?.(h) // h3 garde aussi une copie des en-têtes
  }
  const path = event.context.params?.path ?? ''
  const query = getRequestURL(event).search
  return proxyRequest(event, `${base}/${path}${query}`)
})