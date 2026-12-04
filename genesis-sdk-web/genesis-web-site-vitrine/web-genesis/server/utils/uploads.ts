// Fichiers envoyés : public/upload/<dossier>/<fichier>, exposés sur /upload/<dossier>/<fichier>
// Les pages HTML sont rangées par langue : public/upload/navbar/<LANGUE>/<fichier>.html
export const UPLOAD_FOLDERS = ['images', 'icon', 'navbar']

/** Code de langue accepté dans un chemin (FR, EN, MLG...) */
export function safeLangue(langue: unknown) {
  const l = String(langue || 'FR').toUpperCase()
  if (!/^[A-Z]{2,5}$/.test(l)) throw createError({ statusCode: 400, statusMessage: `Langue invalide : ${langue}` })
  return l
}

/**
 * "/upload/navbar/FR/docs-guide.html" → clé de stockage "navbar:FR:docs-guide.html"
 * "/upload/images/photo.png"          → "images:photo.png"
 * Refuse tout chemin hors de public/upload.
 */
export function uploadKey(path: string) {
  const m = /^\/upload\/(images|icon)\/([^/\\]+)$/.exec(path || '')
    || /^\/upload\/(navbar)\/([A-Z]{2,5}\/[^/\\]+)$/.exec(path || '')
  if (!m || m[2]!.includes('..')) {
    throw createError({ statusCode: 400, statusMessage: `Chemin de fichier invalide : ${path}` })
  }
  const name = m[2]!.split('/').pop()!
  return { key: `${m[1]}:${m[2]!.replace('/', ':')}`, folder: m[1]!, name }
}

export function safeName(name: string) {
  return name.normalize('NFD').replace(/[̀-ͯ]/g, '').replace(/[^\w.\-]+/g, '-').replace(/^-+|-+$/g, '').toLowerCase()
}
