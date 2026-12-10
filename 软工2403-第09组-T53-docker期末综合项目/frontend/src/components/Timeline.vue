<script setup>
import { formatTime, statusLabels } from '../display'
defineProps({ events: Array })
</script>
<template>
  <ol class="timeline">
    <li v-for="item in [...events].reverse()" :key="item.id">
      <strong>{{ statusLabels[item.toStatus] }}</strong><time>{{ formatTime(item.changedAt) }}</time>
      <p>{{ item.actorName }} · {{ item.note }}</p>
    </li>
  </ol>
</template>
