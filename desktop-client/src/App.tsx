import { useState, type FormEvent } from 'react'
import './App.css'

type Session = { username: string; role: string; token: string }

export default function App() {
  const [session, setSession] = useState<Session | null>(null)
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(false)

  async function login(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const fields = new FormData(event.currentTarget)
    setLoading(true)
    setError('')

    try {
      const response = await fetch('/api/auth/login', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          username: String(fields.get('username')).trim(),
          password: fields.get('password'),
        }),
      })

      if (!response.ok) {
        setError(response.status === 401
          ? 'Revisa el usuario y la contraseña.'
          : 'La API no pudo iniciar sesión. Revisa los datos o inténtalo de nuevo.')
        return
      }

      const result: Session = await response.json()
      if (!result.token) {
        setError('La API no devolvió un token.')
        return
      }
      setSession(result)
    } catch {
      setError('No se pudo conectar con la API.')
    } finally {
      setLoading(false)
    }
  }

  return (
    <main className="login">
      <h1>VulnFollowUp</h1>
      {session ? (
        <section>
          <p>Sesión iniciada como <strong>{session.username}</strong></p>
          <p>Rol: {session.role}</p>
          <button onClick={() => setSession(null)}>Cerrar sesión</button>
        </section>
      ) : (
        <form onSubmit={login}>
          <label>Usuario<input name="username" autoComplete="username" required /></label>
          <label>Contraseña<input name="password" type="password" autoComplete="current-password" required /></label>
          <button disabled={loading}>{loading ? 'Conectando…' : 'Iniciar sesión'}</button>
          {error && <p role="alert">{error}</p>}
        </form>
      )}
    </main>
  )
}
