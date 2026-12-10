<script setup>
defineProps({ total: Number, page: Number, size: Number })
defineEmits(['page'])
</script>
<template>
  <footer v-if="total > 0" class="page-end">
    <span>共 {{ total }} 条</span>
    <el-pagination :current-page="page" :page-size="size" :total="total" layout="prev, pager, next" @current-change="$emit('page', $event)" />
  </footer>
</template>
