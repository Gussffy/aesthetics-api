export const statuses = {
  COMPLETED: { label: 'Atendido', tone: 'completed' },
  CONFIRMED: { label: 'Confirmado', tone: 'confirmed' },
  PENDING: { label: 'Pendente', tone: 'pending' },
  CANCELLED: { label: 'Cancelado', tone: 'cancelled' },
}

const dateFormat = new Intl.DateTimeFormat('pt-BR', { dateStyle: 'short', timeStyle: 'short' })
const currencyFormat = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' })

export function dateKey(date) {
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${date.getFullYear()}-${month}-${day}`
}

export function formatSchedule(value) {
  return dateFormat.format(new Date(value))
}

export function formatPrice(value) {
  return value == null ? '—' : currencyFormat.format(value)
}

export function normalize(value) {
  return value.toLocaleLowerCase('pt-BR').normalize('NFD').replace(/\p{Diacritic}/gu, '')
}

const clinicDate = new Intl.DateTimeFormat('sv-SE', {
  timeZone: 'America/Bahia', year: 'numeric', month: '2-digit', day: '2-digit',
})
const clinicTime = new Intl.DateTimeFormat('sv-SE', {
  timeZone: 'America/Bahia', hour: '2-digit', minute: '2-digit', second: '2-digit', hourCycle: 'h23',
})

export function clinicToday() {
  return clinicDate.format(new Date())
}

export function isUpcoming(value) {
  const now = new Date()
  return value > `${clinicDate.format(now)}T${clinicTime.format(now)}`
}
