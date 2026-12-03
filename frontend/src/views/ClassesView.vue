<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import PageHeading from '../components/PageHeading.vue'
import PageEnd from '../components/PageEnd.vue'
import SearchBar from '../components/SearchBar.vue'
import { api } from '../api'
import { roles } from '../display'
import { useSession } from '../session'
import { usePaged } from '../usePaged'

const session = useSession()
const admin = session.user.role === 'ADMIN'
const tab = ref('classes')
const catalog = usePaged('/classes')
const accounts = usePaged('/users', { role: '' })
const active = computed(() => tab.value === 'classes' ? catalog : accounts)
const filter = computed(() => active.value.filter)
const rows = computed(() => active.value.rows.value)
const total = computed(() => active.value.total.value)
const busy = computed(() => active.value.busy.value)
const error = computed(() => active.value.error.value)
const teachers = ref([])
const members = ref([])
const classRow = ref(null)
const memberDialog = ref(false)
const classDialog = ref(false)
const students = ref([])
const studentId = ref(null)
const saving = ref(false)
const input = reactive({ name: '', teacherId: null })

onMounted(async () => {
  await catalog.load()
  if (admin) try { teachers.value = (await api.get('/users', { params: { size: 100, role: 'TEACHER' } })).items }
  catch (cause) { ElMessage.error(cause.message) }
})
function editClass(item) {
  classRow.value = item
  Object.assign(input, item ?? { name: '', teacherId: null })
  classDialog.value = true
}
async function saveClass() {
  if (!input.name.trim() || !input.teacherId) return ElMessage.warning('请填写班级名称和负责教师')
  saving.value = true
  try {
    const payload = { name: input.name.trim(), teacherId: input.teacherId }
    if (classRow.value) await api.put('/classes/' + classRow.value.id, payload)
    else await api.post('/classes', payload)
    classDialog.value = false
    await catalog.load()
  } catch (cause) { ElMessage.error(cause.message) }
  finally { saving.value = false }
}
async function openMembers(item) {
  classRow.value = item
  studentId.value = null
  try {
    members.value = await api.get('/classes/' + item.id + '/members')
    if (admin) students.value = (await api.get('/users', { params: { size: 100, role: 'STUDENT' } })).items
    memberDialog.value = true
  } catch (cause) { ElMessage.error(cause.message) }
}
async function enroll() {
  if (!studentId.value) return
  saving.value = true
  try {
    await api.post('/classes/' + classRow.value.id + '/members', { studentId: studentId.value })
    await openMembers(classRow.value)
    ElMessage.success('已添加成员')
  } catch (cause) { ElMessage.error(cause.message) }
  finally { saving.value = false }
}
async function toggleAccount(item) {
  try {
    await api.patch('/users/' + item.id + '/status', { enabled: !item.enabled })
    await accounts.load()
  } catch (cause) { ElMessage.error(cause.message) }
}
</script>
<template>
  <PageHeading title="实训班级" :description="admin ? '管理班级、账号及实训成员。' : '查看负责班级的实训成员。'">
    <template v-if="admin && tab === 'classes'" #actions><el-button type="primary" @click="editClass(null)">新建班级</el-button></template>
  </PageHeading>
  <el-tabs v-if="admin" v-model="tab" @tab-change="active.load()">
    <el-tab-pane label="班级与成员" name="classes" /><el-tab-pane label="账号管理" name="accounts" />
  </el-tabs>
  <SearchBar v-model="filter.keyword" :placeholder="tab === 'classes' ? '搜索班级名称' : '搜索账号或姓名'" @search="active.search()">
    <el-select v-if="tab === 'accounts'" v-model="filter.role" placeholder="全部角色" aria-label="角色" clearable @change="active.search()">
      <el-option v-for="(name, key) in roles" :key="key" :label="name" :value="key" />
    </el-select>
  </SearchBar>
  <el-alert v-if="error" :title="error" type="error" :closable="false" show-icon />
  <div class="panel table-panel">
    <el-table v-if="tab === 'classes'" :data="rows" v-loading="busy" row-key="id">
      <el-table-column prop="name" label="实训班级" min-width="150" />
      <el-table-column v-if="admin" label="负责教师" min-width="120">
        <template #default="{ row }">{{ teachers.find(item => item.id === row.teacherId)?.displayName ?? row.teacherId }}</template>
      </el-table-column>
      <el-table-column label="操作" min-width="150"><template #default="{ row }">
        <el-button link type="primary" @click="openMembers(row)">班级成员</el-button>
        <el-button v-if="admin" link type="primary" @click="editClass(row)">编辑</el-button>
      </template></el-table-column>
    </el-table>
    <el-table v-else :data="rows" v-loading="busy" row-key="id">
      <el-table-column prop="username" label="账号" min-width="130" /><el-table-column prop="displayName" label="名称" min-width="120" />
      <el-table-column label="角色" width="95"><template #default="{ row }">{{ roles[row.role] }}</template></el-table-column>
      <el-table-column label="状态" width="95"><template #default="{ row }">{{ row.enabled ? '启用' : '停用' }}</template></el-table-column>
      <el-table-column label="操作" width="85"><template #default="{ row }">
        <el-button v-if="row.id !== session.user.id" link type="primary" @click="toggleAccount(row)">{{ row.enabled ? '停用' : '启用' }}</el-button>
      </template></el-table-column>
    </el-table>
    <PageEnd :total="total" :page="filter.page" :size="filter.size" @page="active.changePage($event)" />
  </div>
  <el-dialog v-model="classDialog" :title="classRow ? '编辑班级' : '新建班级'" width="min(480px, 94vw)">
    <el-form label-position="top" @submit.prevent="saveClass">
      <el-form-item label="班级名称" required><el-input v-model="input.name" maxlength="80" /></el-form-item>
      <el-form-item label="负责教师" required><el-select v-model="input.teacherId" filterable>
        <el-option v-for="item in teachers.filter(user => user.enabled)" :key="item.id" :label="item.displayName" :value="item.id" />
      </el-select></el-form-item>
      <div class="form-actions"><el-button @click="classDialog = false">取消</el-button><el-button type="primary" native-type="submit" :loading="saving">保存</el-button></div>
    </el-form>
  </el-dialog>
  <el-dialog v-model="memberDialog" :title="classRow?.name + ' · 成员'" width="min(580px, 94vw)">
    <div class="filterbar" v-if="admin">
      <el-select v-model="studentId" filterable placeholder="选择待添加学生" aria-label="待添加学生">
        <el-option v-for="item in students.filter(user => user.enabled && !members.some(m => m.id === user.id))" :key="item.id"
                   :label="item.displayName + ' · ' + item.username" :value="item.id" />
      </el-select>
      <el-button type="primary" :disabled="!studentId" :loading="saving" @click="enroll">添加成员</el-button>
    </div>
    <el-table :data="members" row-key="id">
      <el-table-column prop="displayName" label="名称" /><el-table-column prop="username" label="账号" />
      <el-table-column label="状态" width="80"><template #default="{ row }">{{ row.enabled ? '启用' : '停用' }}</template></el-table-column>
    </el-table>
  </el-dialog>
</template>
