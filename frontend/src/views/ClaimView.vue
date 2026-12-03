<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import PageHeading from '../components/PageHeading.vue'
import StatusTag from '../components/StatusTag.vue'
import Timeline from '../components/Timeline.vue'
import { api } from '../api'
import { formatTime } from '../display'
import { useSession } from '../session'

const route = useRoute()
const session = useSession()
const base = '/claims/' + route.params.id
const claim = ref(null)
const history = ref(null)
const error = ref('')
const busy = ref(false)
const sending = ref(false)
const action = ref('')
const dialog = ref(false)
const input = reactive({ content: '', resourceUrl: '', feedback: '', score: 85 })
const reviewMap = computed(() => new Map((history.value?.reviews || []).map(item => [item.submissionId, item])))
const configs = {
  submit: { label: '提交成果', path: '/submissions' }, start: { label: '开始评审', path: '/review/start' },
  return: { label: '退回重做', path: '/review/return' }, score: { label: '完成评分', path: '/review/score' },
  archive: { label: '归档', path: '/archive' },
}
const actions = computed(() => {
  if (session.user.role === 'STUDENT' && ['CLAIMED', 'RETURNED'].includes(claim.value?.status)) return ['submit']
  if (session.user.role !== 'TEACHER') return []
  return { SUBMITTED: ['start'], IN_REVIEW: ['return', 'score'], REVIEWED: ['archive'] }[claim.value?.status] || []
})
async function load() {
  busy.value = true
  error.value = ''
  try { [claim.value, history.value] = await Promise.all([api.get(base), api.get(base + '/history')]) }
  catch (cause) { error.value = cause.message }
  finally { busy.value = false }
}
function open(item) {
  action.value = item
  Object.assign(input, { content: '', resourceUrl: '', feedback: '', score: 85 })
  dialog.value = true
}
async function send() {
  if (action.value === 'submit' && !input.content.trim()) return ElMessage.warning('请填写成果说明')
  if (['return', 'score'].includes(action.value) && !input.feedback.trim()) return ElMessage.warning('请填写反馈')
  if (action.value === 'score' && !Number.isInteger(input.score)) return ElMessage.warning('请填写 0–100 的整数分数')
  sending.value = true
  const body = {
    submit: { content: input.content.trim(), resourceUrl: input.resourceUrl.trim() || null },
    return: { feedback: input.feedback.trim() }, score: { score: input.score, feedback: input.feedback.trim() },
  }[action.value]
  try {
    await api.post(base + configs[action.value].path, body)
    dialog.value = false
    ElMessage.success('已' + configs[action.value].label)
    await load()
  } catch (cause) { ElMessage.error(cause.message) }
  finally { sending.value = false }
}
onMounted(load)
</script>
<template>
  <div v-loading="busy">
    <el-alert v-if="error" :title="error" type="error" :closable="false" show-icon />
    <template v-if="claim && history">
      <RouterLink class="back-link" :to="session.user.role === 'STUDENT' ? '/claims/mine' : '/manage/review'">← 返回列表</RouterLink>
      <PageHeading :title="claim.taskTitle" :description="claim.className + ' · ' + claim.studentName">
        <template #actions><StatusTag :status="claim.status" /></template>
      </PageHeading>
      <section class="panel claim-summary">
        <dl class="detail-meta">
          <div><dt>截止时间</dt><dd>{{ formatTime(claim.deadline) }}</dd></div>
          <div><dt>最近提交</dt><dd>{{ claim.attempt ? '第 ' + claim.attempt + ' 版' : '尚未提交' }} <span v-if="claim.late" class="late-label">逾期</span></dd></div>
          <div><dt>最终成绩</dt><dd>{{ claim.finalScore ?? '—' }}</dd></div>
        </dl>
        <div v-if="actions.length" class="form-actions">
          <el-button v-for="item in actions" :key="item" :type="item === 'return' ? 'default' : 'primary'" @click="open(item)">{{ configs[item].label }}</el-button>
        </div>
      </section>
      <div class="detail-columns">
        <section class="panel detail-panel">
          <h2>成果版本</h2><el-empty v-if="!history.submissions.length" description="尚未提交成果" :image-size="68" />
          <article class="submission" v-for="item in [...history.submissions].reverse()" :key="item.id">
            <header><strong>第 {{ item.attempt }} 版</strong><span class="subtext">{{ formatTime(item.submittedAt) }}</span>
              <span v-if="item.late" class="late-label">逾期</span></header>
            <p class="pre-line">{{ item.content }}</p>
            <a v-if="item.resourceUrl" class="text-link" :href="item.resourceUrl" target="_blank" rel="noopener noreferrer">查看成果链接 ↗</a>
            <div v-if="reviewMap.has(item.id)" class="review-feedback">
              <strong>{{ reviewMap.get(item.id).decision === 'RETURN' ? '退回反馈' : '评分 ' + reviewMap.get(item.id).score + ' 分' }}</strong>
              <p class="pre-line">{{ reviewMap.get(item.id).feedback }}</p>
            </div>
          </article>
        </section>
        <section class="panel detail-panel"><h2>流转记录</h2><Timeline :events="history.logs" /></section>
      </div>
    </template>
  </div>
  <el-dialog v-model="dialog" :title="configs[action]?.label" width="min(500px, 94vw)">
    <el-form label-position="top" @submit.prevent="send">
      <template v-if="action === 'submit'">
        <el-form-item label="成果说明" required><el-input v-model="input.content" type="textarea" :rows="5" maxlength="5000" show-word-limit /></el-form-item>
        <el-form-item label="成果链接"><el-input v-model="input.resourceUrl" placeholder="https://" maxlength="512" /></el-form-item>
      </template>
      <el-form-item v-if="action === 'score'" label="分数" required><el-input-number v-model="input.score" :min="0" :max="100" :precision="0" /></el-form-item>
      <el-form-item v-if="['return', 'score'].includes(action)" label="评审反馈" required>
        <el-input v-model="input.feedback" type="textarea" :rows="4" maxlength="500" show-word-limit />
      </el-form-item>
      <p v-if="action === 'start'">开始评审后，可以评分或退回给学生重做。</p>
      <p v-if="action === 'archive'">归档后仍可查看成果版本和评审记录。</p>
      <div class="form-actions"><el-button @click="dialog = false">取消</el-button>
        <el-button type="primary" native-type="submit" :loading="sending">确认{{ configs[action]?.label }}</el-button></div>
    </el-form>
  </el-dialog>
</template>
