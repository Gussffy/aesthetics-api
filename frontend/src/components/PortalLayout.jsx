import { Link, NavLink } from 'react-router-dom'
import { Brand } from './Brand'

export function PortalLayout({ title, description, links = [], actions, children }) {
  return (
    <div className="portal">
      <header className="portal-bar">
        <Link className="portal-brand" to="/"><Brand /></Link>
        <nav aria-label="Navegação principal">
          {links.map(({ to, label }) => <NavLink key={to} to={to} end>{label}</NavLink>)}
        </nav>
        <div className="portal-bar-actions">{actions}</div>
      </header>
      <main className="portal-main">
        <header className="portal-heading">
          <h1>{title}</h1>
          {description && <p>{description}</p>}
        </header>
        {children}
      </main>
    </div>
  )
}

export function RemoteStatus({ resource, label = 'dados' }) {
  if (resource.loading) return <p className="portal-note" role="status">Carregando {label}…</p>
  if (resource.error) return (
    <div className="notice" role="alert">
      {resource.error.message} <button className="text-button" type="button" onClick={resource.reload}>Tentar novamente</button>
    </div>
  )
  return null
}
