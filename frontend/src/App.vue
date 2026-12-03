<script setup>
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { RouterLink, RouterView, useRoute, useRouter } from 'vue-router'
import { BarChart3, ClipboardList, GraduationCap, Inbox, LayoutGrid, LogOut, Menu, School } from 'lucide-vue-next'
import { useSession } from './session'
import { api } from './api'
import { roles } from './display'

const route = useRoute()
const router = useRouter()
const session = useSession()
const drawer = ref(false)
const version = ref('')
const section = computed(() => {
  const common = [{ to: '/stats', name: '任务统计', icon: BarChart3 }, { to: '/classes', name: '实训班级', icon: School }]
  if (session.user?.role === 'TEACHER') return [
    { to: '/manage/tasks', name: '任务管理', icon: ClipboardList },
    { to: '/manage/review', name: '评审工作台', icon: Inbox }, ...common,
  ]
  if (session.user?.role === 'ADMIN') return [common[1], { to: '/manage/review', name: '评审记录', icon: Inbox }, common[0]]
  return [{ to: '/tasks', name: '任务大厅', icon: LayoutGrid }, { to: '/claims/mine', name: '我的任务', icon: ClipboardList }]
})

function signOut() {
  session.signOut()
  router.replace('/login')
}
watch(() => route.fullPath, () => { drawer.value = false })
onMounted(async () => {
  window.addEventListener('training-session-expired', signOut)
  try { version.value = (await api.get('/health')).version } catch { version.value = '' }
})
onUnmounted(() => window.removeEventListener('training-session-expired', signOut))
</script>

<template>
  <RouterView v-if="route.meta.public" :key="route.path" />
  <div v-else class="shell">
    <button v-if="drawer" class="nav-overlay" type="button" aria-label="关闭菜单" @click="drawer = false"></button>
    <aside class="sidebar" :class="{ 'is-visible': drawer }">
      <RouterLink to="/" class="brand">
        <span class="brand-icon"><GraduationCap :size="22" /></span>
        <span>校园实训<small>任务管理平台</small></span>
      </RouterLink>
      <nav aria-label="主菜单">
        <RouterLink v-for="item in section" :key="item.to" :to="item.to" class="nav-item">
          <component :is="item.icon" :size="18" /><span>{{ item.name }}</span>
        </RouterLink>
      </nav>
      <div class="side-account" v-if="session.user">
        <span class="avatar">{{ session.user.displayName.slice(0, 1) }}</span>
        <div><strong>{{ session.user.displayName }}</strong><small>{{ roles[session.user.role] }}</small></div>
        <button type="button" class="logout" aria-label="退出登录" title="退出登录" @click="signOut"><LogOut :size="17" /></button>
      </div>
    </aside>
    <div class="workspace">
      <header class="topbar">
        <button type="button" class="mobile-menu" aria-label="打开菜单" @click="drawer = true"><Menu :size="21" /></button>
        <span>{{ roles[session.user?.role] }}工作台</span>
        <span v-if="version" class="version"><i></i>{{ version }}</span>
      </header>
      <main class="content"><RouterView :key="route.path" /></main>
    </div>
  </div>
</template>
