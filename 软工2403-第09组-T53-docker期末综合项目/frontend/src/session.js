import { createPinia, defineStore } from 'pinia'

export const pinia = createPinia()
const sessionKey = 't53-session'

function savedSession() {
  try { return JSON.parse(sessionStorage.getItem(sessionKey)) ?? {} }
  catch { return {} }
}

export const useSession = defineStore('session', {
  state: () => {
    const saved = savedSession()
    return { token: saved.token ?? '', user: saved.user ?? null }
  },
  actions: {
    signIn(value) {
      this.token = value.token
      this.user = value.user
      sessionStorage.setItem(sessionKey, JSON.stringify(value))
    },
    signOut() {
      this.token = ''
      this.user = null
      sessionStorage.removeItem(sessionKey)
    },
  },
})

export function homeFor(role) {
  if (role === 'ADMIN') return '/classes'
  if (role === 'TEACHER') return '/manage/tasks'
  return '/tasks'
}
