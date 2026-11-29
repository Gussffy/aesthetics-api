import { useState } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import { mutate } from '../../api'
import { PortalLayout } from '../../components/PortalLayout'

export function AccountSetupPage({ invite = false }) {
  const location = useLocation()
  const navigate = useNavigate()
  const token = location.hash.slice(1)
  const valid = !invite || /^[a-f0-9]{64}$/.test(token)
  const [error, setError] = useState('')
  const [pending, setPending] = useState(false)

  async function submit(event) {
    event.preventDefault()
    setError('')
    const data = new FormData(event.currentTarget)
    if (data.get('password') !== data.get('confirmation')) {
      setError('As senhas precisam ser iguais.')
      return
    }
    setPending(true)
    try {
      if (invite) await mutate('/web/auth/activate', { token, password: data.get('password') })
      else await mutate('/web/auth/register', { name: data.get('name'), email: data.get('email'), password: data.get('password') })
      navigate('/login', { replace: true, state: {
        from: location.state?.from,
        notice: invite ? 'Acesso ativado. Entre com seu e-mail e a nova senha.' : 'Conta criada. Entre para continuar.',
      } })
    } catch (failure) {
      setError(failure.message)
    } finally {
      setPending(false)
    }
  }

  return <PortalLayout title={invite ? 'Ativar acesso do dono' : 'Criar conta de cliente'}
    description={invite ? 'Defina uma senha para acessar o estabelecimento.' : 'Crie uma conta para agendar e acompanhar seus horários.'}
    actions={<Link to="/login" state={location.state}>Entrar</Link>}>
    <section className="portal-card narrow-card">
      {!valid ? <p className="notice" role="alert">O link de convite está incompleto. Peça um novo link ao administrador.</p> :
        <form className="portal-form" onSubmit={submit}>
          {!invite && <>
            <label>Seu nome<input name="name" autoComplete="name" maxLength="120" required /></label>
            <label>E-mail<input name="email" type="email" autoComplete="email" maxLength="190" required /></label>
          </>}
          <label>Senha<input name="password" type="password" autoComplete="new-password" minLength="8" maxLength="72" required />
            <small>Use pelo menos 8 caracteres.</small></label>
          <label>Repita a senha<input name="confirmation" type="password" autoComplete="new-password" minLength="8" maxLength="72" required /></label>
          {error && <p className="notice" role="alert">{error}</p>}
          <button className="primary-button" disabled={pending}>{invite ? 'Ativar acesso' : 'Criar conta'}</button>
        </form>}
    </section>
  </PortalLayout>
}
