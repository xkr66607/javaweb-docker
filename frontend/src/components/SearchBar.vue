<script setup>
defineProps({ placeholder: { type: String, default: '搜索任务名称' } })
const keyword = defineModel({ type: String, required: true })
defineEmits(['search'])
</script>
<template>
  <form class="filterbar" @submit.prevent="$emit('search')">
    <el-input v-model="keyword" :placeholder="placeholder" aria-label="搜索关键词" clearable @clear="$emit('search')" />
    <slot />
    <el-button type="primary" native-type="submit">搜索</el-button>
  </form>
</template>
