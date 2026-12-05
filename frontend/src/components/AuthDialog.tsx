import { useEffect, useRef, useState, type FormEvent } from 'react'
import { ArrowRight, GraduationCap, LoaderCircle, LockKeyhole, X } from 'lucide-react'
type AuthMode = 'login' | 'register'

interface AuthDialogProps {
  open: boolean
  busy: boolean
  error?: string
  onClose: () => void
  onLogin: (email: string, password: string) => Promise<void>
  onRegister: (email: string, displayName: string, password: string) => Promise<void>
}

export function AuthDialog({
  open,
  busy,
  error,
  onClose,
  onLogin,
  onRegister,
}: AuthDialogProps) {
  const [mode, setMode] = useState<AuthMode>('login')
  const [email, setEmail] = useState('')
  const [displayName, setDisplayName] = useState('')
  const [password, setPassword] = useState('')
  const dialogRef = useRef<HTMLDialogElement>(null)

  useEffect(() => {
    const dialog = dialogRef.current
    if (!dialog) return
    if (open && !dialog.open) dialog.showModal()
    if (!open && dialog.open) dialog.close()
  }, [open])

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (mode === 'login') {
      await onLogin(email, password)
    } else {
      await onRegister(email, displayName, password)
    }
  }

  function useDemo() {
    setMode('login')
    setEmail('student@orderflow.dev')
    setPassword('student123')
  }

  return (
    <dialog
      className="auth-dialog"
      ref={dialogRef}
      onCancel={onClose}
      onClose={onClose}
      aria-labelledby="auth-title"
    >
      <button className="dialog-close" type="button" onClick={onClose} aria-label="Close sign in">
        <X aria-hidden="true" />
      </button>
      <div className="auth-dialog__mark">
        <LockKeyhole aria-hidden="true" />
      </div>
      <p className="overline">Your OrderFlow account</p>
      <h2 id="auth-title">{mode === 'login' ? 'Good to see you.' : 'Create your account.'}</h2>
      <p className="auth-dialog__intro">
        {mode === 'login'
          ? 'Sign in to checkout, track progress and safely cancel an order.'
          : 'A customer account keeps every order private and easy to revisit.'}
      </p>

      <div className="segmented" aria-label="Authentication mode">
        <button
          type="button"
          className={mode === 'login' ? 'is-active' : ''}
          onClick={() => setMode('login')}
        >
          Sign in
        </button>
        <button
          type="button"
          className={mode === 'register' ? 'is-active' : ''}
          onClick={() => setMode('register')}
        >
          Create account
        </button>
      </div>

      <form onSubmit={submit} className="auth-form">
        {mode === 'register' && (
          <label>
            <span>Name</span>
            <input
              value={displayName}
              onChange={(event) => setDisplayName(event.target.value)}
              autoComplete="name"
              placeholder="Amina Student"
              minLength={2}
              maxLength={100}
              required
            />
          </label>
        )}
        <label>
          <span>Email</span>
          <input
            type="email"
            value={email}
            onChange={(event) => setEmail(event.target.value)}
            autoComplete="email"
            placeholder="you@example.com"
            maxLength={180}
            required
          />
        </label>
        <label>
          <span>Password</span>
          <input
            type="password"
            value={password}
            onChange={(event) => setPassword(event.target.value)}
            autoComplete={mode === 'login' ? 'current-password' : 'new-password'}
            placeholder="At least 8 characters"
            minLength={8}
            maxLength={72}
            required
          />
        </label>
        {error && <p className="form-error" role="alert">{error}</p>}
        <button className="button button--dark button--wide" type="submit" disabled={busy}>
          {busy ? <LoaderCircle className="spin" aria-hidden="true" /> : <ArrowRight aria-hidden="true" />}
          {busy ? 'Connecting…' : mode === 'login' ? 'Sign in securely' : 'Create customer account'}
        </button>
      </form>

      <button className="demo-account" type="button" onClick={useDemo} disabled={busy}>
        <span className="demo-account__icon"><GraduationCap aria-hidden="true" /></span>
        <span>
          <strong>Use the student demo</strong>
          <small>Fill safe local credentials</small>
        </span>
        <ArrowRight aria-hidden="true" />
      </button>
    </dialog>
  )
}
