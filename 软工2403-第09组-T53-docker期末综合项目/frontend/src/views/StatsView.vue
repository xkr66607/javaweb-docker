<script setup>
import { computed, onMounted, ref } from 'vue'
import PageHeading from '../components/PageHeading.vue'
import { api } from '../api'

const submissions = ref([])
const scores = ref([])
const busy = ref(true)
const error = ref('')
const rows = computed(() => {
  const byTask = new Map(scores.value.map(row => [row.taskId, row]))
  return submissions.value.map(row => ({ ...row, ...byTask.get(row.taskId) }))
})
const totalClaims = computed(() => rows.value.reduce((sum, row) => sum + row.claimCount, 0))
const totalSubmitted = computed(() => rows.value.reduce((sum, row) => sum + row.submittedCount, 0))
onMounted(async () => {
  try { [submissions.value, scores.value] = await Promise.all([api.get('/stats/submissions'), api.get('/stats/scores')]) }
  catch (cause) { error.value = cause.message }
  finally { busy.value = false }
})
</script>
<template>
  <PageHeading title="任务统计" description="按任务查看成果提交率和最终成绩。" />
  <el-alert v-if="error" :title="error" type="error" :closable="false" show-icon />
  <div class="stat-grid" aria-label="统计总览">
    <div class="panel stat"><span>已发布任务</span><strong>{{ rows.length }}</strong></div>
    <div class="panel stat"><span>有效领取单</span><strong>{{ totalClaims }}</strong></div>
    <div class="panel stat accent"><span>至少提交一版的领取单</span><strong>{{ totalSubmitted }}</strong></div>
  </div>
  <section class="panel table-panel">
    <div class="table-note">同一学生重交不重复计数。平均分使用已评分和已归档记录的最终成绩。</div>
    <el-table :data="rows" v-loading="busy" row-key="taskId">
      <el-table-column prop="taskTitle" label="实训任务" min-width="175" />
      <el-table-column label="提交 / 领取" width="120"><template #default="{ row }">{{ row.submittedCount }} / {{ row.claimCount }}</template></el-table-column>
      <el-table-column label="提交率" min-width="180">
        <template #default="{ row }"><div class="rate" v-if="row.rate != null">
          <el-progress :percentage="Number(row.rate)" :show-text="false" /><span>{{ Number(row.rate).toFixed(1) }}%</span>
        </div><span v-else class="subtext">暂无领取</span></template>
      </el-table-column>
      <el-table-column label="平均分" width="115"><template #default="{ row }">
        {{ row.averageScore != null ? Number(row.averageScore).toFixed(1) : '暂无评分' }}
      </template></el-table-column>
    </el-table>
  </section>
</template>
