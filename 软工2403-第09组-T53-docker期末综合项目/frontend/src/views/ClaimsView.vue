<script setup>
import { computed, onMounted } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import PageHeading from '../components/PageHeading.vue'
import PageEnd from '../components/PageEnd.vue'
import SearchBar from '../components/SearchBar.vue'
import StatusTag from '../components/StatusTag.vue'
import { formatTime, statusLabels } from '../display'
import { usePaged } from '../usePaged'

const route = useRoute()
const mine = route.path === '/claims/mine'
const labels = Object.entries(statusLabels).filter(([status]) => !['DRAFT', 'PUBLISHED'].includes(status))
const { filter, rows, total, busy, error, load, search, changePage } = usePaged(mine ? '/claims/mine' : '/claims/queue',
  { status: '', late: null })
const title = computed(() => mine ? '我的任务' : '评审工作台')
onMounted(load)
</script>
<template>
  <PageHeading :title="title" :description="mine ? '跟进已领取任务、提交成果和查看反馈。' : '按状态查看本组实训成果和处理进度。'" />
  <SearchBar v-model="filter.keyword" :placeholder="mine ? '搜索任务名称' : '搜索任务或学生'" @search="search">
    <el-select v-model="filter.status" placeholder="全部状态" aria-label="流程状态" clearable @change="search">
      <el-option v-for="[code, label] of labels" :key="code" :label="label" :value="code" />
    </el-select>
    <el-select v-model="filter.late" placeholder="提交时效" aria-label="提交时效" clearable @change="search">
      <el-option label="逾期提交" :value="true" /><el-option label="未标记逾期" :value="false" />
    </el-select>
  </SearchBar>
  <el-alert v-if="error" :title="error" type="error" :closable="false" show-icon />
  <div class="panel table-panel">
    <el-table :data="rows" v-loading="busy" row-key="id">
      <el-table-column label="任务" min-width="170">
        <template #default="{ row }"><RouterLink :to="'/claims/' + row.id" class="text-link">{{ row.taskTitle }}</RouterLink>
          <div class="subtext">{{ row.className }}</div>
        </template>
      </el-table-column>
      <el-table-column v-if="!mine" prop="studentName" label="学生" min-width="105" />
      <el-table-column label="状态" min-width="132">
        <template #default="{ row }"><StatusTag :status="row.status" /><div v-if="row.late" class="late-label">逾期</div></template>
      </el-table-column>
      <el-table-column label="最近更新" min-width="155"><template #default="{ row }">{{ formatTime(row.updatedAt) }}</template></el-table-column>
      <el-table-column label="评分" width="80"><template #default="{ row }">{{ row.finalScore ?? '—' }}</template></el-table-column>
    </el-table>
    <PageEnd :total="total" :page="filter.page" :size="filter.size" @page="changePage" />
  </div>
</template>
