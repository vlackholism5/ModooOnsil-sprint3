import { useState } from 'react'
import type { FormEvent } from 'react'
import { login } from '../api/client'

export function Login({ onLogin, notice }: { onLogin: (token: string) => void; notice: string }) {
  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')
  const [showPassword, setShowPassword] = useState(false)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (loading) return
    setError(''); setLoading(true)
    try { onLogin(await login(username.trim(), password)); setPassword('') }
    catch (err) { setError(err instanceof Error ? err.message : '연결을 확인하고 다시 시도해 주세요.') }
    finally { setLoading(false) }
  }

  return <main className="auth-page"><div className="auth-content">
    <p className="brand"><span className="brand-mark" aria-hidden="true">✳</span> 모두의온실</p>
    <div className="intro"><p className="eyebrow">함께 가꾸는 더 나은 일상</p><h1>반가워요,<br />모두의온실입니다</h1><p>로그인하고 내 온실을 살펴보세요.</p></div>
    <form onSubmit={submit} className="login-form">
      <label htmlFor="username">아이디</label><input id="username" autoComplete="username" maxLength={20} value={username} onChange={e => setUsername(e.target.value)} required />
      <label htmlFor="password">비밀번호</label><div className="password-field"><input id="password" type={showPassword ? 'text' : 'password'} autoComplete="current-password" maxLength={20} value={password} onChange={e => setPassword(e.target.value)} required /><button type="button" className="show-button" aria-pressed={showPassword} aria-controls="password" onClick={() => setShowPassword(!showPassword)}>{showPassword ? '숨기기' : '보기'}</button></div>
      {(error || notice) && <p className="form-error" role="alert">{error || notice}</p>}
      <button className="primary-button" disabled={loading} type="submit">{loading ? '로그인 중…' : '로그인'}</button>
    </form>
  </div><p className="auth-footer">모두의온실과 함께 오늘을 기록해요</p></main>
}
