import { reactive, ref } from 'vue'
import { api } from './api'

export function usePaged(endpoint, starting = {}) {
  const filter = reactive({ page: 1, size: 10, keyword: '', ...starting })
  const rows = ref([])
  const total = ref(0)
  const busy = ref(false)
  const error = ref('')
  let sequence = 0

  async function load() {
    const request = ++sequence
    busy.value = true
    error.value = ''
    try {
      const params = Object.fromEntries(Object.entries(filter).filter(([, value]) => value !== '' && value != null))
      const result = await api.get(endpoint, { params })
      if (request === sequence) {
        rows.value = result.items
        total.value = result.total
      }
    } catch (cause) {
      if (request === sequence) error.value = cause.message
    } finally {
      if (request === sequence) busy.value = false
    }
  }

  function search() {
    filter.page = 1
    return load()
  }

  function changePage(page) {
    filter.page = page
    return load()
  }

  return { filter, rows, total, busy, error, load, search, changePage }
}
