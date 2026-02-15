import { useState } from 'react'
import { authRegister, authLogin } from '../api/client'
import './AuthView.css'

export default function AuthView({ onLoginSuccess }) {
  const [mode, setMode] = useState('login') // 'login' | 'register'
  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(false)
  const [registerOk, setRegisterOk] = useState('')

  const submit = async (e) => {
    e.preventDefault()
    setError('')
    setRegisterOk('')
    if (!username.trim()) {
      setError('请输入用户名')
      return
    }
    if (!password) {
      setError('请输入密码')
      return
    }
    if (mode === 'register' && password.length < 6) {
      setError('密码至少 6 位')
      return
    }
    setLoading(true)
    try {
      if (mode === 'register') {
        await authRegister(username.trim(), password)
        setRegisterOk('注册成功，请登录')
        setPassword('')
        setMode('login')
      } else {
        await authLogin(username.trim(), password)
        onLoginSuccess()
      }
    } catch (err) {
      setError(err.message || '操作失败')
    } finally {
      setLoading(false)
    }
  }

  return (
    <div className="auth-view">
      <div className="auth-card">
        <h1 className="auth-title">Genshin: Stellar Impact</h1>
        <p className="auth-subtitle">请登录后进入游戏</p>

        <div className="auth-tabs">
          <button
            type="button"
            className={`auth-tab ${mode === 'login' ? 'active' : ''}`}
            onClick={() => { setMode('login'); setError(''); setRegisterOk(''); }}
          >
            登录
          </button>
          <button
            type="button"
            className={`auth-tab ${mode === 'register' ? 'active' : ''}`}
            onClick={() => { setMode('register'); setError(''); setRegisterOk(''); }}
          >
            注册
          </button>
        </div>

        <form className="auth-form" onSubmit={submit}>
          <label className="auth-label">
            用户名
            <input
              type="text"
              className="auth-input"
              value={username}
              onChange={(e) => setUsername(e.target.value)}
              placeholder="请输入用户名"
              autoComplete="username"
            />
          </label>
          <label className="auth-label">
            密码
            <input
              type="password"
              className="auth-input"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              placeholder={mode === 'register' ? '至少 6 位' : '请输入密码'}
              autoComplete={mode === 'register' ? 'new-password' : 'current-password'}
            />
          </label>
          {error && <p className="auth-error">{error}</p>}
          {registerOk && <p className="auth-success">{registerOk}</p>}
          <button type="submit" className="auth-submit" disabled={loading}>
            {loading ? '处理中…' : mode === 'register' ? '注册' : '登录'}
          </button>
        </form>
      </div>
    </div>
  )
}
