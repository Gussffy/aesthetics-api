import { useState } from 'react'
import { Link } from 'react-router-dom'
import { mutate } from '../../api'
import { useRemote } from '../../hooks/useRemote'
import { PortalLayout, RemoteStatus } from '../../components/PortalLayout'

const endpoint = '/web/admin/establishments'

export function AdminPage({ actions }) {
  const studios = useRemote(endpoint)
  const [invitation, setInvitation] = useState(null)
  const [message, setMessage] = useState('')
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  async function perform(operation, feedback, form) {
    setBusy(true)
    setError('')
    setMessage('')
    try {
      const result = await operation()
      if (result?.token) setInvitation({
        name: result.establishment.ownerName,
        link: `${window.location.origin}/ativar#${result.token}`,
      })
      setMessage(feedback)
      form?.reset()
      studios.reload()
    } catch (failure) {
      setError(failure.message)
    } finally {
      setBusy(false)
    }
  }

  function create(event) {
    event.preventDefault()
    const form = event.currentTarget
    const body = Object.fromEntries(new FormData(form))
    void perform(() => mutate(endpoint, body), 'Estabelecimento cadastrado. Envie o convite ao dono.', form)
  }

  return (
    <PortalLayout title="Estabelecimentos" description="Cadastre unidades de negócio e entregue o acesso aos responsáveis."
      links={[{ to: '/admin', label: 'Administração' }, { to: '/estabelecimentos', label: 'Catálogo público' }]} actions={actions}>
      <div className="portal-grid">
        <section className="portal-card">
          <h2>Novo estabelecimento</h2>
          <form className="portal-form" onSubmit={create}>
            <label>Nome do estabelecimento<input name="name" required maxLength="120" /></label>
            <label>Endereço público<input name="slug" required maxLength="80" pattern="[a-z0-9]+(-[a-z0-9]+)*"
              placeholder="studio-flor" /><small>Use letras minúsculas, números e hífens.</small></label>
            <label>Nome do dono<input name="ownerName" required maxLength="120" /></label>
            <label>E-mail do dono<input name="ownerEmail" type="email" required maxLength="190" /></label>
            <button className="primary-button" disabled={busy}>Cadastrar e gerar convite</button>
          </form>
        </section>
        <section className="portal-card">
          <h2>Estabelecimentos cadastrados</h2>
          <RemoteStatus resource={studios} label="estabelecimentos" />
          {studios.data?.length === 0 && <p className="portal-note">Nenhum estabelecimento cadastrado.</p>}
          <ul className="portal-list">
            {studios.data?.map(studio => <li key={studio.id}>
              <div><strong>{studio.name}</strong><p>{studio.ownerName || 'Dono não vinculado'} · {studio.ownerEmail}</p>
                <p>{studio.active ? 'Ativo' : 'Inativo'}{studio.invited ? ' · Primeiro acesso pendente' : ''}</p></div>
              <div className="inline-actions">
                {studio.active && <Link to={`/estabelecimentos/${studio.slug}`}>Catálogo</Link>}
                {studio.invited && <button type="button" disabled={busy} onClick={() => perform(
                  () => mutate(`${endpoint}/${studio.id}/invitation`), 'Novo convite gerado.')}>Gerar novo convite</button>}
                <button type="button" disabled={busy} onClick={() => perform(
                  () => mutate(`${endpoint}/${studio.id}/active`, { active: !studio.active }, 'PATCH'),
                  'Situação atualizada.')}>{studio.active ? 'Desativar' : 'Ativar'}</button>
              </div>
            </li>)}
          </ul>
        </section>
      </div>
      {error && <p className="notice" role="alert">{error}</p>}
      {message && <p className="portal-note" role="status">{message}</p>}
      {invitation && <section className="portal-card invite-card">
        <h2>Convite para {invitation.name}</h2>
        <p>Compartilhe este link em privado. Ele vale por 24 horas e só funciona uma vez.</p>
        <input aria-label="Link do convite" readOnly value={invitation.link} onFocus={event => event.target.select()} />
        <button className="secondary-button" type="button" onClick={async () => {
          try { await navigator.clipboard.writeText(invitation.link); setMessage('Link copiado.') }
          catch { setMessage('Selecione o link e copie manualmente.') }
        }}>Copiar link</button>
      </section>}
    </PortalLayout>
  )
}
