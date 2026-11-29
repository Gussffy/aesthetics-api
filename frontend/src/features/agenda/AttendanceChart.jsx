import { ChartNoAxesCombined } from 'lucide-react'
import { statuses } from './agendaData'

export function AttendanceChart({ appointments }) {
  const entries = Object.entries(statuses).map(([status, details]) => ({
    ...details,
    count: appointments.filter((item) => item.status === status).length,
  }))
  const total = entries.reduce((sum, entry) => sum + entry.count, 0)
  const percent = total ? Math.round((entries[0].count / total) * 100) : 0
  let end = 0
  const segments = entries.filter(({ count }) => count).map(({ count, tone }) => {
    const start = end
    end += (count / total) * 100
    return `var(--chart-${tone}) ${start}% ${end}%`
  })

  return (
    <section className="panel attendance" id="resumo" tabIndex="-1" aria-labelledby="attendance-heading">
      <div className="panel-heading">
        <span className="panel-icon"><ChartNoAxesCombined size={20} aria-hidden="true" /></span>
        <div><h2 id="attendance-heading">Atendimentos</h2><p>Resumo do mês exibido</p></div>
      </div>
      <div className="attendance-body">
        <div className="donut" style={total ? { background: `conic-gradient(${segments.join(', ')})` } : undefined} aria-hidden="true">
          <div><strong>{percent}%</strong><span>atendidos</span></div>
        </div>
        <span className="sr-only">{percent}% dos agendamentos foram atendidos</span>
        <div className="attendance-info">
          <p className="total"><strong>{total}</strong> {total === 1 ? 'agendamento' : 'agendamentos'}</p>
          <ul className="legend">
            {entries.map(({ label, tone, count }) => (
              <li key={label}><span className={`dot ${tone}`} /><span>{label}</span><strong>{count}</strong></li>
            ))}
          </ul>
        </div>
      </div>
    </section>
  )
}
