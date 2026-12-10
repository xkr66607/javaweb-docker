<script setup>
import { computed, reactive, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { ArrowRight, ClipboardCheck, GraduationCap, Layers3 } from 'lucide-vue-next'
import { api } from '../api'
import { homeFor, useSession } from '../session'

const route = useRoute()
const router = useRouter()
const session = useSession()
const isRegister = computed(() => route.name === 'register')
const input = reactive({ username: '', displayName: '', password: '' })
const busy = ref(false)
const error = ref('')
async function submit() {
  busy.value = true
  error.value = ''
  try {
    const credentials = { username: input.username.trim(), password: input.password }
    if (isRegister.value) await api.post('/auth/register', { ...credentials, displayName: input.displayName.trim() })
    const value = await api.post('/auth/login', credentials)
    session.signIn(value)
    await router.replace(homeFor(value.user.role))
  } catch (cause) {
    error.value = cause.message
  } finally { busy.value = false }
}
</script>
<template>
  <main class="auth">
    <section class="auth-story">
      <div class="auth-brand"><GraduationCap :size="26" /> 校园实训</div>
      <div class="auth-story-body">
        <div class="auth-mark"><Layers3 :size="56" :stroke-width="1.2" /></div>
        <h1>校园实训<br>任务管理平台</h1>
        <p>在线领取任务、提交成果和查看教师评审反馈。</p>
      </div>
      <div class="auth-workflow">
        <span><ClipboardCheck :size="17" /> 领取任务</span><ArrowRight :size="16" />
        <span>提交成果</span><ArrowRight :size="16" /><span>评审归档</span>
      </div>
    </section>
    <section class="auth-panel">
      <form class="auth-form" @submit.prevent="submit">
        <span class="auth-heading">{{ isRegister ? '注册学生账号' : '登录工作台' }}</span>
        <p v-if="isRegister">注册后，由管理员将你的账号加入实训班级。</p>
        <el-alert v-if="error" :title="error" type="error" :closable="false" show-icon />
        <label for="username">账号</label>
        <el-input id="username" v-model="input.username" autocomplete="username" maxlength="24" required placeholder="输入账号" />
        <template v-if="isRegister">
          <label for="display-name">显示名称</label>
          <el-input id="display-name" v-model="input.displayName" autocomplete="nickname" maxlength="40" required placeholder="输入显示名称" />
        </template>
        <label for="password">密码</label>
        <el-input id="password" v-model="input.password" :autocomplete="isRegister ? 'new-password' : 'current-password'"
                  type="password" show-password required placeholder="输入密码" />
        <el-button type="primary" native-type="submit" size="large" :loading="busy" class="auth-submit">
          {{ isRegister ? '注册并登录' : '登录' }} <ArrowRight :size="16" />
        </el-button>
        <RouterLink class="text-link" :to="isRegister ? '/login' : '/register'">{{ isRegister ? '返回登录' : '注册学生账号' }}</RouterLink>
      </form>
    </section>
  </main>
</template>
