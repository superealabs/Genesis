// Proxy /genesis-api/** -> genesis-api (NUXT_GENESIS_API_INTERNAL).
// Sur Render, le site et genesis-api ont deux adresses différentes : le navigateur bloque
// les appels directs (CORS). On passe donc par le serveur Nuxt, comme Nginx le fait sur le VPS.
// Avec Nginx (Docker / VPS), /genesis-api est servi par Nginx et cette route n'est jamais appelée.
export default defineEventHandler((event) => {
  const base = String(
    useRuntimeConfig().genesisApiInternal || process.env.NUXT_GENESIS_API_INTERNAL || ''
  ).replace(/\/+$/, '')
  if (!base) {
    throw createError({ statusCode: 502, statusMessage: 'NUXT_GENESIS_API_INTERNAL non défini' })
  }
  const path = event.context.params?.path ?? ''
  const query = getRequestURL(event).search
  return proxyRequest(event, `${base}/${path}${query}`)
})
