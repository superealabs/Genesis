// Étape « Form configuration » — même étape que FormConfigurationWizardStep du plugin IntelliJ
import { usePlayground } from "./Playground"
import type { FormColumn } from '~/services/FormConfig'
import type { FormColumnState } from './Playground'

export function usePgStepForms() {
  const { s, hasLayout } = usePlayground()
  const search = ref('')

  // Libellés des composants (form-field-configuration.json)
  const LABELS: Record<string, string> = {
    number: 'Nombre', range: 'Curseur (range)', quantity: 'Quantité', currency: 'Montant (devise)', map: 'Carte (latitude / longitude)',
    text: 'Texte', textarea: 'Zone de texte', ckeditor: 'Éditeur riche (CKEditor)', email: 'E-mail', phone: 'Téléphone',
    password: 'Mot de passe', color: 'Couleur', file: 'Fichier', 'json-editor': 'Éditeur JSON'
  }
  const label = (c: string) => LABELS[c] ?? c

  const tables = computed(() => s.value.formTables.filter(t => t.table.toLowerCase().includes(search.value.trim().toLowerCase())))
  const table = computed(() => s.value.formTables.find(t => t.table === s.value.formTable) ?? null)

  function state(col: FormColumn): FormColumnState {
    const conf = (s.value.formConfig[s.value.formTable] ??= {})
    return (conf[col.column] ??= { component: '', values: {} })
  }
  function setComponent(col: FormColumn, component: string) {
    const st = state(col)
    st.component = component
    st.values = {}
    st.role = component === 'map' ? (/lon|lng/i.test(col.column) ? 'longitude' : 'latitude') : undefined
  }
  /** Paramètres à afficher (pour map, une seule coordonnée : l'autre est la colonne elle-même) */
  function fields(st: FormColumnState) {
    const all = s.value.formCatalog?.components[st.component] ?? []
    if (st.component !== 'map') return all
    const other = st.role === 'latitude' ? 'longitude' : 'latitude'
    return all.filter(f => f.name === other || (f.name !== 'latitude' && f.name !== 'longitude'))
  }
  function toggle(st: FormColumnState, name: string, option: string) {
    const list = Array.isArray(st.values[name]) ? [...(st.values[name] as string[])] : []
    const i = list.indexOf(option)
    if (i >= 0) list.splice(i, 1)
    else list.push(option)
    st.values[name] = list
  }
  /** Colonne utilisée comme coordonnée par une carte d'une autre colonne (le plugin la masque) */
  function usedBy(col: FormColumn) {
    const conf = s.value.formConfig[s.value.formTable] ?? {}
    for (const [other, st] of Object.entries(conf)) {
      if (other === col.column || st.component !== 'map') continue
      if (st.values.latitude === col.column || st.values.longitude === col.column) return other
    }
    return ''
  }
  const configuredCount = (t: string) => Object.values(s.value.formConfig[t] ?? {}).filter(c => c.component).length

  const toOptions = (list: string[] = []) => list.map(o => ({ label: o, value: o }))
  const componentOptions = (col: FormColumn) => [{ label: 'Par défaut', value: '' }, ...col.components.map(c => ({ label: label(c), value: c }))]

  return { componentOptions, toOptions, s, hasLayout, search, label, tables, table, state, setComponent, fields, toggle, usedBy, configuredCount }
}
