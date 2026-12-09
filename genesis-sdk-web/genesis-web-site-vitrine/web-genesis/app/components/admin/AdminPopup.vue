<script setup lang="ts">
// Popup après chaque action, et confirmation avant une suppression
import { useAdmin } from '~/services/ui/AdminContext'

const { popup, popupEnCours, validerPopup, fermerPopup } = useAdmin()
</script>

<template>
  <Transition name="popup">
    <div v-if="popup" class="admin-popup" @click.self="fermerPopup" @keydown.esc="fermerPopup">
      <div
        class="admin-popup__box" :class="`admin-popup__box--${popup.genre}`"
        :role="popup.genre === 'error' || popup.genre === 'danger' ? 'alertdialog' : 'dialog'"
        aria-modal="true" aria-labelledby="admin-popup-titre" aria-describedby="admin-popup-texte"
      >
        <span class="admin-popup__icon" aria-hidden="true">
          <svg width="30" height="30" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round">
            <path v-if="popup.genre === 'success'" d="M6 12.5l4 4 8-9" />
            <path v-else-if="popup.genre === 'error'" d="M16 8l-8 8M8 8l8 8" />
            <path v-else-if="popup.genre === 'danger'" d="M4 7h16M9 7V4h6v3M6 7l1 13h10l1-13M10 11v6M14 11v6" />
            <path v-else d="M12 17v-6M12 7h.01" />
          </svg>
        </span>
        <h2 id="admin-popup-titre" class="admin-popup__title">{{ popup.titre }}</h2>
        <p v-if="popup.texte" id="admin-popup-texte" class="admin-popup__text">{{ popup.texte }}</p>
        <div class="admin-popup__actions">
          <template v-if="popup.confirmer">
            <button type="button" class="btn btn-neutral" :disabled="popupEnCours" @click="fermerPopup">Annuler</button>
            <button type="button" class="btn admin-popup__danger" :disabled="popupEnCours" autofocus @click="validerPopup">{{ popup.confirmer }}</button>
          </template>
          <button v-else type="button" class="btn btn-primary" autofocus @click="fermerPopup">OK</button>
        </div>
      </div>
    </div>
  </Transition>
</template>
