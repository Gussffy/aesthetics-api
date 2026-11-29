import { useEffect, useRef } from 'react'
import { Brand } from '../../components/Brand'

export function AccountScreen({ title, message, busy = false, children }) {
  const heading = useRef(null)

  useEffect(() => {
    heading.current.focus({ preventScroll: true })
  }, [title])

  return (
    <main className="account-screen" aria-busy={busy}>
      <div className="account-card">
        <Brand />
        <h1 ref={heading} tabIndex="-1">{title}</h1>
        <p>{message}</p>
        {children && <div className="account-actions">{children}</div>}
      </div>
    </main>
  )
}
