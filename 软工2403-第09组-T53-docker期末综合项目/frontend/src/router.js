import { createRouter, createWebHistory } from 'vue-router'
import { homeFor, pinia, useSession } from './session'

const routes = [
  { path: '/', redirect: () => homeFor(useSession(pinia).user?.role) },
  { path: '/login', name: 'login', meta: { public: true }, component: () => import('./views/AuthView.vue') },
  { path: '/register', name: 'register', meta: { public: true }, component: () => import('./views/AuthView.vue') },
  { path: '/tasks', meta: { roles: ['STUDENT'] }, component: () => import('./views/CatalogView.vue') },
  { path: '/tasks/:id', component: () => import('./views/TaskView.vue') },
  { path: '/claims/mine', meta: { roles: ['STUDENT'] }, component: () => import('./views/ClaimsView.vue') },
  { path: '/manage/tasks', meta: { roles: ['TEACHER'] }, component: () => import('./views/ManageView.vue') },
  { path: '/manage/review', meta: { roles: ['TEACHER', 'ADMIN'] }, component: () => import('./views/ClaimsView.vue') },
  { path: '/claims/:id', component: () => import('./views/ClaimView.vue') },
  { path: '/classes', meta: { roles: ['ADMIN', 'TEACHER'] }, component: () => import('./views/ClassesView.vue') },
  { path: '/stats', meta: { roles: ['ADMIN', 'TEACHER'] }, component: () => import('./views/StatsView.vue') },
  { path: '/:pathMatch(.*)*', redirect: '/' },
]
const router = createRouter({ history: createWebHistory(), routes, scrollBehavior: () => ({ top: 0 }) })
router.beforeEach(to => {
  const { token, user } = useSession(pinia)
  if (to.meta.public) return token && user ? homeFor(user.role) : true
  if (!token || !user) return { name: 'login' }
  if (to.meta.roles && !to.meta.roles.includes(user.role)) return homeFor(user.role)
  return true
})
export default router
