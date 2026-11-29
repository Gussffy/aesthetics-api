import { CalendarDays, LayoutDashboard, LogOut, Settings } from 'lucide-react'
import { Link } from 'react-router-dom'
import { Brand } from './Brand'

export function Sidebar({ logoutPending, onSignOut }) {
  return (
    <aside className="sidebar">
      <Brand />
      <nav aria-label="Área do estabelecimento">
        <a href="#resumo"><LayoutDashboard size={21} aria-hidden="true" /> Resumo</a>
        <a href="#agenda" aria-current="page"><CalendarDays size={22} aria-hidden="true" /> Agenda</a>
        <Link to="/estabelecimento/configuracao"><Settings size={21} aria-hidden="true" /> Configuração</Link>
      </nav>
      <button type="button" className="sign-out" disabled={logoutPending} onClick={onSignOut}>
        <LogOut size={19} aria-hidden="true" /> {logoutPending ? 'Saindo…' : 'Sair'}
      </button>
    </aside>
  )
}
