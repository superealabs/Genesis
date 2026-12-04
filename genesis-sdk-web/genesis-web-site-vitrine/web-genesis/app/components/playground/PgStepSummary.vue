<script setup lang="ts">
import GenesisButton from '@genesis-labs/web-core/core/components/ui/actions/GenesisButton.vue'
import IconEdit from '@genesis-labs/web-core/core/components/ui/icons/IconEdit.vue'
import illus from '~/assets/illustrations/generation-summary.png'
import okImg from '@genesis-labs/web-core/assets/LOGO/Genesis/genie-happy.svg'
import { usePgStepSummary } from '~/services/ui/PgStepSummary'
const { s, hasFront, hasLayout, isMvc, goTo, reset, download, rows } = usePgStepSummary()
</script>

<template>
  <div>
    <template v-if="s.result">
      <div class="flex flex-col items-center gap-4 rounded-lg bg-bg-light p-8 text-center">
        <img :src="okImg" alt="" class="h-24 w-24">
        <h2 class="font-display text-2xl text-text">Votre projet est prêt</h2>
        <p class="text-sm text-text-muted">{{ s.result.message }}</p>
        <code class="rounded bg-bg-dark px-3 py-2 text-sm text-primary">{{ s.result.destination }}</code>
        <p class="text-xs text-text-muted opacity-70">Tables : {{ [...s.result.tables, ...s.result.views].join(', ') }}</p>
        <div class="flex gap-2">
          <GenesisButton v-if="s.downloadUrl" variant="primary" @click="download">Télécharger à nouveau</GenesisButton>
          <GenesisButton variant="accent" @click="reset">Créer un autre projet</GenesisButton>
        </div>
      </div>
    </template>
    <template v-else>
      <PgStepHeader title="Résumé" description="Vérifiez vos choix avant de générer le projet." :illustration="illus" />
      <dl class="divide-y divide-bg-neutral-genesis overflow-hidden rounded-lg border border-bg-neutral-genesis">
        <div v-for="r in rows" :key="r.label" class="flex items-center gap-4 p-3">
          <dt class="w-40 shrink-0 text-xs font-semibold uppercase tracking-wide text-text-muted opacity-70">{{ r.label }}</dt>
          <dd class="min-w-0 flex-1 break-words text-sm">{{ r.value || '—' }}</dd>
          <button type="button" class="rounded p-1 hover:bg-bg-light" title="Modifier" @click="goTo(r.step)">
            <IconEdit color="var(--color-text-muted)" />
          </button>
        </div>
      </dl>
    </template>
  </div>
</template>
