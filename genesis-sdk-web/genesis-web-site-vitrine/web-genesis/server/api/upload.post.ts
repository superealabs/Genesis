// POST /api/upload?folder=images|icon|navbar[&langue=FR&name=docs-guide]  (multipart, champ « file », admin connecté uniquement)
// → images / icon : public/upload/<folder>/<horodatage>-<fichier>
// → navbar        : public/upload/navbar/<LANGUE>/<name>.html   (upload/navbar/{langue}/{contentNom})
// Le chemin renvoyé est celui à enregistrer dans Siteback (t_equipe.photo, t_charte_graphique.file, t_content.files).
export default defineEventHandler(async event => {
  const admin = await requireAdmin(event)
  const q = getQuery(event)
  const folder = String(q.folder || 'images')
  if (!UPLOAD_FOLDERS.includes(folder)) throw createError({ statusCode: 400, statusMessage: 'Dossier invalide' })
  const parts = await readMultipartFormData(event)
  const file = parts?.find(p => p.name === 'file' && p.filename)
  if (!file) throw createError({ statusCode: 400, statusMessage: 'Aucun fichier reçu (champ « file »)' })

  let path: string
  if (folder === 'navbar') {
    const langue = safeLangue(q.langue)
    const name = `${safeName(String(q.name || file.filename!.replace(/\.html?$/i, ''))) || 'page'}.html`
    await useStorage('uploads').setItemRaw(`navbar:${langue}:${name}`, file.data)
    path = `/upload/navbar/${langue}/${name}`
  } else {
    const name = `${Date.now()}-${safeName(file.filename!)}`
    await useStorage('uploads').setItemRaw(`${folder}:${name}`, file.data)
    path = `/upload/${folder}/${name}`
  }
  await traceFichier(admin.authorization, `Fichier envoyé : ${path}`)
  return { path }
})
