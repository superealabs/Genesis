// genesis-sdk-web/genesis-web-core/src/features/database/composables/useDatabase.ts
import { inject, computed } from 'vue';
import { storeToRefs } from 'pinia';

// Types
import type { DatabaseConfig, DatabaseEngineDto } from '@genesis-labs/shared-types';
import type { DatabaseFilterState } from '../store/useDatabase.store'; //  AJOUT

// Services & Stores
import { DATABASE_SERVICE_KEY, type IDatabaseService } from '../types/database.service.interface';
import { useDatabaseStore } from '../store/useDatabase.store';

// Composables
import { useCompareSlotsWithPopup } from '@genesis-labs/web-core/core/composables/ux/useCompareSlotsWithPopup';
import { useComparator } from '@genesis-labs/web-core/core/composables/ux/useComparator';

// Components
import DatabaseDetails from '../components/DatabaseDetails.vue';

/**
 * Composable métier pour la gestion des bases de données.
 */
export function useDatabase() {
  // ==========================================================================
  // 1. INJECTION & STORE
  // ==========================================================================
  const service = inject(DATABASE_SERVICE_KEY);
  if (!service) {
    throw new Error('[useDatabase] IDatabaseService non fourni. Vérifiez le provide() dans le composant parent ou main.ts');
  }
  
  const svc = service as IDatabaseService;
  const store = useDatabaseStore();

  // ==========================================================================
  // 2. ÉTAT RÉACTIF (Depuis le store)
  // ==========================================================================
  const {
    availableEngines, 
    filteredEngines,     //  AJOUT : La liste filtrée pour l'UI
    searchQuery,         //  AJOUT
    filters,             //  AJOUT
    isLoading,
    connectionTestResult,
    hasEngines,
    isConnectionSuccessful,
    displayMode
  } = storeToRefs(store);

  // ==========================================================================
  // 3. ÉTAT LOCAL & LOGIQUE DE COMPARAISON
  // ==========================================================================
  const compare = useCompareSlotsWithPopup<DatabaseEngineDto>({
    slots: ['A', 'B', 'C', 'D'],
    getId: (db) => db.id
  });

  const { mode: compareMode, slots: compareSlots, selectedItem } = compare;

  const currentSelectedId = computed(() => {
    return compareMode.value === 'selection' ? selectedItem.value?.id : undefined;
  });

  const databaseSlotsMap = computed(() => {
    if (compareMode.value !== 'compare') return new Map<number, string>();
    const map = new Map<number, string>();
    for (const [slot, db] of Object.entries(compareSlots.value)) {
      if (db) map.set(db.id, slot);
    }
    return map;
  });

  //  IMPORTANT : Le comparateur utilise 'availableEngines' (TOUTE la liste)
  // et non 'filteredEngines', pour que l'utilisateur puisse chercher n'importe 
  // quel moteur dans le sélecteur du comparateur, même s'il est filtré dans la vue principale.
  const comparator = useComparator<DatabaseEngineDto>({
    compare,
    items: availableEngines, 
    getId: (db) => db.id,
    getLabel: (db) => db.name,
    component: DatabaseDetails,
    propName: 'engine'
  });

  // ==========================================================================
  // 4. ACTIONS MÉTIER
  // ==========================================================================

  async function fetchAvailableEngines() {
    store.setLoading(true);
    try {
      const data = await svc.fetchDatabaseEngines();
      store.setAvailableEngines(data);
    } catch (error) {
      console.error('[useDatabase] Erreur lors du chargement des moteurs:', error);
    } finally {
      store.setLoading(false);
    }
  }

  async function testConnection(config: DatabaseConfig) {
    store.setLoading(true);
    try {
      const result = await svc.testDatabaseConnection(config);
      store.setConnectionTestResult(result);
      return result;
    } catch (error) {
      console.error('[useDatabase] Erreur lors du test de connexion:', error);
      const errorResult = { 
        success: false, 
        message: error instanceof Error ? error.message : 'Une erreur inconnue est survenue.' 
      };
      store.setConnectionTestResult(errorResult);
      return errorResult;
    } finally {
      store.setLoading(false);
    }
  }

  //  AJOUT : Actions de filtrage (Proxies vers le store)
  function setSearch(query: string) { 
    store.setSearch(query); 
  }
  
  function setFilters(newFilters: DatabaseFilterState) { 
    store.setFilters(newFilters); 
  }

  function handleSelect(engine: DatabaseEngineDto, event?: MouseEvent) {
    const result = compare.handleSelect(engine, event); 
    return { action: result.action, event, engine };
  }

  function handleReplace(slotId: string | number, engine: DatabaseEngineDto) {
    compare.replaceSlot(slotId, engine);
  }

  function handleModeChange(newMode: 'selection' | 'compare') {
    compare.switchMode(newMode);
  }

  // ==========================================================================
  // 5. RETOUR FINAL (Ordonné par domaine, aligné avec useFrameworks)
  // ==========================================================================
  return {
    // Données
    engines: filteredEngines,    //  L'UI utilise la liste filtrée
    allEngines: availableEngines, //  Le comparateur utilise la liste complète
    
    // État UI & Recherche
    displayMode,
    isLoading,
    searchQuery,                 //  AJOUT
    filters,                     //  AJOUT
    
    // État de connexion
    connectionTestResult,
    hasEngines,
    isConnectionSuccessful,
    
    // Comparaison & Popup
    selectedId: currentSelectedId,
    databaseSlots: databaseSlotsMap,
    compareMode,
    compare,
    comparator,
    showReplacePopup: compare.showReplacePopup,
    pendingEngine: compare.pendingItem,
    mouseX: compare.mouseX,
    mouseY: compare.mouseY,
    
    // Actions
    fetchAvailableEngines,
    testConnection,
    setSearch,                   //  AJOUT
    setFilters,                  //  AJOUT
    setDisplayMode: store.setDisplayMode,
    handleModeChange,
    handleSelect,
    handleReplace,
    reset: store.reset,
    cancelReplace: compare.cancelReplace,
    triggerReplace: compare.triggerReplace
  };
}