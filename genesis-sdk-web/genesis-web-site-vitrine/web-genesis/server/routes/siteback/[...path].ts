// Proxy /siteback/** -> Siteback (NUXT_SITEBACK_INTERNAL).
// Même raison que pour genesis-api : éviter le blocage CORS quand le site et Siteback
// sont sur deux adresses différentes (Render). Avec Nginx, cette route n'est jamais appelée.
export default defineEventHandler((event) => {
  const base = String(
    useRuntimeConfig().sitebackInternal || process.env.NUXT_SITEBACK_INTERNAL || ''
  ).replace(/\/+$/, '')
  if (!base) {
    throw createError({ statusCode: 502, statusMessage: 'NUXT_SITEBACK_INTERNAL non défini' })
  }
  const path = event.context.params?.path ?? ''
  const query = getRequestURL(event).search
  return proxyRequest(event, `${base}/${path}${query}`)
})
