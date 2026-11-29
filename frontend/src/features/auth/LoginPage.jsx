import { useActionState, useEffect, useRef, useState } from 'react'
import { ArrowRight, CalendarDays, Eye, EyeOff, LockKeyhole, Mail } from 'lucide-react'
import { Link, useLocation } from 'react-router-dom'
import { Brand } from '../../components/Brand'
import { login } from '../../api'

export function LoginPage({ onSignIn, notice }) {
  const title = useRef(null)
  const location = useLocation()
  const [showPassword, setShowPassword] = useState(false)
  const [email, setEmail] = useState('')
  const [error, submit, pending] = useActionState(async (_, form) => {
    const email = form.get('email').trim()
    const password = form.get('password')

    try {
      const account = await login(email, password)
      onSignIn(account)
      return ''
    } catch (failure) {
      if ([400, 401].includes(failure.status)) return 'Confira o e-mail e a senha e tente novamente.'
      return 'Não foi possível entrar. Confira se a API está disponível e tente novamente.'
    }
  }, '')

  useEffect(() => {
    window.scrollTo(0, 0)
    title.current.focus({ preventScroll: true })
  }, [])

  return (
    <main className="login-layout">
      <aside className="login-aside">
        <Brand />
        <div className="login-aside-copy">
          <p className="eyebrow">ÁREA DO ESTABELECIMENTO</p>
          <h2>Sua agenda,<br />em um só lugar.</h2>
          <p>Acompanhe os horários, os serviços e os atendimentos do seu estabelecimento.</p>
        </div>
        <div className="login-illustration" aria-hidden="true">
          <div className="illustration-top"><CalendarDays size={25} /><span /><span /></div>
          <div className="illustration-grid">
            {Array.from({ length: 21 }, (_, index) => <span key={index} />)}
          </div>
        </div>
      </aside>
      <section className="login-content" aria-labelledby="login-title">
        <div className="login-panel">
          <div className="login-mobile-brand"><Brand /></div>
          <p className="eyebrow">AESTHETICS PLATFORM</p>
          <h1 id="login-title" ref={title} tabIndex="-1">Entrar</h1>
          <p className="login-description">Use sua conta para acessar sua área.</p>
          {error && <p className="notice" role="alert">{error}</p>}
          {!error && notice && <p className="portal-note" role="status">{notice}</p>}
          <form action={submit} className="login-form">
            <label htmlFor="email">E-mail</label>
            <div className="field">
              <Mail size={18} aria-hidden="true" />
              <input id="email" name="email" type="email" autoComplete="username" placeholder="voce@estabelecimento.com.br"
                value={email} onChange={(event) => setEmail(event.target.value)} required />
            </div>
            <label htmlFor="password">Senha</label>
            <div className="field">
              <LockKeyhole size={18} aria-hidden="true" />
              <input id="password" name="password" type={showPassword ? 'text' : 'password'} autoComplete="current-password" placeholder="Digite sua senha" required />
              <button type="button" className="icon-button" aria-label={showPassword ? 'Ocultar senha' : 'Mostrar senha'} onClick={() => setShowPassword(!showPassword)}>
                {showPassword ? <EyeOff size={19} /> : <Eye size={19} />}
              </button>
            </div>
            <button className="primary-button" disabled={pending}>
              {pending ? 'Entrando…' : 'Entrar'} <ArrowRight size={19} aria-hidden="true" />
            </button>
          </form>
          <div className="login-links">
            <Link to="/cadastro" state={location.state}>Criar conta de cliente</Link>
            <Link to="/estabelecimentos">Ver estabelecimentos</Link>
          </div>
        </div>
      </section>
    </main>
  )
}
