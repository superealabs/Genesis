<script setup lang="ts">
// Connexion : carte en deux panneaux, couleurs et composants du design system (site.css)
import { useAdmin } from '~/services/ui/AdminContext'

const {
  vue, illustration, chargement, toggleTheme, themeLabel, themeIcone, alerteAffichee,
  email, mdp, showPw, oeilLabel, oeilIcone, togglePw, code, login, verifierCode, renvoyerCode, annulerAttente
} = useAdmin()
</script>

<template>
  <div class="login">
    <div class="login__card">
      <!-- Panneau gauche : logo, illustration, bienvenue -->
      <aside class="login__side">
        <img src="/assets/img/genesis-logo.png" alt="Genesis" class="login__logo">
        <img :src="illustration.src" alt="" class="login__illus">
        <h2 class="login__side-title">{{ illustration.titre }}</h2>
        <p class="login__side-text">{{ illustration.texte }}</p>
      </aside>

      <!-- Panneau droit : étape 1 (e-mail + mot de passe) puis étape 2 (code reçu par e-mail) -->
      <form class="login__form" novalidate @submit.prevent="vue === 'code' ? verifierCode() : login()">
        <!-- Attente : le Genesis animé du Playground pendant l'envoi ou la vérification du code -->
        <Transition name="popup">
          <div v-if="chargement" class="login__wait" role="status" aria-live="polite">
            <img src="/assets/img/loading-screen.gif" alt="" class="login__wait-gif">
            <p class="login__wait-title">{{ chargement === 'code' ? 'Vérification du code…' : 'Envoi du code par e-mail…' }}</p>
            <p class="login__wait-text">{{ chargement === 'code' ? 'Ouverture de votre session.' : 'Cela ne prend que quelques secondes.' }}</p>
          </div>
        </Transition>
        <button type="button" class="login__theme" :aria-label="themeLabel" :title="themeLabel" @click="toggleTheme">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path :d="themeIcone" /></svg>
        </button>
        <h1 class="login__title">Connexion administrateur</h1>

        <div
          v-if="alerteAffichee" :role="alerteAffichee.genre === 'error' || alerteAffichee.genre === 'warning' ? 'alert' : 'status'"
          class="login__alert" :class="`login__alert--${alerteAffichee.genre}`"
        >
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path :d="alerteAffichee.icon" /></svg>
          <div class="login__alert-text">
            <strong>{{ alerteAffichee.titre }}</strong>
            <span>{{ alerteAffichee.message }}</span>
          </div>
        </div>

        <template v-if="vue === 'login'">
          <div class="field">
            <label for="login-email">E-mail</label>
            <div class="login__input">
              <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4 6h16v12H4zM4 7l8 6 8-6" /></svg>
              <input id="login-email" v-model="email" :disabled="!!chargement" type="email" placeholder="nom@exemple.com" autocomplete="username">
            </div>
          </div>
          <div class="field">
            <label for="login-password">Mot de passe</label>
            <div class="login__input">
              <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><rect x="5" y="11" width="14" height="10" rx="2" /><path d="M8 11V7a4 4 0 0 1 8 0v4" /></svg>
              <input id="login-password" v-model="mdp" :disabled="!!chargement" :type="showPw ? 'text' : 'password'" autocomplete="current-password">
              <button type="button" class="login__eye" :aria-label="oeilLabel" @click="togglePw">
                <svg width="20" height="20" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path :d="oeilIcone" /></svg>
              </button>
            </div>
          </div>
          <button type="submit" class="btn btn-primary btn-lg login__submit" :disabled="!!chargement" :aria-busy="chargement === 'login'">
            {{ chargement === 'login' ? 'Envoi du code…' : 'Se connecter' }}
          </button>
        </template>

        <template v-else>
          <div class="field">
            <label for="login-code">Code de vérification</label>
            <input
              id="login-code" v-model="code" class="login__code" type="text" inputmode="numeric" pattern="[0-9]*"
              maxlength="6" autocomplete="one-time-code" placeholder="000000" autofocus
            >
            <small>Valable 10 minutes. Après 5 codes incorrects, il faut se reconnecter.</small>
          </div>
          <button type="submit" class="btn btn-primary btn-lg login__submit" :disabled="code.length !== 6 || !!chargement" :aria-busy="chargement === 'code'">
            {{ chargement === 'code' ? 'Vérification…' : 'Vérifier' }}
          </button>
          <div class="login__links">
            <button type="button" class="btn btn-text" :disabled="!!chargement" @click="renvoyerCode">{{ chargement === 'renvoi' ? 'Envoi…' : 'Renvoyer le code' }}</button>
            <button type="button" class="btn btn-text" :disabled="!!chargement" @click="annulerAttente">Annuler</button>
          </div>
        </template>
      </form>
    </div>
  </div>
</template>
