import { siteApi } from './http'

/** Envoie un fichier dans public/upload/<dossier>/ (images, icon) et renvoie son chemin */
export async function uploadFile(file: File, folder: 'images' | 'icon' | 'navbar' = 'images', langue?: string, name?: string) {
  const fd = new FormData()
  fd.append('file', file)
  return (await siteApi<{ path: string }>('/upload', { method: 'POST', body: fd, query: { folder, langue, name } })).path
}
