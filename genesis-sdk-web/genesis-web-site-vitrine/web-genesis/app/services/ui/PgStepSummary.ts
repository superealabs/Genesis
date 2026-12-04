import { usePlayground } from "./Playground"


export function usePgStepSummary() {
  const { s, hasFront, hasLayout, isMvc, goTo, reset, download, formConfigPayload } = usePlayground()
  const formSummary = computed(() => {
    const conf = formConfigPayload()
    const parts = Object.entries(conf).flatMap(([t, cols]) => Object.entries(cols).map(([c, v]) => `${t}.${c} → ${v.component}`))
    return parts.length ? parts.join(', ') : 'rendu par défaut'
  })
  const rows = computed(() => [
    { label: 'Backend', value: s.value.framework?.name, step: 1 },
    { label: 'Projet', value: `${s.value.project.projectName} · port ${s.value.project.projectPort} · ${s.value.project.buildTool} · ${s.value.project.languageVersion}`, step: 2 },
    { label: 'Destination', value: s.value.output === 'zip' ? `Téléchargement de ${s.value.project.projectName}.zip` : s.value.project.projectLocation, step: 2 },
    { label: 'Base de données', value: `${s.value.database?.name} (script, sans connexion)`, step: 3 },
    { label: 'Tables', value: [...s.value.selectedTables, ...s.value.selectedViews].join(', '), step: 4 },
    { label: 'Composants', value: s.value.components.join(', '), step: 4 },
    { label: 'Relations', value: s.value.relations.length ? s.value.relations.map(r => `${r.parentTable} → ${r.childTable}${r.hasForm ? ' (formulaire)' : ''}`).join(', ') : 'aucune', step: 5 },
    { label: 'Frontend', value: isMvc.value ? 'Vues intégrées (MVC)' : hasFront.value ? `${s.value.frontend?.name} · port ${s.value.frontPort}` : 'Sans frontend', step: 6 },
    ...(hasLayout.value ? [{
      label: 'Layout',
      value: [
        s.value.layout.navbarType === 'top' ? 'Barre supérieure' : 'Barre latérale',
        `couleurs ${s.value.layout.primaryColor} / ${s.value.layout.secondaryColor}`,
        `langues ${s.value.layout.selectedInterfaceLanguages.map(c => c.toUpperCase()).join(', ')}`,
        s.value.logoFile ? `logo ${s.value.logoFile.name}` : '',
        s.value.faviconFile ? `favicon ${s.value.faviconFile.name}` : ''
      ].filter(Boolean).join(' · '),
      step: 6
    }, { label: 'Formulaires', value: formSummary.value, step: 7 }] : [])
  ])

  return { s, hasFront, hasLayout, isMvc, goTo, reset, download, rows }
}
