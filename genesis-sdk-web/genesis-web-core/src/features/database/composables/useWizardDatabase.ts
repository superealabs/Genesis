// genesis-sdk-web/genesis-web-core/src/features/database/composables/useWizardDatabase.ts
import { ref, computed, watch } from 'vue'; // ✅ Ajout de ref

// Types
import type { DatabaseEngineDto } from '@genesis-labs/shared-types';
import type { SelectionOption } from '@genesis-labs/web-core/core/components/layouts/Popup/SimpleSelectionPopup.vue';

// Composables
import { useDatabase } from './useDatabase';
import { useGeneratorStore } from '../../generator/store/useGenerator.store';

export function useWizardDatabase(onSelect: (engine: DatabaseEngineDto, event?: MouseEvent) => void) {
  const db = useDatabase();
  const generatorStore = useGeneratorStore();

  // ═══ 2. ÉTAT UI LOCAL (Spécifique au Wizard) ═══
  const isFilterOpen = ref(false);
  const detailEngine = ref<DatabaseEngineDto | null>(null);

  // ═══ 3. COMPUTEDS LOCAUX ═══
  const replaceOptions = computed<SelectionOption[]>(() => {
    if (!db.compare?.slots?.value) return [];
    return Object.entries(db.compare.slots.value)
      .filter(([, engine]) => engine !== null)
      .map(([slot, engine]) => ({
        id: slot,
        label: `Slot ${slot}`,
        description: (engine as DatabaseEngineDto).name
      }));
  });

  // ═══ 4. ACTIONS WRAPPERS (Adaptation pour le Stepper) ═══
  async function handleSelectWrapper(engine: DatabaseEngineDto, event?: MouseEvent) {
    try {
      await db.handleSelect(engine, event);
      onSelect(engine, event);
    } catch (error) {
      console.error("[WizardDatabase] Erreur lors de la sélection :", error);
    }
  }

  function handleReplaceSelection(slotId: string | number) {
    if (db.pendingEngine.value) {
      db.handleReplace(slotId, db.pendingEngine.value);
    }
    db.cancelReplace();
  }

  // Actions UI locales
  function openFilter() { isFilterOpen.value = true; }
  function closeFilter() { isFilterOpen.value = false; }
  function closeDetail() { detailEngine.value = null; }
  function handleInfo(engine: DatabaseEngineDto) { detailEngine.value = engine; }

  // ═══ SYNCHRONISATION ═══
  watch(
    () => [
      generatorStore.stepperData.database?.engine,
      db.compareMode.value,
      db.engines.value.length,
    ] as const,
    ([engine, mode]) => {
      if (mode !== 'selection' || !engine) return;

      const matched = db.engines.value.find(e => {
        const n = e.name.toLowerCase().replace(/\s+/g, '');
        const c = engine.toLowerCase().replace(/\s+/g, '');
        return n === c;
      });

      if (matched && matched.id !== db.selectedId.value) {
        db.compare.handleSelect(matched);
      }
    },
    { immediate: true }
  );
  
  // ═══ 5. RETURN (Ordonné) ═══
  return {
    // Données & État (délégués à useDatabase)
    engines: db.engines,
    allEngines: db.allEngines,
    searchQuery: db.searchQuery,
    filters: db.filters,
    selectedId: db.selectedId,
    databaseSlots: db.databaseSlots,
    displayMode: db.displayMode,
    compareMode: db.compareMode,
    showReplacePopup: db.showReplacePopup,
    pendingEngine: db.pendingEngine,
    mouseX: db.mouseX,
    mouseY: db.mouseY,
    isLoading: db.isLoading,
    compare: db.compare,
    comparator: db.comparator,

    // État UI local & Computeds
    isFilterOpen,
    detailEngine,
    replaceOptions,

    // Actions déléguées
    setSearch: db.setSearch,
    setFilters: db.setFilters,
    setDisplayMode: db.setDisplayMode,
    handleModeChange: db.handleModeChange,
    cancelReplace: db.cancelReplace,
    
    // Actions wrappers & locales
    handleSelectWrapper,
    handleReplaceSelection,
    openFilter,
    closeFilter,
    closeDetail,
    handleInfo,
  };
}