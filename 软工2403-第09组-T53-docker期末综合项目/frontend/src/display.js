export const roles = { ADMIN: '管理员', TEACHER: '教师', STUDENT: '学生' }
export const statusLabels = {
  DRAFT: '草稿', PUBLISHED: '已发布', CLAIMED: '已领取', SUBMITTED: '已提交',
  IN_REVIEW: '评审中', RETURNED: '待重交', REVIEWED: '已评分', ARCHIVED: '已归档',
}
const timeFormat = new Intl.DateTimeFormat('zh-CN', {
  month: '2-digit', day: '2-digit', year: 'numeric', hour: '2-digit', minute: '2-digit', hourCycle: 'h23',
})
export const dateObject = value => new Date(value.endsWith('Z') ? value : value + 'Z')
export const formatTime = value => value ? timeFormat.format(dateObject(value)) : '—'
export const datePayload = date => date.toISOString().slice(0, 19)
