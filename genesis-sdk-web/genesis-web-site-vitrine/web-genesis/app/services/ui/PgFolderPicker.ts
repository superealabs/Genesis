// Sélecteur de dossier (même rôle que la boîte « Choisir un dossier » de VS Code / IntelliJ)
import { FolderService, type FolderList } from '~/services/Folder'

export function usePgFolderPicker(props: { start?: string }) {
  const list = ref<FolderList | null>(null)
  const error = ref('')
  const newName = ref('')
  const creating = ref(false)

  async function open(path?: string) {
    error.value = ''
    try { list.value = await FolderService.List(path) }
    catch (e: any) { error.value = e?.data?.statusMessage || e?.message || 'Erreur' }
  }
  async function create() {
    if (!list.value || !newName.value.trim()) return
    try {
      list.value = await FolderService.Create(list.value.path, newName.value)
      newName.value = ''; creating.value = false
    } catch (e: any) { error.value = e?.data?.statusMessage || e?.message || 'Erreur' }
  }
  onMounted(() => open(props.start).then(() => { if (error.value && props.start) open() }))

  return { list, error, newName, creating, open, create }
}
