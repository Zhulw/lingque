<template>
  <MultiChannelPublishPanel :article="null" standalone @close="goBack" />
</template>

<script setup lang="ts">
import { useRouter } from 'vue-router'
import MultiChannelPublishPanel from './components/MultiChannelPublishPanel.vue'

const router = useRouter()
function goBack() {
  router.push('/workspace/publish')
}
</script>
