<script setup>
import { onMounted, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import PageHeading from '../components/PageHeading.vue'
import StatusTag from '../components/StatusTag.vue'
import { api } from '../api'
import { useSession } from '../session'
import { dateObject, formatTime } from '../display'

const route = useRoute()
const router = useRouter()
const session = useSession()
const task = ref(null)
const busy = ref(false)
const claiming = ref(false)
const error = ref('')
onMounted(async () => {
  busy.value = true
  try { task.value = await api.get('/tasks/' + route.params.id) }
  catch (cause) { error.value = cause.message }
  finally { busy.value = false }
})
async function claim() {
  claiming.value = true
  try {
    const item = await api.post('/tasks/' + task.value.id + '/claims')
    ElMessage.success('领取成功')
    await router.push('/claims/' + item.id)
  } catch (cause) { ElMessage.error(cause.message) }
  finally { claiming.value = false }
}
</script>
<template>
  <div v-loading="busy">
    <el-alert v-if="error" :title="error" type="error" :closable="false" show-icon />
    <template v-if="task">
      <RouterLink class="back-link" :to="session.user.role === 'TEACHER' ? '/manage/tasks' : '/tasks'">← 返回任务列表</RouterLink>
      <PageHeading :title="task.title" description="任务详情">
        <template #actions><StatusTag :status="task.status" /></template>
      </PageHeading>
      <section class="panel detail-panel">
        <h2>任务说明</h2><p class="pre-line">{{ task.description }}</p>
        <dl class="detail-meta"><div><dt>发布时间</dt><dd>{{ formatTime(task.publishedAt) }}</dd></div>
          <div><dt>截止时间</dt><dd>{{ formatTime(task.deadline) }}</dd></div></dl>
        <p v-if="dateObject(task.deadline) < new Date()" class="late-label">已过截止时间，提交时会标记为逾期。</p>
        <el-button v-if="session.user.role === 'STUDENT'" type="primary" :loading="claiming" @click="claim">领取任务</el-button>
      </section>
    </template>
  </div>
</template>
