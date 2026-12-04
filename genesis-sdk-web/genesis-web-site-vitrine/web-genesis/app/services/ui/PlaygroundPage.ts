// Page Playground : génération d'un projet SANS base de données (mode script de genesis-api).
import { usePlayground, STEPS } from './Playground'
import { useTheme } from './Theme'

export function usePlaygroundPage() {
  useHead({ title: 'Playground · Genesis' })
  const { theme } = useTheme()
  // Variables du thème genesis-vsc : body.theme-genesis.genesis-dark / genesis-light
  useHead({ bodyAttrs: { class: computed(() => `theme-genesis genesis-${theme.value}`) } })

  const { s, next, previous, goTo, reset } = usePlayground()
  const open = ref(false)
  const visited = computed(() => new Set(s.value.visited))

  async function start() {
    open.value = true
    await goTo(s.value.step)
  }
  function close() {
    open.value = false
    if (s.value.result) reset()
  }
  return { STEPS, s, next, previous, goTo, reset, open, visited, start, close }
}
