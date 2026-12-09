<script setup lang="ts">
import '~/assets/css/admin.css'
import { provideAdminPage } from '~/services/ui/AdminContext'


definePageMeta({ layout: false })

const { vue, menuOuvert, tab, form, estListe } = provideAdminPage()
</script>

<template>
  
  <AdminLogin v-if="vue === 'login' || vue === 'code'" />

  <div v-else-if="vue === 'connecte'" class="adm" :class="{ 'adm--menu': menuOuvert }">
    <AdminSidebar />

    <div class="adm__main">
      <AdminTopbar />

      <main id="contenu" class="adm__content">
        <AdminIntro />
        <AdminListe v-if="estListe && !form" />
        <AdminFormulaire v-if="form" />
        <AdminHistorique v-if="tab === 'historique'" />
      </main>

      <AdminPopup />
    </div>
  </div>
</template>