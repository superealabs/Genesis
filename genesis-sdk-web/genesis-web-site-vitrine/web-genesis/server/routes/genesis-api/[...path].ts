// Proxy /genesis-api/** -> genesis-api (NUXT_GENESIS_API_INTERNAL).
// Sur Render, le site et genesis-api ont deux adresses différentes : le navigateur bloquerait
// les appels directs (CORS). On passe donc par le serveur Nuxt, comme Nginx le fait sur le VPS.
// Avec Nginx (Docker / VPS), /genesis-api est servi par Nginx et cette route n'est jamais appelée.
export default defineEventHandler((event) => {
  const base = String(
    useRuntimeConfig().genesisApiInternal || process.env.NUXT_GENESIS_API_INTERNAL || ''
  ).replace(/\/+$/, '')
  if (!base) {
    throw createError({ statusCode: 502, statusMessage: 'NUXT_GENESIS_API_INTERNAL non défini' })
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