<script setup>
import { onMounted, reactive, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import PageHeading from '../components/PageHeading.vue'
import PageEnd from '../components/PageEnd.vue'
import SearchBar from '../components/SearchBar.vue'
import StatusTag from '../components/StatusTag.vue'
import { api } from '../api'
import { dateObject, datePayload, formatTime } from '../display'
import { usePaged } from '../usePaged'

const { filter, rows, total, busy, error, load, search, changePage } = usePaged('/tasks', { status: '' })
const classes = ref([])
const classError = ref('')
const dialog = ref(false)
const current = ref(null)
const saving = ref(false)
const input = reactive({ title: '', classId: null, description: '', deadline: null })
onMounted(async () => {
  load()
  try { classes.value = (await api.get('/classes', { params: { size: 100 } })).items }
  catch (cause) { classError.value = cause.message }
})
function edit(task) {
  current.value = task
  Object.assign(input, task ? { ...task, deadline: dateObject(task.deadline) } : {
    title: '', classId: null, description: '', deadline: null,
  })
  dialog.value = true
}
async function save() {
  if (!input.title.trim() || !input.classId || !input.description.trim() || !input.deadline) {
    ElMessage.warning('请填写任务名称、班级、说明和截止时间')
    return
  }
  saving.value = true
  const payload = { title: input.title.trim(), classId: input.classId, description: input.description.trim(), deadline: datePayload(input.deadline) }
  try {
    if (current.value) await api.put('/tasks/' + current.value.id, payload)
    else await api.post('/tasks', payload)
    ElMessage.success('草稿已保存')
    dialog.value = false
    await search()
  } catch (cause) { ElMessage.error(cause.message) }
  finally { saving.value = false }
}
async function publish(task) {
  try { await ElMessageBox.confirm('发布后，所属班级的学生即可领取该任务。', '发布任务', { type: 'warning' }) }
  catch { return }
  try {
    await api.post('/tasks/' + task.id + '/publish')
    ElMessage.success('已发布')
    await load()
  } catch (cause) { ElMessage.error(cause.message) }
}
</script>
<template>
  <PageHeading title="任务管理" description="按班级创建草稿和发布实训任务。">
    <template #actions><el-button type="primary" @click="edit(null)">新建任务</el-button></template>
  </PageHeading>
  <SearchBar v-model="filter.keyword" @search="search">
    <el-select v-model="filter.status" placeholder="全部状态" aria-label="任务状态" clearable @change="search">
      <el-option label="草稿" value="DRAFT" /><el-option label="已发布" value="PUBLISHED" />
    </el-select>
  </SearchBar>
  <el-alert v-if="error || classError" :title="error || classError" type="error" :closable="false" show-icon />
  <div class="panel table-panel">
    <el-table :data="rows" v-loading="busy" row-key="id">
      <el-table-column label="任务名称" min-width="180">
        <template #default="{ row }"><RouterLink class="text-link" :to="'/tasks/' + row.id">{{ row.title }}</RouterLink></template>
      </el-table-column>
      <el-table-column label="状态" width="105"><template #default="{ row }"><StatusTag :status="row.status" /></template></el-table-column>
      <el-table-column label="截止时间" min-width="158"><template #default="{ row }">{{ formatTime(row.deadline) }}</template></el-table-column>
      <el-table-column label="操作" width="135">
        <template #default="{ row }">
          <template v-if="row.status === 'DRAFT'">
            <el-button link type="primary" @click="edit(row)">编辑</el-button><el-button link type="primary" @click="publish(row)">发布</el-button>
          </template>
        </template>
      </el-table-column>
    </el-table>
    <PageEnd :total="total" :page="filter.page" :size="filter.size" @page="changePage" />
  </div>
  <el-dialog v-model="dialog" :title="current ? '编辑任务' : '新建实训任务'" width="min(520px, 94vw)">
    <el-form label-position="top" @submit.prevent="save">
      <el-form-item label="任务名称" required><el-input v-model="input.title" maxlength="120" show-word-limit /></el-form-item>
      <el-form-item label="实训班级" required>
        <el-select v-model="input.classId" filterable placeholder="选择班级">
          <el-option v-for="item in classes" :key="item.id" :label="item.name" :value="item.id" />
        </el-select>
      </el-form-item>
      <el-form-item label="任务说明" required><el-input v-model="input.description" type="textarea" :rows="4" maxlength="4000" /></el-form-item>
      <el-form-item label="截止时间（本地时间）" required>
        <el-date-picker v-model="input.deadline" type="datetime" placeholder="选择截止时间" />
      </el-form-item>
      <div class="form-actions"><el-button @click="dialog = false">取消</el-button><el-button type="primary" native-type="submit" :loading="saving">保存草稿</el-button></div>
    </el-form>
  </el-dialog>
</template>
