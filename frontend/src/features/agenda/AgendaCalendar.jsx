import { CalendarDays, ChevronLeft, ChevronRight } from 'lucide-react'
import { dateKey, statuses } from './agendaData'

const monthFormat = new Intl.DateTimeFormat('pt-BR', { month: 'long', year: 'numeric' })
const dayFormat = new Intl.DateTimeFormat('pt-BR', { dateStyle: 'full' })
const weekdays = ['Seg', 'Ter', 'Qua', 'Qui', 'Sex', 'Sáb', 'Dom']

export function AgendaCalendar({ month, selected, today, appointments, onMonth, onDay }) {
  const year = month.getFullYear()
  const monthIndex = month.getMonth()
  const offset = (month.getDay() + 6) % 7
  const daysInMonth = new Date(year, monthIndex + 1, 0).getDate()
  const cellCount = Math.ceil((offset + daysInMonth) / 7) * 7
  const appointmentsByDay = new Map()
  for (const item of appointments) {
    const key = item.scheduledAt.slice(0, 10)
    const current = appointmentsByDay.get(key) || []
    current.push(item.status)
    appointmentsByDay.set(key, current)
  }

  return (
    <section className="panel calendar" aria-labelledby="calendar-heading">
      <div className="panel-heading">
        <span className="panel-icon"><CalendarDays size={20} aria-hidden="true" /></span>
        <div><h2 id="calendar-heading">Calendário</h2><p>Selecione um dia para filtrar a lista</p></div>
      </div>
      <div className="calendar-navigation">
        <button type="button" className="icon-button" aria-label="Mês anterior" onClick={() => onMonth(-1)}><ChevronLeft size={21} /></button>
        <strong aria-live="polite">{monthFormat.format(month)}</strong>
        <button type="button" className="icon-button" aria-label="Próximo mês" onClick={() => onMonth(1)}><ChevronRight size={21} /></button>
      </div>
      <div className="calendar-grid">
        {weekdays.map((day) => <span key={day} className="weekday">{day}</span>)}
        {Array.from({ length: cellCount }, (_, index) => {
          const day = new Date(year, monthIndex, index - offset + 1)
          const key = dateKey(day)
          const dayStatuses = appointmentsByDay.get(key) || []
          const count = dayStatuses.length
          return (
            <button type="button" className={`calendar-day${day.getMonth() !== monthIndex ? ' other-month' : ''}`}
              key={key} aria-current={key === today ? 'date' : undefined} aria-pressed={selected === key}
              aria-label={`${dayFormat.format(day)} · ${count} ${count === 1 ? 'agendamento' : 'agendamentos'}`}
              onClick={() => onDay(day)}>
              <span>{day.getDate()}</span>
              <span className="day-dots" aria-hidden="true">
                {[...new Set(dayStatuses)].map((status) => statuses[status] && <i className={`dot ${statuses[status].tone}`} key={status} />)}
              </span>
            </button>
          )
        })}
      </div>
    </section>
  )
}
