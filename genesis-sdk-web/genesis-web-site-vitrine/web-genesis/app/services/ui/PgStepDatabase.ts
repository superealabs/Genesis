import { usePlayground } from "./Playground"


export function usePgStepDatabase() {
  const { s, selectDatabase } = usePlayground()

  return { s, selectDatabase }
}
