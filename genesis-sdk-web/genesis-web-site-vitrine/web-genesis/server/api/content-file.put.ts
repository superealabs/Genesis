export default defineEventHandler(async event => {
  const admin = await requireAdmin(event)
  const { name, html, langue, path } = await readBody<{ name: string; html: string; langue?: string; path?: string | null }>(event)
  const l = safeLangue(langue)
  let key: string, file: string
  if (path && path.startsWith(`/upload/navbar/${l}/`)) {
    const k = uploadKey(path); key = k.key; file = k.name
  } else {
    file = `${safeName(name || 'page') || 'page'}.html`
    key = `navbar:${l}:${file}`
  }
  await useStorage('uploads').setItemRaw(key, Buffer.from(html ?? '', 'utf-8'))
  const saved = `/upload/navbar/${l}/${file}`
  await traceFichier(admin.authorization, `Page HTML enregistrée : ${saved}`)
  return { path: saved }
})
