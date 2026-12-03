<script setup>
import { onMounted } from 'vue'
import { RouterLink } from 'vue-router'
import { ArrowUpRight } from 'lucide-vue-next'
import PageHeading from '../components/PageHeading.vue'
import PageEnd from '../components/PageEnd.vue'
import SearchBar from '../components/SearchBar.vue'
import StatusTag from '../components/StatusTag.vue'
import { dateObject, formatTime } from '../display'
import { usePaged } from '../usePaged'

const { filter, rows, total, busy, error, load, search, changePage } = usePaged('/tasks')
onMounted(load)
</script>
<template>
  <PageHeading title="任务大厅" description="查看班级已发布的实训任务。" />
  <SearchBar v-model="filter.keyword" @search="search" />
  <el-alert v-if="error" :title="error" type="error" :closable="false" show-icon />
  <div class="task-grid" v-loading="busy">
    <el-empty v-if="!busy && !rows.length && !error" description="没有符合条件的任务" />
    <article v-for="item in rows" :key="item.id" class="task-card">
      <div class="task-card-top">
        <StatusTag :status="item.status" />
        <span v-if="dateObject(item.deadline) < new Date()" class="late-label">已过截止时间</span>
      </div>
      <h2>{{ item.title }}</h2><p class="excerpt">{{ item.description }}</p>
      <footer><span>截止 {{ formatTime(item.deadline) }}</span>
        <RouterLink :to="'/tasks/' + item.id" class="icon-link" :aria-label="'查看 ' + item.title"><ArrowUpRight :size="18" /></RouterLink>
      </footer>
    </article>
  </div>
  <PageEnd :total="total" :page="filter.page" :size="filter.size" @page="changePage" />
</template>
