import { usePlayground } from "./Playground"


export function usePgStepProject() {
  const { s } = usePlayground()
  const picker = ref(false)
  // En ligne, seul le téléchargement .zip est proposé (NUXT_PUBLIC_ALLOW_LOCAL_FOLDERS=false)
  const allowFolders = useRuntimeConfig().public.allowLocalFolders !== false
  if (!allowFolders) s.value.output = 'zip'
  const opt = (l: string[]) => l.map(v => ({ label: v, value: v }))
  const security = computed(() => [{ label: 'Aucune', value: '' }, ...opt(s.value.options.securityTypes)])

  function choisirDossier(p: string) {
    s.value.project.projectLocation = p
    picker.value = false
  }

  return { s, picker, allowFolders, security, choisirDossier, opt }
}
