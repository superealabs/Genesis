import { usePlayground } from "./Playground"


export function usePgStepFrontend() {
  const { s, isMvc, hasLayout, setAsset } = usePlayground()

  // Libellés des types de navbar renvoyés par GET /api/frontend/navbar-types
  const NAVBAR_LABELS: Record<string, string> = { side: 'Barre latérale (Side)', top: 'Barre supérieure (Top)' }
  const navbarOptions = computed(() => s.value.navbarTypes.map(v => ({ label: NAVBAR_LABELS[v] ?? v, value: v })))

  function toggleLanguage(code: string) {
    const list = s.value.layout.selectedInterfaceLanguages
    const i = list.indexOf(code)
    if (i >= 0) list.splice(i, 1)
    else list.push(code)
  }

  function onFile(kind: 'logo' | 'favicon', e: Event) {
    const input = e.target as HTMLInputElement
    setAsset(kind, input.files?.[0] ?? null)
    input.value = ''
  }

  const languesChoisies = computed(() => s.value.layout.selectedInterfaceLanguages.map(c => c.toUpperCase()).join(', ') || '—')

  return { languesChoisies, s, isMvc, hasLayout, setAsset, navbarOptions, toggleLanguage, onFile }
}
