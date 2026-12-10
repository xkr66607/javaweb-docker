<script setup>
import { statusLabels } from '../display'
defineProps({ status: String })
</script>
<template><span class="status" :data-status="status">{{ statusLabels[status] ?? status }}</span></template>
